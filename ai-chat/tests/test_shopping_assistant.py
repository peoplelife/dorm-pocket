import asyncio
import json
import time
import unittest
from datetime import UTC, datetime, timedelta
from types import SimpleNamespace
from uuid import uuid4

import httpx
from fastapi import FastAPI

from app.core.config import Settings
from app.core.exception_handlers import register_exception_handlers
from app.core.exceptions import AppException
from app.core.middleware import register_middleware
from app.llm.schemas import LLMMessage, LLMResponse, LLMRole, LLMToolCall


class MemoryRedis:
    def __init__(self):
        self.values = {}
        self.expiries = {}
        self.read_keys = []

    async def get(self, key):
        self.read_keys.append(key)
        return self.values.get(key)

    async def set(self, key, value, *, ex=None, nx=False):
        if nx and key in self.values:
            return None
        self.values[key] = value
        self.expiries[key] = ex
        return True

    async def eval(self, script, count, key, owner):
        if self.values.get(key) == owner:
            self.values.pop(key, None)
            return 1
        return 0

    async def delete(self, key):
        return self.values.pop(key, None) is not None


class MemoryHistory:
    def __init__(self):
        self.conversations = {}
        self.messages = {}
        self.commits = 0

    async def get_conversation(self, customer_id, conversation_id):
        value = self.conversations.get((customer_id, conversation_id))
        return value.model_copy(deep=True) if value else None

    async def load_context(self, conversation, *, ttl_seconds):
        value = conversation.model_copy(deep=True)
        value.expires_at = datetime.now(UTC) + timedelta(seconds=ttl_seconds)
        return value

    async def save_turn(self, conversation, user, assistant, *, reply_type, recommendation, is_new):
        key = (conversation.customer_id, conversation.conversation_id)
        self.conversations[key] = conversation.model_copy(deep=True)
        rows = self.messages.setdefault(key, [])
        for turn in (user, assistant):
            rows.append(SimpleNamespace(id=turn.message_id, role=turn.role, text=turn.text,
                created_at=turn.created_at,
                reply_type=reply_type if turn.role == 'assistant' else None,
                recommendation=recommendation.model_dump(mode='json', by_alias=True)
                    if turn.role == 'assistant' and recommendation else None))
        self.commits += 1

    async def list_conversations(self, customer_id, *, page, page_size):
        values = [SimpleNamespace(id=value.conversation_id,
            title=self.messages[key][0].text[:40], created_at=value.created_at,
            updated_at=value.updated_at) for key, value in self.conversations.items()
            if key[0] == customer_id]
        values.sort(key=lambda value: (value.updated_at, value.id), reverse=True)
        return values[(page - 1) * page_size:page * page_size], len(values)

    async def list_messages(self, customer_id, conversation_id, *, page, page_size):
        key = (customer_id, conversation_id)
        if key not in self.conversations:
            return None
        values = sorted(self.messages[key], key=lambda value: (value.created_at, value.id), reverse=True)
        return list(reversed(values[(page - 1) * page_size:page * page_size])), len(values)

    async def delete(self, customer_id, conversation_id):
        key = (customer_id, conversation_id)
        self.conversations.pop(key, None)
        self.messages.pop(key, None)


class ScriptedGenerator:
    def __init__(self, responses):
        self.responses = list(responses)
        self.calls = []

    async def generate(self, messages, **kwargs):
        self.calls.append(([m.model_copy(deep=True) for m in messages], kwargs))
        response = self.responses.pop(0)
        if isinstance(response, Exception):
            raise response
        if callable(response):
            return await response()
        return response


def response(content="", *calls):
    return LLMResponse(provider="deepseek", model="deepseek-chat", content=content,
                       reasoning_content="private reasoning", tool_calls=list(calls))


def tool(name, arguments=None, call_id=None, changes=None):
    return LLMToolCall(id=call_id or str(uuid4()), name=name,
                      arguments={"changes": changes or {}, **(arguments or {})})


def candidate(variant_id="101"):
    return dict(productId="1", variantId=variant_id, productName="饼干", variantName="海盐",
                description="香脆", descriptionTruncated=False, priceCents=200,
                availableQuantity=20)


def authoritative_result():
    return dict(replyType="recommendation", text="商品金额2.00元，预计配送费1.00元，合计3.00元。",
                recommendation=dict(mode="recommend", budgetCents=500, budgetBasis="items",
                    items=[dict(productId="1", variantId="101", productName="饼干", variantName="海盐",
                                coverImageUrl="/biscuit.png", quantity=1, unitPriceCents=200,
                                lineAmountCents=200, availableQuantity=20, reason="海盐口味")],
                    baseCartItems=[], baseItemsAmountCents=0, addedItemsAmountCents=200,
                    estimatedItemsAmountCents=200, estimatedDeliveryFeeCents=100,
                    estimatedTotalCents=300, freeDeliveryThresholdCents=2000,
                    remainingForFreeDeliveryCents=1800))


class FakeTools:
    def __init__(self):
        self.calls = []

    async def call(self, name, arguments, runtime):
        self.calls.append((name, arguments, runtime))
        if name == "search_variants":
            return {"items": [candidate()], "hasMore": False}
        if name == "build_recommendation":
            return authoritative_result()
        if name == "get_shop_rules":
            return {"deliveryFeeCents": 100, "freeDeliveryThresholdCents": 2000}
        return {"items": []}


class ShoppingAssistantTests(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        from app.repositories.shopping_assistant_repository import ShoppingAssistantRepository
        from app.shopping_assistant.agent import ShoppingAssistantAgent
        from app.shopping_assistant.schemas import AssistantPrincipal, AssistantRuntime
        from app.services.shopping_assistant_service import ShoppingAssistantService
        self.Agent = ShoppingAssistantAgent
        self.Service = ShoppingAssistantService
        self.redis = MemoryRedis()
        self.repository = ShoppingAssistantRepository(self.redis, ttl_seconds=1800)
        self.history = MemoryHistory()
        self.runtime = AssistantRuntime(
            principal=AssistantPrincipal(customer_id="42", client_type="h5"),
            trace_id="trace-test", deadline_at=datetime.now(UTC) + timedelta(seconds=27),
            deadline=time.monotonic() + 27,
        )

    def service(self, responses, tools=None, **kwargs):
        generator = ScriptedGenerator(responses)
        agent = self.Agent(generator=generator, tool_client=tools or FakeTools(), **kwargs)
        return self.Service(self.repository, agent, self.history), generator

    async def test_real_tools_return_to_model_with_call_ids_and_java_result_is_final(self):
        tools = FakeTools()
        service, generator = self.service([
            response("", tool("search_variants", {"keyword": "海盐"}, "query-1",
                              changes={"budgetCents": 500, "budgetBasis": "items"})),
            response("", tool("build_recommendation", dict(
                     preferredVariants=[dict(variantId="101", reason="海盐口味")]))),
        ], tools)
        result = await service.send(self.runtime, None, "五块钱的海盐饼干")
        self.assertEqual(result.text, authoritative_result()["text"])
        self.assertEqual(result.recommendation.items[0].variant_id, "101")
        self.assertEqual(tools.calls[-1][1]["budgetCents"], 500)
        self.assertEqual(tools.calls[-1][1]["budgetBasis"], "items")
        self.assertEqual(len(generator.calls), 2)
        tool_messages = [m for m in generator.calls[1][0] if m.role == LLMRole.TOOL]
        self.assertEqual(tool_messages[0].tool_call_id, "query-1")
        self.assertEqual(json.loads(tool_messages[0].content)["items"][0]["variantId"], "101")
        prompt = json.dumps([m.model_dump(mode="json") for m in generator.calls[0][0]])
        self.assertNotIn("customer_id", prompt)
        self.assertNotIn("trace-test", prompt)

    async def test_recommendation_uses_retained_budget_without_model_repeating_it(self):
        tools = FakeTools()
        service, _ = self.service([
            response('{"changes":{"budgetCents":500,"budgetBasis":"items"},"replyType":"clarification","text":"喜欢什么口味？"}'),
            response("", tool("search_variants")),
            response("", tool("build_recommendation", {
                "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
            })),
        ], tools)
        first = await service.send(self.runtime, None, "五元以内")
        result = await service.send(self.runtime, first.conversation_id, "给我推荐一个零食")
        self.assertEqual(result.reply_type, "recommendation")
        self.assertEqual(tools.calls[-1][1], {
            "mode": "recommend", "budgetCents": 500, "budgetBasis": "items",
            "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
        })

    async def test_unqueried_and_write_tool_calls_fail_without_business_write(self):
        cases = [tool("add_to_cart", {"variantId": "101"}),
                 tool("build_recommendation", dict(
                      preferredVariants=[dict(variantId="999", reason="随便")]))]
        for call in cases:
            with self.subTest(name=call.name):
                tools = FakeTools()
                service, _ = self.service([response("", call)], tools)
                with self.assertRaises(AppException) as raised:
                    await service.send(self.runtime, None, "帮我买")
                self.assertEqual(raised.exception.code, 50301)
                self.assertEqual(tools.calls, [])
                self.assertFalse(any(":conversation:" in k and not k.endswith(":processing")
                                     for k in self.redis.values))

    async def test_invalid_tool_arguments_are_returned_to_model_for_correction(self):
        tools = FakeTools()
        service, generator = self.service([
            response("", tool("search_variants",
                              changes={"budgetCents": 500, "budgetBasis": "items"})),
            response("", LLMToolCall(id="invalid-search", name="search_variants",
                                     arguments={"keyword": "咸"}),
                     tool("build_recommendation", {
                         "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
                     }, "skipped-build")),
            response("", tool("build_recommendation", {
                "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
            })),
        ], tools)
        result = await service.send(self.runtime, None, "5元以内的咸口零食")
        self.assertEqual(result.reply_type, "recommendation")
        self.assertEqual([name for name, _, _ in tools.calls], ["search_variants", "build_recommendation"])
        self.assertEqual(tools.calls[-1][1]["budgetCents"], 500)
        observations = generator.calls[2][0][-2:]
        self.assertEqual([(message.role, message.tool_call_id) for message in observations],
                         [(LLMRole.TOOL, "invalid-search"), (LLMRole.TOOL, "skipped-build")])
        error = json.loads(observations[0].content)["error"]
        self.assertEqual(error["code"], "INVALID_TOOL_ARGUMENTS")
        self.assertEqual(error["fields"], [{"field": "changes", "type": "missing"}])
        self.assertEqual(json.loads(observations[1].content)["error"]["code"], "TOOL_NOT_EXECUTED")

    async def test_nonfinal_build_is_returned_to_model_without_applying_changes(self):
        tools = FakeTools()
        service, generator = self.service([
            response("", tool("search_variants", call_id="query-1",
                              changes={"budgetCents": 500, "budgetBasis": "items"})),
            response("", tool("build_recommendation", {
                "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
            }, "nonfinal-build", changes={"budgetCents": 900, "budgetBasis": "estimated_total"}),
                     tool("get_shop_rules", call_id="skipped-rules")),
            response("", tool("build_recommendation", {
                "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
            }, "corrected-build")),
        ], tools)
        with self.assertLogs("app.services.shopping_assistant_service", level="INFO") as captured:
            result = await service.send(self.runtime, None, "5元以内的咸口零食")
        self.assertEqual(len(generator.calls), 3)
        self.assertIn("model_calls=3 tool_calls=4", " ".join(captured.output))
        self.assertEqual([name for name, _, _ in tools.calls], ["search_variants", "build_recommendation"])
        self.assertEqual(tools.calls[-1][1]["budgetCents"], 500)
        self.assertEqual(tools.calls[-1][1]["budgetBasis"], "items")
        state = await self.repository.get("42", result.conversation_id)
        self.assertEqual((state.constraints.budget_cents, state.constraints.budget_basis), (500, "items"))
        messages = generator.calls[2][0]
        self.assertEqual([call["id"] for message in messages for call in message.tool_calls or []],
                         [message.tool_call_id for message in messages if message.role == LLMRole.TOOL])
        observations = messages[-2:]
        self.assertEqual([message.tool_call_id for message in observations], ["nonfinal-build", "skipped-rules"])
        error = json.loads(observations[0].content)["error"]
        self.assertEqual(error["code"], "INVALID_TOOL_ARGUMENTS")
        self.assertEqual(error["fields"], [{"field": "tool_calls", "type": "invalid_tool_order"}])
        self.assertEqual(json.loads(observations[1].content)["error"]["code"], "TOOL_NOT_EXECUTED")
        self.assertEqual(result.text, authoritative_result()["text"])
        self.assertEqual(result.recommendation.model_dump(mode="json", by_alias=True),
                         authoritative_result()["recommendation"])

    async def test_duplicate_preferred_variants_are_returned_to_model_for_correction(self):
        tools = FakeTools()
        service, generator = self.service([
            response("", tool("search_variants", call_id="query-1",
                              changes={"budgetCents": 500, "budgetBasis": "items"})),
            response("", tool("build_recommendation", {
                "preferredVariants": [{"variantId": "101", "reason": "海盐口味"},
                                      {"variantId": "101", "reason": "重复候选"}],
            }, "duplicate-build", changes={"budgetCents": 900, "budgetBasis": "estimated_total"})),
            response("", tool("build_recommendation", {
                "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
            }, "corrected-build")),
        ], tools)
        with self.assertLogs("app.services.shopping_assistant_service", level="INFO") as captured:
            result = await service.send(self.runtime, None, "5元以内的咸口零食")
        self.assertEqual(len(generator.calls), 3)
        self.assertIn("model_calls=3 tool_calls=3", " ".join(captured.output))
        self.assertEqual([name for name, _, _ in tools.calls], ["search_variants", "build_recommendation"])
        self.assertEqual(tools.calls[-1][1], {
            "mode": "recommend", "budgetCents": 500, "budgetBasis": "items",
            "preferredVariants": [{"variantId": "101", "reason": "海盐口味"}],
        })
        messages = generator.calls[2][0]
        self.assertEqual([call["id"] for message in messages for call in message.tool_calls or []],
                         [message.tool_call_id for message in messages if message.role == LLMRole.TOOL])
        observation = messages[-1]
        self.assertEqual(observation.tool_call_id, "duplicate-build")
        error = json.loads(observation.content)["error"]
        self.assertEqual(error["code"], "INVALID_TOOL_ARGUMENTS")
        self.assertEqual(error["fields"], [{"field": "preferredVariants", "type": "value_error"}])
        self.assertEqual(result.text, authoritative_result()["text"])
        self.assertEqual(result.recommendation.model_dump(mode="json", by_alias=True),
                         authoritative_result()["recommendation"])

    async def test_model_cannot_emit_its_own_recommendation(self):
        service, _ = self.service([response(json.dumps(authoritative_result(), ensure_ascii=False))])
        with self.assertRaises(AppException) as raised:
            await service.send(self.runtime, None, "推荐")
        self.assertEqual(raised.exception.status_code, 503)

    async def test_conditions_survive_history_truncation_and_clear_is_explicit(self):
        first = '{"replyType":"clarification","text":"喜欢哪种口味？","changes":{"budgetCents":500,"budgetBasis":"items","excludedKeywords":["辣"]}}'
        later = '{"replyType":"clarification","text":"还有其他偏好吗？"}'
        clear = '{"replyType":"information","text":"已取消预算条件。","changes":{"budgetCents":null,"budgetBasis":null,"excludedKeywords":["甜"]}}'
        service, generator = self.service([response(first)] + [response(later) for _ in range(7)] + [response(clear)])
        result = await service.send(self.runtime, None, "五元，不要辣")
        for _ in range(7):
            result = await service.send(self.runtime, result.conversation_id, "继续")
        state = await self.repository.get("42", result.conversation_id)
        self.assertEqual(len(state.history), 12)
        self.assertEqual(state.constraints.budget_cents, 500)
        self.assertEqual(state.constraints.excluded_keywords, ["辣"])
        result = await service.send(self.runtime, result.conversation_id, "取消预算，也不要甜")
        state = await self.repository.get("42", result.conversation_id)
        self.assertIsNone(state.constraints.budget_cents)
        self.assertEqual(state.constraints.excluded_keywords, ["辣", "甜"])
        self.assertNotIn("private reasoning", json.dumps(self.redis.values))
        self.assertEqual("shopping_assistant@v5", state.prompt_identity)

    async def test_owner_isolation_clear_ttl_and_failure_does_not_extend_history(self):
        service, _ = self.service([response('{"replyType":"clarification","text":"想吃什么？"}'),
                                   response("invalid-json")])
        result = await service.send(self.runtime, None, "你好")
        snapshot = dict(self.redis.values)
        with self.assertRaises(AppException):
            await service.send(self.runtime, result.conversation_id, "继续")
        self.assertEqual(self.redis.values, snapshot)
        key = self.repository.key("42", result.conversation_id)
        self.assertEqual(self.redis.expiries[key], 1800)
        other = self.runtime.__class__(principal=self.runtime.principal.__class__(customer_id="43", client_type="h5"),
            trace_id="trace-other", deadline_at=self.runtime.deadline_at, deadline=self.runtime.deadline)
        with self.assertRaises(AppException) as raised:
            await service.send(other, result.conversation_id, "继续")
        self.assertEqual(raised.exception.code, 40401)
        self.redis.read_keys.clear()
        await service.clear(other, result.conversation_id)
        self.assertTrue(all(":43:" in k for k in self.redis.read_keys))
        self.assertIn(key, self.redis.values)

    async def test_busy_conversation_blocks_send_and_clear_then_lock_is_released(self):
        service, _ = self.service([response('{"replyType":"clarification","text":"想吃什么？"}')])
        result = await service.send(self.runtime, None, "你好")
        owner = await self.repository.acquire("42", result.conversation_id)
        for action in (service.send(self.runtime, result.conversation_id, "继续"),
                       service.clear(self.runtime, result.conversation_id)):
            with self.assertRaises(AppException) as raised:
                await action
            self.assertEqual(raised.exception.code, 40912)
        await self.repository.release("42", result.conversation_id, owner)
        await service.clear(self.runtime, result.conversation_id)
        self.assertNotIn(self.repository.key("42", result.conversation_id), self.redis.values)

    async def test_deadline_and_tool_budget_are_controlled_without_retry(self):
        async def delayed():
            await asyncio.sleep(1)
            return response('{"replyType":"information","text":"稍等"}')
        service, generator = self.service([delayed])
        self.runtime.deadline = time.monotonic() + 0.02
        with self.assertRaises(AppException) as raised:
            await service.send(self.runtime, None, "你好")
        self.assertEqual(raised.exception.code, 50301)
        self.assertEqual(len(generator.calls), 1)
        self.runtime.deadline = time.monotonic() + 27
        service, _ = self.service([response("", tool("get_shop_rules"), tool("get_shop_rules"))], max_tool_calls=1)
        with self.assertRaises(AppException):
            await service.send(self.runtime, None, "你好")

    async def test_missing_usage_is_not_recorded_as_measured_zero(self):
        from app.shopping_assistant.schemas import AssistantConversation
        now = datetime.now(UTC)
        state = AssistantConversation(conversation_id=uuid4(), customer_id="42",
            created_at=now, updated_at=now, expires_at=now+timedelta(seconds=1800))
        agent = self.Agent(generator=ScriptedGenerator([
            response('{"replyType":"clarification","text":"想吃什么？"}')]), tool_client=FakeTools())
        result = await agent.run(self.runtime, state, "你好")
        self.assertFalse(result.usage_available)
        self.assertIsNone(result.prompt_tokens)
        self.assertIsNone(result.completion_tokens)
        measured = response('{"replyType":"clarification","text":"想吃什么？"}')
        measured.raw_response = {"usage":{"prompt_tokens":5,"completion_tokens":0,"total_tokens":5}}
        measured.usage.prompt_tokens = 5
        result = await self.Agent(generator=ScriptedGenerator([measured]), tool_client=FakeTools()).run(self.runtime, state, "你好")
        self.assertTrue(result.usage_available)
        self.assertEqual(result.prompt_tokens, 5)
        self.assertEqual(result.completion_tokens, 0)

    async def test_result_logs_include_actual_counts_without_message_body(self):
        service, _ = self.service([response('{"replyType":"clarification","text":"想吃什么？"}')])
        with self.assertLogs("app.services.shopping_assistant_service", level="INFO") as captured:
            await service.send(self.runtime, None, "private question")
        logged = " ".join(captured.output)
        self.assertIn("assistant_reply_result", logged)
        self.assertIn("provider=deepseek", logged)
        self.assertIn("usageAvailable=False", logged)
        self.assertNotIn("private question", logged)
        service, _ = self.service([response("malformed output")])
        with self.assertLogs("app.shopping_assistant.agent", level="WARNING") as captured:
            with self.assertRaises(AppException):
                await service.send(self.runtime, None, "private question")
        logged = " ".join(captured.output)
        self.assertIn("assistant_reply_result", logged)
        self.assertIn("model_calls=1", logged)
        self.assertNotIn("malformed output", logged)
        class FailingTools(FakeTools):
            async def call(self, name, arguments, runtime):
                raise AppException("助手暂时无法回复，请稍后再试", 50301, 503)
        service, _ = self.service([response("",tool("get_shop_rules"))], FailingTools())
        with self.assertLogs("app.shopping_assistant.agent", level="WARNING") as captured:
            with self.assertRaises(AppException):
                await service.send(self.runtime, None, "查询规则")
        self.assertIn("tool_calls=1", " ".join(captured.output))

    async def test_exclusions_must_survive_tool_selection(self):
        cases = [
            '{"changes":{"excludedVariantIds":["101"]}}',
            '{"changes":{"excludedKeywords":["海盐"]}}',
        ]
        for changes in cases:
            with self.subTest(changes=changes):
                tools = FakeTools()
                service, _ = self.service([
                    response("", tool("search_variants", changes=json.loads(changes)["changes"])),
                    response("", tool("build_recommendation", dict(
                        preferredVariants=[dict(variantId="101",reason="海盐")]))),
                ], tools)
                with self.assertRaises(AppException):
                    await service.send(self.runtime, None, "重新选择")
                self.assertEqual([name for name, _, _ in tools.calls], ["search_variants"])

    async def test_step_limit_is_enforced_and_expired_cache_restores_history(self):
        service, generator = self.service([response("", tool("get_shop_rules")) for _ in range(4)])
        with self.assertRaises(AppException) as raised:
            await service.send(self.runtime, None, "继续查询")
        self.assertEqual(raised.exception.code, 50301)
        self.assertEqual(len(generator.calls), 4)
        service, generator = self.service([
            response('{"replyType":"clarification","text":"想吃什么？"}'),
            response('{"replyType":"clarification","text":"想吃咸口还是甜口？"}'),
        ])
        result = await service.send(self.runtime, None, "你好")
        state = await self.repository.get("42", result.conversation_id)
        state.expires_at = datetime.now(UTC)-timedelta(seconds=1)
        await self.repository.save(state)
        continued = await service.send(self.runtime, result.conversation_id, "继续")
        self.assertEqual(continued.text, "想吃咸口还是甜口？")
        self.assertEqual(len(generator.calls), 2)

    async def test_redis_dependency_failure_is_chinese_503(self):
        from redis.exceptions import ConnectionError
        class UnavailableRedis(MemoryRedis):
            async def set(self, *args, **kwargs):
                raise ConnectionError("private infrastructure address")
        self.repository.redis = UnavailableRedis()
        service, generator = self.service([])
        with self.assertRaises(AppException) as raised:
            await service.send(self.runtime, None, "你好")
        self.assertEqual((raised.exception.status_code,raised.exception.code),(503,50301))
        self.assertNotIn("private infrastructure", raised.exception.message)
        self.assertEqual(len(generator.calls), 0)


class ShoppingAssistantApiTests(unittest.IsolatedAsyncioTestCase):
    async def test_chinese_bad_input_and_camelcase_success_trace_and_delete_200(self):
        from app.api.v1.shopping_assistant import router, get_shopping_assistant_service
        from app.core.config import get_settings
        from app.repositories.shopping_assistant_repository import ShoppingAssistantRepository
        from app.services.shopping_assistant_service import ShoppingAssistantService
        from app.shopping_assistant.agent import ShoppingAssistantAgent
        app = FastAPI()
        register_exception_handlers(app)
        register_middleware(app)
        app.include_router(router, prefix="/api/v1")
        service = ShoppingAssistantService(ShoppingAssistantRepository(MemoryRedis()),
            ShoppingAssistantAgent(generator=ScriptedGenerator([
                response('{"replyType":"clarification","text":"想吃什么？"}'),
                response("private malformed model output"),
            ]), tool_client=FakeTools()), MemoryHistory())
        app.dependency_overrides[get_settings] = lambda: Settings(rag_service_token="test-secret", _env_file=None)
        app.dependency_overrides[get_shopping_assistant_service] = lambda: service
        headers = {"X-Service-Token":"test-secret", "X-Actor-Type":"app_customer", "X-Customer-Id":"42",
                   "X-Client-Type":"h5", "X-Trace-Id":"trace-api",
                   "X-Deadline-At":(datetime.now(UTC)+timedelta(seconds=29)).isoformat()}
        async with httpx.AsyncClient(transport=httpx.ASGITransport(app=app), base_url="http://test") as client:
            invalid = await client.post("/api/v1/shopping-assistant/messages", headers=headers, json={"text":" "})
            self.assertEqual(invalid.status_code, 400)
            self.assertEqual(invalid.json()["code"], 40001)
            self.assertIsNone(invalid.json()["data"])
            success = await client.post("/api/v1/shopping-assistant/messages", headers=headers, json={"text":"你好"})
            self.assertEqual(success.status_code, 200, success.text)
            body = success.json()
            self.assertEqual(body["trace_id"], "trace-api")
            self.assertIn("conversationId", body["data"])
            self.assertNotIn("conversation_id", body["data"])
            listed = await client.get("/api/v1/shopping-assistant/conversations?pageSize=1", headers=headers)
            self.assertEqual(listed.json()["data"]["items"][0]["title"], "你好")
            self.assertEqual(listed.json()["data"]["pageSize"], 1)
            history = await client.get("/api/v1/shopping-assistant/conversations/"+
                body["data"]["conversationId"]+"/messages?pageSize=1", headers=headers)
            self.assertEqual(history.json()["data"]["total"], 2)
            self.assertEqual(history.json()["data"]["items"][0]["replyType"], "clarification")
            clear = await client.delete("/api/v1/shopping-assistant/conversations/"+body["data"]["conversationId"], headers=headers)
            self.assertEqual(clear.status_code, 200)
            self.assertIsNone(clear.json()["data"])
            forbidden = await client.post("/api/v1/shopping-assistant/messages", headers={**headers,"X-Actor-Type":"admin"}, json={"text":"你好"})
            self.assertEqual(forbidden.status_code, 403)
            with self.assertLogs("app.core.exception_handlers", level="WARNING") as captured:
                failed = await client.post("/api/v1/shopping-assistant/messages", headers=headers,
                                           json={"text":"private question"})
            self.assertEqual(failed.status_code, 503)
            self.assertEqual(failed.json()["message"], "助手暂时无法回复，请稍后再试")
            logged = " ".join(captured.output)
            self.assertIn("ValidationError", logged)
            self.assertIn("agent.py:", logged)
            self.assertNotIn("private malformed model output", logged)
            self.assertNotIn("private question", logged)
            self.assertNotIn("test-secret", logged)


class ShoppingAssistantBoundaryTests(unittest.IsolatedAsyncioTestCase):
    async def test_fixed_tool_route_trusted_headers_and_private_error_mapping(self):
        from app.shopping_assistant.client import AssistantToolClient
        from app.shopping_assistant.schemas import AssistantPrincipal, AssistantRuntime
        seen = []
        def handler(request):
            seen.append(request)
            return httpx.Response(200, json=dict(code=0, success=True, message="查询成功",
                data={"deliveryFeeCents":100,"freeDeliveryThresholdCents":None}, details=None,
                traceId="trusted-trace", timestamp=datetime.now(UTC).isoformat()))
        runtime = AssistantRuntime(principal=AssistantPrincipal(customer_id="42", client_type="ios"),
            trace_id="trusted-trace", deadline_at=datetime.now(UTC)+timedelta(seconds=20),
            deadline=time.monotonic()+20)
        client = AssistantToolClient("http://java", "private-token", transport=httpx.MockTransport(handler))
        result = await client.call("get_shop_rules", {}, runtime)
        self.assertIsNone(result["freeDeliveryThresholdCents"])
        self.assertEqual(seen[0].url.path, "/internal/ai/assistant/tools/get_shop_rules")
        self.assertEqual(seen[0].headers["X-Customer-Id"], "42")
        self.assertEqual(json.loads(seen[0].content), {})
        blocked = AssistantToolClient("http://java", "private-token", transport=httpx.MockTransport(
            lambda request: httpx.Response(401, json={"message":"private diagnostic"})))
        with self.assertRaises(AppException) as raised:
            await blocked.call("get_shop_rules", {}, runtime)
        self.assertEqual((raised.exception.status_code, raised.exception.code), (503,50301))
        self.assertNotIn("private diagnostic", raised.exception.message)
        with self.assertRaises(AppException):
            await client.call("http://untrusted", {}, runtime)
        self.assertEqual(len(seen), 1)

    async def test_runtime_caps_upstream_deadline_and_rejects_bad_actor(self):
        from app.dependencies.shopping_assistant import get_assistant_runtime
        settings = Settings(rag_service_token="private-token", _env_file=None)
        args = dict(x_service_token="private-token", x_actor_type="app_customer", x_customer_id="42",
            x_client_type="android", x_trace_id="trace-runtime", settings=settings)
        runtime = await get_assistant_runtime(**args,
            x_deadline_at=(datetime.now(UTC)+timedelta(seconds=60)).isoformat())
        self.assertLessEqual(runtime.deadline-time.monotonic(), 27)
        runtime = await get_assistant_runtime(**args,
            x_deadline_at=(datetime.now(UTC)+timedelta(seconds=2)).isoformat())
        self.assertLessEqual(runtime.deadline-time.monotonic(), 2)
        for deadline in ("2026-01-01T00:00:00", "not-a-time", (datetime.now(UTC)-timedelta(seconds=1)).isoformat()):
            with self.subTest(deadline=deadline), self.assertRaises(AppException):
                await get_assistant_runtime(**args, x_deadline_at=deadline)

    async def test_tool_schemas_have_exact_read_only_names_and_no_runtime_identity(self):
        from app.shopping_assistant.tools import tool_definitions
        from app.schemas.shopping_assistant import GetVariantsResult
        definitions = tool_definitions()
        self.assertEqual({item["function"]["name"] for item in definitions}, {
            "list_categories","search_variants","get_variants","get_shop_rules","get_current_cart","build_recommendation"})
        build = next(item["function"] for item in definitions
                     if item["function"]["name"] == "build_recommendation")
        self.assertEqual(set(build["parameters"]["properties"]), {"changes", "preferredVariants"})
        self.assertTrue(all("changes" in item["function"]["parameters"]["required"]
                            for item in definitions))
        schemas = json.dumps(definitions)
        for forbidden in ("customerId", "serviceToken", "apiKey", "baseUrl"):
            self.assertNotIn(forbidden, schemas)
        full_description = "完整商品资料" * 200
        fact = GetVariantsResult.model_validate({"items":[dict(variantId="101", availability="available",
            productId="1", productName="饼干", variantName="海盐", description=full_description,
            priceCents=200, availableQuantity=20)]})
        self.assertEqual(fact.items[0].description, full_description)


if __name__ == "__main__":
    unittest.main()
