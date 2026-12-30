"""HTTP contracts shared by the assistant API and the private Java tool boundary."""

from datetime import datetime
from typing import Annotated, Literal
from uuid import UUID

from pydantic import ConfigDict, Field, StringConstraints, field_validator, model_validator

from app.schemas.base import BaseSchema


Identifier = Annotated[str, StringConstraints(pattern=r"^[1-9][0-9]{0,18}$")]
Cents = Annotated[int, Field(strict=True, ge=0, le=2147483647)]
Quantity = Annotated[int, Field(strict=True, ge=0)]
ShortReason = Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=200)]
BudgetBasis = Literal["items", "additional_items", "estimated_total"]
Mode = Literal["recommend", "top_up"]
Availability = Literal["available", "sold_out", "unavailable", "not_found"]


class AssistantSchema(BaseSchema):
    model_config = ConfigDict(extra="forbid")


class AssistantMessageInput(AssistantSchema):
    conversation_id: UUID | None = None
    text: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=500)]


class BaseCartItem(AssistantSchema):
    variant_id: Identifier
    quantity: Annotated[int, Field(strict=True, ge=1, le=99)]
    selected: bool


class RecommendationItem(AssistantSchema):
    product_id: Identifier
    variant_id: Identifier
    product_name: str
    variant_name: str
    cover_image_url: str
    quantity: Annotated[int, Field(strict=True, ge=1, le=10)]
    unit_price_cents: Cents
    line_amount_cents: Cents
    available_quantity: Quantity
    reason: ShortReason


class Recommendation(AssistantSchema):
    mode: Mode
    budget_cents: Cents | None
    budget_basis: BudgetBasis | None
    items: list[RecommendationItem] = Field(min_length=1, max_length=3)
    base_cart_items: list[BaseCartItem] = Field(max_length=100)
    base_items_amount_cents: Cents
    added_items_amount_cents: Cents
    estimated_items_amount_cents: Cents
    estimated_delivery_fee_cents: Cents
    estimated_total_cents: Cents
    free_delivery_threshold_cents: Cents | None
    remaining_for_free_delivery_cents: Cents | None

    @model_validator(mode="after")
    def valid_authoritative_result(self):
        if (self.budget_cents is None) != (self.budget_basis is None):
            raise ValueError("预算与预算口径须同时提供")
        ids = [item.variant_id for item in self.items]
        if len(ids) != len(set(ids)):
            raise ValueError("推荐规格不能重复")
        return self


class BuildRecommendationResult(AssistantSchema):
    reply_type: Literal["recommendation", "information", "no_match"]
    text: Annotated[str, StringConstraints(strip_whitespace=True, min_length=1, max_length=2000)]
    recommendation: Recommendation | None

    @model_validator(mode="after")
    def recommendation_matches_type(self):
        if (self.reply_type == "recommendation") != (self.recommendation is not None):
            raise ValueError("推荐与回复类型不一致")
        return self


class AssistantMessageData(AssistantSchema):
    conversation_id: UUID
    message_id: UUID
    expires_at: datetime
    reply_type: Literal["recommendation", "clarification", "no_match", "information", "unsupported"]
    text: Annotated[str, StringConstraints(min_length=1, max_length=2000)]
    recommendation: Recommendation | None


class AssistantConversationSummary(AssistantSchema):
    conversation_id: UUID
    title: str
    created_at: datetime
    updated_at: datetime


class AssistantConversationPage(AssistantSchema):
    items: list[AssistantConversationSummary]
    page: int
    page_size: int
    total: int


class AssistantHistoryMessage(AssistantSchema):
    message_id: UUID
    role: Literal["user", "assistant"]
    text: str
    created_at: datetime
    reply_type: Literal["recommendation", "clarification", "no_match", "information", "unsupported"] | None
    recommendation: Recommendation | None


class AssistantHistoryPage(AssistantSchema):
    conversation_id: UUID
    items: list[AssistantHistoryMessage]
    page: int
    page_size: int
    total: int


class EmptyToolInput(AssistantSchema):
    pass


class SearchVariantsInput(AssistantSchema):
    keyword: Annotated[str, StringConstraints(strip_whitespace=True, max_length=80)] | None = None
    category_id: Identifier | None = None
    max_unit_price_cents: Cents | None = None
    excluded_keywords: list[Annotated[str, StringConstraints(min_length=1, max_length=80)]] = Field(default_factory=list, max_length=100)
    excluded_variant_ids: list[Identifier] = Field(default_factory=list, max_length=100)


class CandidateVariant(AssistantSchema):
    product_id: Identifier
    variant_id: Identifier
    product_name: str
    variant_name: str
    description: str = Field(max_length=500)
    description_truncated: bool
    price_cents: Cents
    available_quantity: Quantity


class SearchVariantsResult(AssistantSchema):
    items: list[CandidateVariant] = Field(max_length=24)
    has_more: bool


class GetVariantsInput(AssistantSchema):
    variant_ids: list[Identifier] = Field(min_length=1, max_length=100)

    @field_validator("variant_ids")
    @classmethod
    def unique_ids(cls, value):
        if len(value) != len(set(value)):
            raise ValueError("规格不能重复")
        return value


class VariantFact(AssistantSchema):
    variant_id: Identifier
    availability: Availability
    product_id: Identifier | None
    product_name: str | None
    variant_name: str | None
    description: str | None
    price_cents: Cents | None
    available_quantity: Quantity


class GetVariantsResult(AssistantSchema):
    items: list[VariantFact] = Field(max_length=100)


class ShopRules(AssistantSchema):
    delivery_fee_cents: Cents
    free_delivery_threshold_cents: Cents | None


class Category(AssistantSchema):
    id: Identifier
    name: str


class CategoriesResult(AssistantSchema):
    items: list[Category]


class CartFactItem(AssistantSchema):
    variant_id: Identifier
    quantity: Annotated[int, Field(strict=True, ge=1, le=99)]
    selected: bool
    availability: Availability
    price_cents: Cents | None
    available_quantity: Quantity


class CartFact(AssistantSchema):
    items: list[CartFactItem] = Field(max_length=100)


class PreferredVariant(AssistantSchema):
    variant_id: Identifier
    reason: ShortReason


class BuildRecommendationInput(AssistantSchema):
    mode: Mode
    budget_cents: Cents | None
    budget_basis: BudgetBasis | None
    preferred_variants: list[PreferredVariant] = Field(max_length=12)

    @model_validator(mode="after")
    def paired_budget_and_unique_variants(self):
        if (self.budget_cents is None) != (self.budget_basis is None):
            raise ValueError("预算与预算口径须同时提供")
        ids = [item.variant_id for item in self.preferred_variants]
        if len(ids) != len(set(ids)):
            raise ValueError("候选规格不能重复")
        return self


class JavaToolResponse(AssistantSchema):
    code: int
    success: bool
    message: str
    data: dict | None
    details: dict | list | None
    trace_id: str
    timestamp: datetime
