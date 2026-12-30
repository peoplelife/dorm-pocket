import asyncio
import time
from datetime import UTC, datetime, timedelta
from uuid import UUID, uuid4

from pydantic import ValidationError
from redis.exceptions import RedisError
from sqlalchemy.exc import SQLAlchemyError

from app.core.exceptions import AppException
from app.core.logging import get_logger
from app.repositories.shopping_assistant_repository import ShoppingAssistantRepository
from app.repositories.shopping_assistant_history_repository import ShoppingAssistantHistoryRepository
from app.schemas.shopping_assistant import (
    AssistantConversationPage, AssistantConversationSummary, AssistantHistoryMessage,
    AssistantHistoryPage, AssistantMessageData,
)
from app.shopping_assistant.agent import ShoppingAssistantAgent
from app.shopping_assistant.schemas import (
    AssistantConversation, AssistantRuntime, ConversationTurn, LastRecommendation,
)
from app.utils.sse import format_sse
from app.utils.streaming import heartbeat_stream


logger = get_logger(__name__)


class ShoppingAssistantService:
    def __init__(self, repository: ShoppingAssistantRepository, agent: ShoppingAssistantAgent,
                 history: ShoppingAssistantHistoryRepository | None = None):
        self.repository = repository
        self.agent = agent
        self.history = history if history is not None else ShoppingAssistantHistoryRepository()

    async def send(self, runtime: AssistantRuntime, conversation_id: UUID | None,
                   text: str) -> AssistantMessageData:
        started = time.monotonic()
        customer_id = runtime.principal.customer_id
        is_new = conversation_id is None
        conversation_id = conversation_id or uuid4()
        token = None
        try:
            async with asyncio.timeout_at(runtime.deadline):
                token = await self.repository.acquire(customer_id, conversation_id)
                conversation = await self._load(customer_id, conversation_id, is_new=is_new)
            return await self._run_turn(runtime, conversation, text, is_new=is_new,
                                        message_id=uuid4(), started=started)
        except (TimeoutError, RedisError, ValidationError, SQLAlchemyError) as exc:
            logger.warning("assistant_failure stage=session_or_timeout error_type=%s elapsed_ms=%.2f",
                           type(exc).__name__, (time.monotonic()-started)*1000)
            raise AppException("助手暂时无法回复，请稍后再试", 50301, 503) from exc
        finally:
            if token:
                await self._release(customer_id, conversation_id, token, runtime.deadline)

    async def _load(self, customer_id, conversation_id, *, is_new):
        now = datetime.now(UTC)
        if is_new:
            return AssistantConversation(conversation_id=conversation_id, customer_id=customer_id,
                created_at=now, updated_at=now, expires_at=now)
        record = await self.history.get_conversation(customer_id, conversation_id)
        if record is None:
            raise AppException("会话不存在或已删除", 40401, 404)
        try:
            cached = await self.repository.get(customer_id, conversation_id)
        except RedisError as exc:
            logger.warning("assistant_cache_read_failed error_type=%s", type(exc).__name__)
            cached = None
        if cached is not None and cached.expires_at > now and cached.updated_at == record.updated_at:
            return cached
        return await self.history.load_context(record, ttl_seconds=self.repository.ttl_seconds)

    async def _run_turn(self, runtime, conversation, text, *, is_new, message_id, started, emit=None):
        cleanup_seconds = min(0.1, max(0, runtime.deadline-time.monotonic()) / 10)
        async with asyncio.timeout_at(runtime.deadline-cleanup_seconds):
            user = ConversationTurn(role="user", text=text, message_id=uuid4(), created_at=datetime.now(UTC))
            if emit is None:
                result = await self.agent.run(runtime, conversation, text)
            else:
                result = await self.agent.run(runtime, conversation, text, emit=emit)
            now = max(datetime.now(UTC), user.created_at + timedelta(microseconds=1))
            assistant = ConversationTurn(role="assistant", text=result.text,
                message_id=message_id, created_at=now)
            conversation.updated_at = now
            conversation.expires_at = now + timedelta(seconds=self.repository.ttl_seconds)
            conversation.constraints = result.constraints
            conversation.prompt_identity = result.prompt_identity
            conversation.history = [*conversation.history, user, assistant][-12:]
            if result.recommendation is not None:
                conversation.last_recommendation = LastRecommendation.from_recommendation(message_id, result.recommendation)
            await self.history.save_turn(conversation, user, assistant, reply_type=result.reply_type,
                recommendation=result.recommendation, is_new=is_new)
        try:
            async with asyncio.timeout_at(runtime.deadline-cleanup_seconds / 2):
                await self.repository.save(conversation)
        except (RedisError, TimeoutError) as exc:
            # PostgreSQL is committed; the next turn compares its timestamp before trusting cache.
            logger.warning("assistant_cache_write_failed error_type=%s", type(exc).__name__)
        logger.info("assistant_reply_result status=success conversation_id=%s message_id=%s reply_type=%s provider=%s model=%s "
            "prompt=%s model_calls=%s tool_calls=%s usageAvailable=%s prompt_tokens=%s completion_tokens=%s elapsed_ms=%.2f",
            conversation.conversation_id, message_id, result.reply_type, result.provider, result.model,
            result.prompt_identity, result.model_calls, result.tool_calls, result.usage_available,
            result.prompt_tokens, result.completion_tokens, (time.monotonic()-started)*1000)
        return AssistantMessageData(conversation_id=conversation.conversation_id, message_id=message_id,
            expires_at=conversation.expires_at, reply_type=result.reply_type,
            text=result.text, recommendation=result.recommendation)

    async def stream_send(self, runtime: AssistantRuntime, conversation_id: UUID | None, text: str):
        started = time.monotonic()
        customer_id = runtime.principal.customer_id
        is_new = conversation_id is None
        conversation_id = conversation_id or uuid4()
        message_id = uuid4()
        token = None
        try:
            async with asyncio.timeout_at(runtime.deadline):
                token = await self.repository.acquire(customer_id, conversation_id)
                conversation = await self._load(customer_id, conversation_id, is_new=is_new)
        except BaseException as exc:
            if token:
                await self._release(customer_id, conversation_id, token, runtime.deadline)
            if isinstance(exc, (TimeoutError, RedisError, ValidationError, SQLAlchemyError)):
                raise AppException("助手暂时无法回复，请稍后再试", 50301, 503) from exc
            raise

        async def events():
            queue = asyncio.Queue()

            async def emit(event, data):
                await queue.put((event, data))

            async def produce():
                try:
                    result = await self._run_turn(runtime, conversation, text, is_new=is_new,
                        message_id=message_id, started=started, emit=emit)
                    await emit("done", result.model_dump(mode="json", by_alias=True))
                except (TimeoutError, RedisError, ValidationError, SQLAlchemyError) as exc:
                    logger.warning("assistant_failure stage=stream error_type=%s", type(exc).__name__)
                    await emit("error", {"code": 50301, "message": "助手暂时无法回复，请稍后再试"})
                except AppException as exc:
                    await emit("error", {"code": exc.code, "message": exc.message})
                except Exception as exc:
                    logger.error("assistant_failure stage=stream error_type=%s", type(exc).__name__)
                    await emit("error", {"code": 50001, "message": "服务暂时异常，请稍后再试"})
                finally:
                    await queue.put(None)

            async def queued():
                while (item := await queue.get()) is not None:
                    yield item

            task = None
            try:
                yield format_sse({"conversationId": str(conversation_id), "messageId": str(message_id)}, event="start")
                task = asyncio.create_task(produce())
                async with heartbeat_stream(queued(), heartbeat_seconds=10,
                    timeout_seconds=max(0.001, runtime.deadline-time.monotonic())) as stream:
                    async for item in stream:
                        yield ": ping\n\n" if item is None else format_sse(item[1], event=item[0])
            except TimeoutError:
                yield format_sse({"code": 50301, "message": "助手回复超时，请稍后再试"}, event="error")
            finally:
                if task is not None:
                    if not task.done():
                        task.cancel()
                    await asyncio.gather(task, return_exceptions=True)
                await self._release(customer_id, conversation_id, token, runtime.deadline)

        return events()

    async def list_conversations(self, runtime, *, page, page_size):
        try:
            async with asyncio.timeout_at(runtime.deadline):
                rows, total = await self.history.list_conversations(runtime.principal.customer_id,
                    page=page, page_size=page_size)
            return AssistantConversationPage(items=[AssistantConversationSummary(conversation_id=row.id,
                title=row.title, created_at=row.created_at, updated_at=row.updated_at) for row in rows],
                page=page, page_size=page_size, total=total)
        except (TimeoutError, SQLAlchemyError) as exc:
            raise AppException("暂时无法读取对话，请稍后再试", 50301, 503) from exc

    async def list_messages(self, runtime, conversation_id, *, page, page_size):
        try:
            async with asyncio.timeout_at(runtime.deadline):
                result = await self.history.list_messages(runtime.principal.customer_id, conversation_id,
                    page=page, page_size=page_size)
            if result is None:
                raise AppException("会话不存在或已删除", 40401, 404)
            rows, total = result
            return AssistantHistoryPage(conversation_id=conversation_id,
                items=[AssistantHistoryMessage(message_id=row.id, role=row.role, text=row.text,
                    created_at=row.created_at, reply_type=row.reply_type, recommendation=row.recommendation)
                    for row in rows], page=page, page_size=page_size, total=total)
        except (TimeoutError, SQLAlchemyError) as exc:
            raise AppException("暂时无法读取对话，请稍后再试", 50301, 503) from exc

    async def clear(self, runtime: AssistantRuntime, conversation_id: UUID):
        customer_id = runtime.principal.customer_id
        token = None
        try:
            cleanup_seconds = min(0.1, max(0, runtime.deadline-time.monotonic()) / 10)
            async with asyncio.timeout_at(runtime.deadline-cleanup_seconds):
                token = await self.repository.acquire(customer_id, conversation_id)
                # Only the current customer's exact key is touched, even for unknown UUIDs.
                await self.history.delete(customer_id, conversation_id)
                await self.repository.delete(customer_id, conversation_id)
        except (TimeoutError, RedisError, SQLAlchemyError) as exc:
            raise AppException("助手暂时无法回复，请稍后再试", 50301, 503) from exc
        finally:
            if token:
                await self._release(customer_id, conversation_id, token, runtime.deadline)

    async def _release(self, customer_id, conversation_id, token, deadline):
        try:
            async with asyncio.timeout_at(deadline):
                await self.repository.release(customer_id, conversation_id, token)
        except (RedisError, TimeoutError):
            # A failed cleanup must not change an already committed successful reply.
            # The short processing TTL still guarantees release after a Redis outage.
            logger.warning("assistant_lock_release_failed conversation_id=%s", conversation_id)
