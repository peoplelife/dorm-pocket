from uuid import UUID, uuid4

from redis.asyncio import Redis

from app.core.exceptions import AppException
from app.shopping_assistant.schemas import AssistantConversation


_RELEASE = """
if redis.call('GET', KEYS[1]) == ARGV[1] then
  return redis.call('DEL', KEYS[1])
end
return 0
"""


class ShoppingAssistantRepository:
    def __init__(self, redis: Redis, *, ttl_seconds: int = 1800, lock_seconds: int = 35):
        self.redis = redis
        self.ttl_seconds = ttl_seconds
        self.lock_seconds = lock_seconds

    @staticmethod
    def key(customer_id: str, conversation_id: UUID) -> str:
        return f"assistant:app_customer:{customer_id}:conversation:{conversation_id}"

    async def acquire(self, customer_id: str, conversation_id: UUID) -> str:
        token = str(uuid4())
        acquired = await self.redis.set(self.key(customer_id, conversation_id) + ":processing",
                                        token, nx=True, ex=self.lock_seconds)
        if not acquired:
            raise AppException("正在回复，请稍后操作", 40912, 409)
        return token

    async def release(self, customer_id: str, conversation_id: UUID, token: str):
        await self.redis.eval(_RELEASE, 1, self.key(customer_id, conversation_id) + ":processing", token)

    async def get(self, customer_id: str, conversation_id: UUID) -> AssistantConversation | None:
        value = await self.redis.get(self.key(customer_id, conversation_id))
        return AssistantConversation.model_validate_json(value) if value else None

    async def save(self, conversation: AssistantConversation):
        await self.redis.set(self.key(conversation.customer_id, conversation.conversation_id),
                             conversation.model_dump_json(by_alias=True), ex=self.ttl_seconds)

    async def delete(self, customer_id: str, conversation_id: UUID):
        await self.redis.delete(self.key(customer_id, conversation_id))
