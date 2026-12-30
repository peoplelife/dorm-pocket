import asyncio
import json
import time
import unittest
from datetime import UTC, datetime, timedelta

from redis.exceptions import ConnectionError as RedisConnectionError

from app.core.exceptions import AppException
from app.repositories.shopping_assistant_repository import ShoppingAssistantRepository
from app.services.shopping_assistant_service import ShoppingAssistantService
from app.shopping_assistant.schemas import AgentResult, AssistantPrincipal, AssistantRuntime
from tests.test_shopping_assistant import MemoryHistory, MemoryRedis


class RecordingAgent:
    def __init__(self):
        self.seen = []
        self.budget = 500
        self.fail = False
        self.wait = False
        self.cancelled = False

    async def run(self, runtime, conversation, text, *, emit=None):
        self.seen.append(conversation.model_copy(deep=True))
        if emit:
            await emit('status', {'text': '正在查找零食'})
            await emit('delta', {'text': '你好'})
        if self.wait:
            try:
                await asyncio.Event().wait()
            finally:
                self.cancelled = True
        if self.fail:
            raise AppException('助手暂时无法回复，请稍后再试', 50301, 503)
        constraints = conversation.constraints.model_copy(update={
            'budget_cents': self.budget, 'budget_basis': 'items'})
        return AgentResult(reply_type='information', text='你好呀', constraints=constraints,
            model_calls=1, tool_calls=0, usage_available=False, prompt_tokens=None,
            completion_tokens=None, provider='deepseek', model='test-model',
            prompt_identity='shopping_assistant@test')


def event_data(value):
    return json.loads(next(line[6:] for line in value.splitlines() if line.startswith('data: ')))


class ShoppingAssistantHistoryTests(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        self.redis = MemoryRedis()
        self.cache = ShoppingAssistantRepository(self.redis)
        self.history = MemoryHistory()
        self.agent = RecordingAgent()
        self.service = ShoppingAssistantService(self.cache, self.agent, self.history)
        self.runtime = AssistantRuntime(principal=AssistantPrincipal(customer_id='42', client_type='h5'),
            trace_id='history-test', deadline_at=datetime.now(UTC) + timedelta(seconds=27),
            deadline=time.monotonic() + 27)

    async def test_cache_expiry_restores_persisted_conditions_and_owner_history(self):
        first = await self.service.send(self.runtime, None, '五元以内')
        await self.redis.delete(self.cache.key('42', first.conversation_id))
        await self.service.send(self.runtime, first.conversation_id, '继续推荐')
        self.assertEqual(self.agent.seen[-1].constraints.budget_cents, 500)
        self.assertEqual([turn.text for turn in self.agent.seen[-1].history], ['五元以内', '你好呀'])
        page = await self.service.list_conversations(self.runtime, page=1, page_size=20)
        self.assertEqual((page.total, page.items[0].title), (1, '五元以内'))
        messages = await self.service.list_messages(self.runtime, first.conversation_id, page=1, page_size=2)
        self.assertEqual((messages.total, [item.text for item in messages.items]), (4, ['继续推荐', '你好呀']))
        self.assertIsNone(messages.items[0].reply_type)
        other = AssistantRuntime(principal=AssistantPrincipal(customer_id='43', client_type='h5'),
            trace_id='other', deadline_at=self.runtime.deadline_at, deadline=self.runtime.deadline)
        self.assertEqual((await self.service.list_conversations(other, page=1, page_size=20)).total, 0)
        with self.assertRaises(AppException) as raised:
            await self.service.list_messages(other, first.conversation_id, page=1, page_size=30)
        self.assertEqual(raised.exception.code, 40401)
        await self.service.clear(other, first.conversation_id)
        self.assertEqual(len(self.history.conversations), 1)
        await self.service.clear(self.runtime, first.conversation_id)
        self.assertEqual(self.history.conversations, {})
        self.assertNotIn(self.cache.key('42', first.conversation_id), self.redis.values)

    async def test_stream_done_uses_start_id_and_follows_history_commit(self):
        stream = await self.service.stream_send(self.runtime, None, '你好')
        events = []
        async for value in stream:
            events.append(value)
            if value.startswith('event: done'):
                self.assertEqual(self.history.commits, 1)
        names = [value.splitlines()[0] for value in events]
        self.assertEqual(names, ['event: start', 'event: status', 'event: delta', 'event: done'])
        start, done = event_data(events[0]), event_data(events[-1])
        self.assertEqual(start['messageId'], done['messageId'])
        self.assertEqual(start['conversationId'], done['conversationId'])
        self.assertEqual(done['text'], '你好呀')
        self.assertFalse(any(key.endswith(':processing') for key in self.redis.values))

    async def test_http_stream_headers_and_owner_check_before_opening_stream(self):
        import httpx
        from fastapi import FastAPI

        from app.api.v1.shopping_assistant import get_shopping_assistant_service, router
        from app.core.exception_handlers import register_exception_handlers
        from app.dependencies.shopping_assistant import get_assistant_runtime

        app = FastAPI()
        register_exception_handlers(app)
        app.include_router(router, prefix='/api/v1')
        app.dependency_overrides[get_assistant_runtime] = lambda: self.runtime
        app.dependency_overrides[get_shopping_assistant_service] = lambda: self.service
        path = '/api/v1/shopping-assistant/messages/stream'
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=app), base_url='http://test') as client:
            success = await client.post(path, json={'text': '你好'})
            self.assertEqual(success.status_code, 200)
            self.assertTrue(success.headers['content-type'].startswith('text/event-stream'))
            self.assertEqual(success.headers['x-accel-buffering'], 'no')
            events = [item for item in success.text.split('\n\n') if item]
            done = event_data(events[-1])
            self.assertEqual(done['text'], '你好呀')
            other = AssistantRuntime(principal=AssistantPrincipal(customer_id='43', client_type='h5'),
                trace_id='other', deadline_at=self.runtime.deadline_at, deadline=self.runtime.deadline)
            app.dependency_overrides[get_assistant_runtime] = lambda: other
            rejected = await client.post(path, json={'text': '继续', 'conversationId': done['conversationId']})
            self.assertEqual(rejected.status_code, 404)
            self.assertEqual(rejected.json()['code'], 40401)
            self.assertEqual(len(self.agent.seen), 1)
            self.assertEqual(self.history.commits, 1)

    async def test_failed_and_cancelled_streams_do_not_save_partial_turns(self):
        self.agent.fail = True
        events = [value async for value in await self.service.stream_send(self.runtime, None, '你好')]
        self.assertEqual(event_data(events[-1])['code'], 50301)
        self.assertFalse(any(value.startswith('event: done') for value in events))
        self.assertEqual(self.history.commits, 0)
        self.agent.fail = False
        self.agent.wait = True
        stream = await self.service.stream_send(self.runtime, None, '再试')
        for _ in range(3):
            await anext(stream)
        await stream.aclose()
        self.assertTrue(self.agent.cancelled)
        self.assertEqual(self.history.commits, 0)
        self.assertFalse(any(key.endswith(':processing') for key in self.redis.values))

    async def test_committed_turn_survives_cache_write_failure_and_stale_cache_is_rebuilt(self):
        class FailingCacheRedis(MemoryRedis):
            fail_cache = False

            async def set(self, key, value, *, ex=None, nx=False):
                if self.fail_cache and not key.endswith(':processing'):
                    self.fail_cache = False
                    raise RedisConnectionError('cache write unavailable')
                return await super().set(key, value, ex=ex, nx=nx)

        self.redis = FailingCacheRedis()
        self.cache.redis = self.redis
        first = await self.service.send(self.runtime, None, '五元以内')
        self.agent.budget = 300
        self.redis.fail_cache = True
        changed = await self.service.send(self.runtime, first.conversation_id, '改成三元')
        self.assertEqual(changed.text, '你好呀')
        self.assertEqual(self.history.commits, 2)
        await self.service.send(self.runtime, first.conversation_id, '继续')
        self.assertEqual(self.agent.seen[-1].constraints.budget_cents, 300)
        self.assertEqual(len(self.agent.seen[-1].history), 4)
