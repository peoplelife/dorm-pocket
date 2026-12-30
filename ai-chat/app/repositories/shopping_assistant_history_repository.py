from datetime import UTC, datetime, timedelta

from sqlalchemy import delete, func, select

from app.core.exceptions import AppException
from app.db.session import AsyncSessionLocal
from app.models.shopping_assistant import AssistantConversationRecord, AssistantMessageRecord
from app.shopping_assistant.schemas import AssistantConversation, ConversationTurn


class ShoppingAssistantHistoryRepository:
    def __init__(self, session_factory=AsyncSessionLocal):
        self.session_factory = session_factory

    async def get_conversation(self, customer_id, conversation_id):
        async with self.session_factory() as session:
            return (await session.execute(select(AssistantConversationRecord).where(
                AssistantConversationRecord.id == conversation_id,
                AssistantConversationRecord.customer_id == customer_id,
            ))).scalar_one_or_none()

    async def load_context(self, conversation, *, ttl_seconds):
        async with self.session_factory() as session:
            rows = (await session.execute(select(AssistantMessageRecord).where(
                AssistantMessageRecord.conversation_id == conversation.id,
            ).order_by(AssistantMessageRecord.created_at.desc(), AssistantMessageRecord.id.desc())
                .limit(12))).scalars().all()
        return AssistantConversation(conversation_id=conversation.id, customer_id=conversation.customer_id,
            created_at=conversation.created_at, updated_at=conversation.updated_at,
            expires_at=datetime.now(UTC) + timedelta(seconds=ttl_seconds),
            constraints=conversation.constraints, last_recommendation=conversation.last_recommendation,
            prompt_identity=conversation.prompt_identity,
            history=[ConversationTurn(role=row.role, text=row.text, message_id=row.id,
                created_at=row.created_at) for row in reversed(rows)])

    async def save_turn(self, conversation, user, assistant, *, reply_type, recommendation, is_new):
        async with self.session_factory() as session, session.begin():
            if is_new:
                record = AssistantConversationRecord(id=conversation.conversation_id,
                    customer_id=conversation.customer_id, title=user.text[:40],
                    created_at=conversation.created_at)
                session.add(record)
            else:
                record = (await session.execute(select(AssistantConversationRecord).where(
                    AssistantConversationRecord.id == conversation.conversation_id,
                    AssistantConversationRecord.customer_id == conversation.customer_id,
                ))).scalar_one_or_none()
                if record is None:
                    raise AppException("会话不存在或已删除", 40401, 404)
            record.updated_at = conversation.updated_at
            record.constraints = conversation.constraints.model_dump(mode="json", by_alias=True)
            record.last_recommendation = conversation.last_recommendation.model_dump(mode="json", by_alias=True) \
                if conversation.last_recommendation else None
            record.prompt_identity = conversation.prompt_identity
            await session.flush()
            session.add_all([
                AssistantMessageRecord(id=user.message_id, conversation_id=record.id,
                    role="user", text=user.text, created_at=user.created_at),
                AssistantMessageRecord(id=assistant.message_id, conversation_id=record.id,
                    role="assistant", text=assistant.text, created_at=assistant.created_at,
                    reply_type=reply_type, recommendation=recommendation.model_dump(mode="json", by_alias=True)
                        if recommendation else None),
            ])

    async def list_conversations(self, customer_id, *, page, page_size):
        async with self.session_factory() as session:
            condition = AssistantConversationRecord.customer_id == customer_id
            total = (await session.execute(select(func.count()).select_from(AssistantConversationRecord)
                .where(condition))).scalar_one()
            rows = (await session.execute(select(AssistantConversationRecord).where(condition)
                .order_by(AssistantConversationRecord.updated_at.desc(), AssistantConversationRecord.id.desc())
                .offset((page - 1) * page_size).limit(page_size))).scalars().all()
            return list(rows), total

    async def list_messages(self, customer_id, conversation_id, *, page, page_size):
        async with self.session_factory() as session:
            owned = (await session.execute(select(AssistantConversationRecord.id).where(
                AssistantConversationRecord.id == conversation_id,
                AssistantConversationRecord.customer_id == customer_id,
            ))).scalar_one_or_none()
            if owned is None:
                return None
            condition = AssistantMessageRecord.conversation_id == conversation_id
            total = (await session.execute(select(func.count()).select_from(AssistantMessageRecord)
                .where(condition))).scalar_one()
            rows = (await session.execute(select(AssistantMessageRecord).where(condition)
                .order_by(AssistantMessageRecord.created_at.desc(), AssistantMessageRecord.id.desc())
                .offset((page - 1) * page_size).limit(page_size))).scalars().all()
            return list(reversed(rows)), total

    async def delete(self, customer_id, conversation_id):
        async with self.session_factory() as session, session.begin():
            await session.execute(delete(AssistantConversationRecord).where(
                AssistantConversationRecord.id == conversation_id,
                AssistantConversationRecord.customer_id == customer_id,
            ))
