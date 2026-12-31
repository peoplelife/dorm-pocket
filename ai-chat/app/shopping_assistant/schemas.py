from dataclasses import dataclass
from datetime import datetime
from typing import Literal
from uuid import UUID

from pydantic import Field, StringConstraints, model_validator
from typing import Annotated

from app.schemas.shopping_assistant import (
    AssistantSchema, BudgetBasis, Cents, Identifier, Mode, Recommendation,
)


@dataclass(frozen=True, slots=True)
class AssistantPrincipal:
    customer_id: str
    client_type: Literal["h5", "ios", "android"]
    actor_type: str = "app_customer"


@dataclass(slots=True)
class AssistantRuntime:
    principal: AssistantPrincipal
    trace_id: str
    deadline_at: datetime
    deadline: float


class AssistantConstraints(AssistantSchema):
    mode: Mode = "recommend"
    scenario: str | None = Field(default=None, max_length=200)
    budget_cents: Cents | None = None
    budget_basis: BudgetBasis | None = None
    keywords: list[str] = Field(default_factory=list, max_length=100)
    excluded_keywords: list[str] = Field(default_factory=list, max_length=100)
    excluded_variant_ids: list[Identifier] = Field(default_factory=list, max_length=100)

    @model_validator(mode="after")
    def paired_budget(self):
        if (self.budget_cents is None) != (self.budget_basis is None):
            raise ValueError("预算与口径必须同时存在或同时为空")
        return self


class ConstraintChanges(AssistantSchema):
    mode: Mode | None = None
    scenario: str | None = Field(default=None, max_length=200)
    budget_cents: Cents | None = None
    budget_basis: BudgetBasis | None = None
    keywords: list[str] = Field(default_factory=list, max_length=100)
    excluded_keywords: list[str] = Field(default_factory=list, max_length=100)
    excluded_variant_ids: list[Identifier] = Field(default_factory=list, max_length=100)

    def apply_to(self, constraints: AssistantConstraints) -> AssistantConstraints:
        data = constraints.model_dump()
        for field in self.model_fields_set:
            value = getattr(self, field)
            if field in ("excluded_keywords", "excluded_variant_ids"):
                data[field] = list(dict.fromkeys([*data[field], *value]))
            else:
                data[field] = value
        return AssistantConstraints.model_validate(data)


class ModelDecision(AssistantSchema):
    changes: ConstraintChanges = Field(default_factory=ConstraintChanges)
    reply_type: Literal["clarification", "information", "unsupported"] | None = None
    text: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=2000)] | None = None


class ModelExplanation(ModelDecision):
    reply_type: Literal["recommendation", "clarification", "no_match", "information", "unsupported"] | None = None


class ConversationTurn(AssistantSchema):
    role: Literal["user", "assistant"]
    text: str
    message_id: UUID
    created_at: datetime


class LastRecommendationItem(AssistantSchema):
    product_id: Identifier
    variant_id: Identifier
    product_name: str
    variant_name: str
    quantity: int
    reason: str


class LastRecommendation(AssistantSchema):
    message_id: UUID
    mode: Mode
    items: list[LastRecommendationItem]

    @classmethod
    def from_recommendation(cls, message_id: UUID, recommendation: Recommendation):
        return cls(message_id=message_id, mode=recommendation.mode, items=[
            LastRecommendationItem.model_validate(item.model_dump(include=set(LastRecommendationItem.model_fields)))
            for item in recommendation.items
        ])


class AssistantConversation(AssistantSchema):
    conversation_id: UUID
    actor_type: Literal["app_customer"] = "app_customer"
    customer_id: Identifier
    created_at: datetime
    updated_at: datetime
    expires_at: datetime
    constraints: AssistantConstraints = Field(default_factory=AssistantConstraints)
    history: list[ConversationTurn] = Field(default_factory=list, max_length=12)
    last_recommendation: LastRecommendation | None = None
    prompt_identity: str = "shopping_assistant@v1"


class AgentResult(AssistantSchema):
    reply_type: Literal["recommendation", "clarification", "no_match", "information", "unsupported"]
    text: str
    recommendation: Recommendation | None = None
    constraints: AssistantConstraints
    model_calls: int
    tool_calls: int
    usage_available: bool
    prompt_tokens: int | None
    completion_tokens: int | None
    provider: str
    model: str
    prompt_identity: str = "shopping_assistant@v1"
