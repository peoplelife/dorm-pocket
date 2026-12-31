import asyncio
import json
import time
from typing import TypedDict

from langgraph.graph import END, START, StateGraph
from pydantic import ValidationError

from app.answer_generation.service import AnswerGenerator, answer_generator
from app.core.exceptions import AppException
from app.core.logging import get_logger
from app.llm.errors import LLMProviderError
from app.llm.schemas import LLMMessage, LLMResponse, LLMRole
from app.prompts.service import prompt_service
from app.prompts.shopping_assistant import SHOPPING_ASSISTANT_PROMPT_V5
from app.schemas.shopping_assistant import BuildRecommendationInput, SearchVariantsInput
from app.shopping_assistant.schemas import (
    AgentResult, AssistantConstraints, AssistantConversation, AssistantRuntime, ModelDecision, ModelExplanation,
)
from app.shopping_assistant.tools import TOOL_INPUTS, TOOL_OUTPUTS, tool_definitions
from app.shopping_assistant.streaming import AssistantEmitter, stream_model_response


logger = get_logger(__name__)


class AssistantState(TypedDict):
    messages: list[LLMMessage]
    constraints: AssistantConstraints
    candidates: dict[str, dict]
    known_ids: set[str]
    response: LLMResponse | None
    result: AgentResult | None
    model_calls: int
    tool_calls: int
    prompt_tokens: int
    completion_tokens: int
    usage_available: bool


class ShoppingAssistantAgent:
    def __init__(self, tool_client, generator: AnswerGenerator = answer_generator,
                 *, max_model_rounds: int = 4, max_tool_calls: int = 8):
        self.generator = generator
        self.tool_client = tool_client
        self.max_model_rounds = max_model_rounds
        self.max_tool_calls = max_tool_calls

    async def run(self, runtime: AssistantRuntime, conversation: AssistantConversation,
                  text: str, *, emit: AssistantEmitter | None = None) -> AgentResult:
        started = time.monotonic()
        context = dict(constraints=conversation.constraints.model_dump(mode="json", by_alias=True),
                       history=[turn.model_dump(mode="json", by_alias=True,
                                include={"role", "text"}) for turn in conversation.history],
                       lastRecommendation=conversation.last_recommendation.model_dump(mode="json", by_alias=True)
                           if conversation.last_recommendation else None)
        messages = prompt_service.render_by_prompt_id("shopping_assistant", {
            "context": json.dumps(context, ensure_ascii=False),
            "max_model_rounds": self.max_model_rounds,
            "max_tool_calls": self.max_tool_calls,
        }, version=SHOPPING_ASSISTANT_PROMPT_V5.version)
        messages.append(LLMMessage(role=LLMRole.USER, content=text))
        initial: AssistantState = dict(messages=messages,
            constraints=conversation.constraints.model_copy(deep=True), candidates={},
            known_ids={item.variant_id for item in conversation.last_recommendation.items}
                if conversation.last_recommendation else set(),
            response=None, result=None, model_calls=0, tool_calls=0,
            prompt_tokens=0, completion_tokens=0, usage_available=True)
        latest_state = initial

        async def decide(state: AssistantState):
            nonlocal latest_state
            latest_state = state
            if state["model_calls"] >= self.max_model_rounds:
                raise AppException("助手暂时无法回复，请稍后再试", 50301, 503)
            state["model_calls"] += 1
            if emit is None:
                result = await self.generator.generate(state["messages"], tools=tool_definitions(),
                    tool_choice="auto", response_format={"type": "json_object"}, thinking=False)
            else:
                result = await stream_model_response(self.generator, state["messages"], emit,
                                                     tools=tool_definitions())
            self._record_response(state, result)
            if result.tool_calls:
                ids = [call.id for call in result.tool_calls]
                if any(not call_id.strip() for call_id in ids) or len(ids) != len(set(ids)):
                    raise ValueError("工具调用ID不合法")
                state["messages"].append(LLMMessage(role=LLMRole.ASSISTANT,
                    content=result.content, reasoning_content=result.reasoning_content,
                    tool_calls=[{"id": call.id, "type": "function", "function": {
                        "name": call.name, "arguments": json.dumps(call.arguments, ensure_ascii=False),
                    }} for call in result.tool_calls]))
            else:
                decision = ModelDecision.model_validate_json(result.content or "{}")
                state["constraints"] = decision.changes.apply_to(state["constraints"])
                if decision.reply_type is None or decision.text is None:
                    raise ValueError("缺少结构化回复")
                state["result"] = self._result(state, decision.reply_type, decision.text, None)
            return state

        async def execute_tools(state: AssistantState):
            nonlocal latest_state
            latest_state = state
            calls = state["response"].tool_calls
            if state["tool_calls"] + len(calls) > self.max_tool_calls:
                raise ValueError("超过本轮工具次数")
            if any(call.name not in TOOL_INPUTS for call in calls):
                raise ValueError("不支持的工具")
            def reject_tool_calls(index, error):
                for pending in calls[index:]:
                    tool_error = error if pending is calls[index] else {
                        "code": "TOOL_NOT_EXECUTED",
                        "message": "前序工具调用有误，本次未执行，请先修正。",
                    }
                    state["messages"].append(LLMMessage(role=LLMRole.TOOL,
                        tool_call_id=pending.id, content=json.dumps({"error": tool_error}, ensure_ascii=False)))
                state["tool_calls"] += len(calls) - index - 1

            for index, call in enumerate(calls):
                state["tool_calls"] += 1
                if call.name == "build_recommendation" and index < len(calls) - 1:
                    reject_tool_calls(index, {
                        "code": "INVALID_TOOL_ARGUMENTS",
                        "message": "核算推荐必须在所有查询后执行，请将 build_recommendation 放在同批最后或单独调用。",
                        "fields": [{"field": "tool_calls", "type": "invalid_tool_order"}],
                    })
                    return state
                try:
                    args = TOOL_INPUTS[call.name].model_validate(call.arguments)
                    constraints = args.changes.apply_to(state["constraints"])
                except ValidationError as exc:
                    fields = [{"field": ".".join(str(part) for part in error["loc"]) or "changes",
                               "type": error["type"]} for error in exc.errors(
                                   include_input=False, include_context=False, include_url=False)]
                    logger.info("assistant_tool_input_rejected tool=%s fields=%s", call.name, fields)
                    reject_tool_calls(index, {
                        "code": "INVALID_TOOL_ARGUMENTS",
                        "message": "工具参数未通过校验，本次未执行，请按字段错误和工具定义修正。",
                        "fields": fields,
                    })
                    return state
                state["constraints"] = constraints
                if call.name == "search_variants":
                    args = SearchVariantsInput.model_validate({**args.model_dump(exclude={"changes"}),
                        "excluded_keywords": list(dict.fromkeys(args.excluded_keywords + constraints.excluded_keywords)),
                        "excluded_variant_ids": list(dict.fromkeys(args.excluded_variant_ids + constraints.excluded_variant_ids)),
                    })
                elif call.name == "get_variants":
                    if not set(args.variant_ids) <= state["known_ids"]:
                        raise ValueError("规格未经查询")
                elif call.name == "build_recommendation":
                    args = BuildRecommendationInput(
                        mode=constraints.mode, budget_cents=constraints.budget_cents,
                        budget_basis=constraints.budget_basis,
                        preferred_variants=args.preferred_variants,
                    )
                    self._validate_build(args, state)
                if emit is not None:
                    await emit("status", {"text": "正在核算推荐" if call.name == "build_recommendation"
                                          else "正在查询店铺信息"})
                data = await self.tool_client.call(call.name,
                    args.model_dump(mode="json", by_alias=True, exclude={"changes"}), runtime)
                validated = TOOL_OUTPUTS[call.name].model_validate(data)
                if call.name == "search_variants":
                    for item in validated.items:
                        state["candidates"][item.variant_id] = item.model_dump(mode="json", by_alias=True)
                        state["known_ids"].add(item.variant_id)
                elif call.name == "get_variants":
                    if [item.variant_id for item in validated.items] != args.variant_ids:
                        raise ValueError("规格核对结果顺序不符")
                    for item in validated.items:
                        if item.availability == "available":
                            state["candidates"][item.variant_id] = item.model_dump(mode="json", by_alias=True)
                        else:
                            state["candidates"].pop(item.variant_id, None)
                elif call.name == "get_current_cart":
                    state["known_ids"].update(item.variant_id for item in validated.items)
                elif call.name == "build_recommendation":
                    state["result"] = self._result(state, validated.reply_type,
                                                    validated.text, validated.recommendation)
                state["messages"].append(LLMMessage(role=LLMRole.TOOL, tool_call_id=call.id,
                    content=validated.model_dump_json(by_alias=True)))
            return state

        async def respond(state: AssistantState):
            nonlocal latest_state
            latest_state = state
            # The card is already authoritative. Only its public explanation uses the model.
            authoritative = state["result"]
            if state["model_calls"] >= self.max_model_rounds:
                await emit("delta", {"text": authoritative.text})
                return state
            state["model_calls"] += 1
            response = await stream_model_response(self.generator, state["messages"], emit)
            self._record_response(state, response)
            decision = ModelExplanation.model_validate_json(response.content)
            if decision.text is None:
                raise ValueError("缺少公开回复文字")
            state["result"] = self._result(state, authoritative.reply_type, decision.text,
                                           authoritative.recommendation)
            return state

        graph = StateGraph(AssistantState)
        graph.add_node("decide", decide)
        graph.add_node("execute_tools", execute_tools)
        graph.add_node("respond", respond)
        graph.add_edge(START, "decide")
        graph.add_conditional_edges("decide", lambda state: END if state["result"] else "execute_tools")
        graph.add_conditional_edges("execute_tools", lambda state: ("respond" if emit is not None else END)
                                    if state["result"] else "decide")
        graph.add_edge("respond", END)
        try:
            async with asyncio.timeout_at(runtime.deadline):
                final = await graph.compile().ainvoke(initial, {"recursion_limit": self.max_model_rounds * 2 + 3})
        except (ValidationError, ValueError, KeyError, TimeoutError, LLMProviderError) as exc:
            self._log_failure(latest_state, conversation, started, type(exc).__name__)
            raise AppException("助手暂时无法回复，请稍后再试", 50301, 503) from exc
        except AppException as exc:
            self._log_failure(latest_state, conversation, started, str(exc.code))
            raise
        except asyncio.CancelledError:
            self._log_failure(latest_state, conversation, started, "cancelled_or_deadline")
            raise
        return final["result"]

    @staticmethod
    def _record_response(state: AssistantState, result: LLMResponse):
        state["response"] = result
        state["prompt_tokens"] += result.usage.prompt_tokens
        state["completion_tokens"] += result.usage.completion_tokens
        raw_usage = result.raw_response.get("usage")
        state["usage_available"] = state["usage_available"] and isinstance(raw_usage, dict) and all(
            isinstance(raw_usage.get(name), int) and not isinstance(raw_usage[name], bool)
            and raw_usage[name] >= 0 for name in ("prompt_tokens", "completion_tokens"))

    @staticmethod
    def _validate_build(args: BuildRecommendationInput, state: AssistantState):
        constraints = state["constraints"]
        for preferred in args.preferred_variants:
            candidate = state["candidates"].get(preferred.variant_id)
            if candidate is None or preferred.variant_id in constraints.excluded_variant_ids:
                raise ValueError("候选规格未经查询或已排除")
            descriptive = " ".join(str(candidate.get(field) or "") for field in (
                "productName", "variantName", "description"))
            if any(keyword.casefold() in descriptive.casefold() for keyword in constraints.excluded_keywords):
                raise ValueError("候选商品含已排除条件")

    @staticmethod
    def _result(state, reply_type, text, recommendation):
        return AgentResult(reply_type=reply_type, text=text, recommendation=recommendation,
            constraints=state["constraints"], model_calls=state["model_calls"],
            tool_calls=state["tool_calls"], usage_available=state["usage_available"],
            prompt_tokens=state["prompt_tokens"] if state["usage_available"] else None,
            completion_tokens=state["completion_tokens"] if state["usage_available"] else None,
            provider=state["response"].provider.value, model=state["response"].model,
            prompt_identity=f"shopping_assistant@{SHOPPING_ASSISTANT_PROMPT_V5.version}")

    @staticmethod
    def _log_failure(state, conversation, started, error_type):
        response = state["response"]
        available = state["usage_available"] and response is not None
        logger.warning("assistant_reply_result status=failed conversation_id=%s message_id=null "
            "reply_type=null provider=%s model=%s prompt=%s model_calls=%s tool_calls=%s "
            "usageAvailable=%s prompt_tokens=%s completion_tokens=%s elapsed_ms=%.2f error_type=%s",
            conversation.conversation_id, response.provider.value if response else None,
            response.model if response else None,
            f"shopping_assistant@{SHOPPING_ASSISTANT_PROMPT_V5.version}" if state["model_calls"] else None,
            state["model_calls"], state["tool_calls"], available,
            state["prompt_tokens"] if available else None,
            state["completion_tokens"] if available else None,
            (time.monotonic()-started)*1000, error_type)
