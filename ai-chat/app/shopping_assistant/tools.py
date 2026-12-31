"""The complete read-only tool allowlist owned by the App assistant."""

from pydantic import Field, field_validator

from app.schemas.shopping_assistant import (
    BuildRecommendationResult, CartFact, CategoriesResult,
    EmptyToolInput, GetVariantsInput, GetVariantsResult, PreferredVariant, SearchVariantsInput,
    SearchVariantsResult, ShopRules,
)
from app.shopping_assistant.schemas import ConstraintChanges


class AssistantToolInput(EmptyToolInput):
    changes: ConstraintChanges = Field(description="本次工具执行前更新的对话条件；没有变化时传空对象。")


class SearchVariantsToolInput(AssistantToolInput, SearchVariantsInput):
    pass


class GetVariantsToolInput(AssistantToolInput, GetVariantsInput):
    pass


class BuildRecommendationToolInput(AssistantToolInput):
    preferred_variants: list[PreferredVariant] = Field(max_length=12)

    @field_validator("preferred_variants")
    @classmethod
    def unique_variants(cls, value):
        ids = [item.variant_id for item in value]
        if len(ids) != len(set(ids)):
            raise ValueError("候选规格不能重复")
        return value


TOOL_INPUTS = {
    "list_categories": AssistantToolInput,
    "search_variants": SearchVariantsToolInput,
    "get_variants": GetVariantsToolInput,
    "get_shop_rules": AssistantToolInput,
    "get_current_cart": AssistantToolInput,
    "build_recommendation": BuildRecommendationToolInput,
}

TOOL_OUTPUTS = {
    "list_categories": CategoriesResult,
    "search_variants": SearchVariantsResult,
    "get_variants": GetVariantsResult,
    "get_shop_rules": ShopRules,
    "get_current_cart": CartFact,
    "build_recommendation": BuildRecommendationResult,
}

_DESCRIPTIONS = {
    "list_categories": "查询本店当前可选分类，只读。",
    "search_variants": "按关键词、分类、普通单价上限和排除项搜索具体可售规格，最多24个候选。关键词为字面匹配；仅有夜宵等场景时可不填关键词和分类，查询本店实际候选。",
    "get_variants": "核对本轮或当前历史中已经出现的规格资料、普通价格和可售量，不得猜测规格ID。",
    "get_shop_rules": "读取当前配送费和免配送门槛；null表示未启用，0表示始终免配送。",
    "get_current_cart": "只读当前客户本人的普通购物袋；只有用户要求基于购物袋凑单时调用。",
    "build_recommendation": "提供本轮查到的候选 preferredVariants 及条件更新 changes；模式、预算和预算口径由执行节点从更新后的对话条件填入。Java只读核算并返回最终卡片和金额，不执行加购。没有候选时 preferredVariants 传空数组，返回正常无匹配说明并结束本轮。",
}


def tool_definitions() -> list[dict]:
    return [
        {"type": "function", "function": {
            "name": name,
            "description": _DESCRIPTIONS[name],
            "parameters": schema.model_json_schema(by_alias=True),
        }}
        for name, schema in TOOL_INPUTS.items()
    ]
