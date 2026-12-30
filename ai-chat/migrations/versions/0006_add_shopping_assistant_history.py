"""Persist independent App assistant conversations and completed message pairs."""
from alembic import op
import sqlalchemy as sa
from sqlalchemy.dialects import postgresql as pg


revision = "0006_assistant_history"
down_revision = "0005_eval_generation_details"
branch_labels = None
depends_on = None


def upgrade():
    op.create_table("assistant_conversations",
        sa.Column("id", pg.UUID(as_uuid=True), primary_key=True),
        sa.Column("customer_id", sa.String(19), nullable=False),
        sa.Column("title", sa.String(40), nullable=False),
        sa.Column("constraints", pg.JSONB(), nullable=False),
        sa.Column("last_recommendation", pg.JSONB()),
        sa.Column("prompt_identity", sa.String(100), nullable=False),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.Column("updated_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
    )
    op.create_index("ix_assistant_conversations_customer_updated", "assistant_conversations",
        ["customer_id", sa.text("updated_at DESC"), sa.text("id DESC")])
    op.create_table("assistant_messages",
        sa.Column("id", pg.UUID(as_uuid=True), primary_key=True),
        sa.Column("conversation_id", pg.UUID(as_uuid=True),
            sa.ForeignKey("assistant_conversations.id", ondelete="CASCADE"), nullable=False),
        sa.Column("role", sa.String(9), nullable=False),
        sa.Column("text", sa.Text(), nullable=False),
        sa.Column("reply_type", sa.String(20)),
        sa.Column("recommendation", pg.JSONB()),
        sa.Column("created_at", sa.DateTime(timezone=True), nullable=False, server_default=sa.text("now()")),
        sa.CheckConstraint("role IN ('user', 'assistant')", name="ck_assistant_messages_role"),
    )
    op.create_index("ix_assistant_messages_conversation_created", "assistant_messages",
        ["conversation_id", sa.text("created_at DESC"), sa.text("id DESC")])


def downgrade():
    op.drop_table("assistant_messages")
    op.drop_table("assistant_conversations")
