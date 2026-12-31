import json
import time
import unittest
from datetime import UTC, datetime, timedelta
from uuid import uuid4

from app.llm.schemas import LLMStreamChunk, LLMToolCallDelta, LLMUsage
from app.shopping_assistant.agent import ShoppingAssistantAgent
from app.shopping_assistant.schemas import AssistantConversation, AssistantPrincipal, AssistantRuntime
from tests.test_shopping_assistant import FakeTools, authoritative_result


def chunk(content="", **kwargs):
    return LLMStreamChunk(provider="deepseek", model="deepseek-chat", content=content, **kwargs)


class StreamingGenerator:
    def __init__(self, rounds):
        self.rounds = list(rounds)
        self.calls = []
        self.closed = 0

    async def stream(self, messages, **kwargs):
        self.calls.append(([message.model_copy(deep=True) for message in messages], kwargs))
        try:
            for value in self.rounds.pop(0):
                yield value
        finally:
            self.closed += 1


def tool_round(name, arguments, call_id):
    encoded = json.dumps(arguments, ensure_ascii=False)
    return [chunk(tool_calls=[LLMToolCallDelta(index=0, id=call_id, name=name, arguments=encoded[:8])]),
            chunk(tool_calls=[LLMToolCallDelta(index=0, arguments=encoded[8:])]),
            chunk(finish_reason="tool_calls"),
            chunk(usage=LLMUsage(prompt_tokens=10, completion_tokens=5, total_tokens=15))]


class ShoppingAssistantStreamTests(unittest.IsolatedAsyncioTestCase):
    def setUp(self):
        now = datetime.now(UTC)
        self.runtime = AssistantRuntime(principal=AssistantPrincipal(customer_id="42", client_type="h5"),
            trace_id="stream-test", deadline_at=now + timedelta(seconds=27), deadline=time.monotonic() + 27)
        self.conversation = AssistantConversation(conversation_id=uuid4(), customer_id="42",
            created_at=now, updated_at=now, expires_at=now)
        self.events = []

    async def emit(self, event, data):
        self.events.append((event, data))

    async def test_public_text_arrives_before_completion_without_json_or_reasoning(self):
        generator = StreamingGenerator([[
            chunk('{"changes":{"scenario":"text:不应展示"},"replyType":"clarification","text":"喜'),
            chunk(r'欢哪\u79'),
            chunk(r'cd\n口味？\"好\"'),
            chunk('"}', reasoning_content="private reasoning", finish_reason="stop"),
            chunk(usage=LLMUsage(prompt_tokens=10, completion_tokens=5, total_tokens=15)),
        ]])
        agent = ShoppingAssistantAgent(FakeTools(), generator)
        result = await agent.run(self.runtime, self.conversation, "推荐零食", emit=self.emit)
        deltas = [data["text"] for event, data in self.events if event == "delta"]
        self.assertGreater(len(deltas), 1)
        self.assertEqual("".join(deltas), '喜欢哪种\n口味？"好"')
        self.assertEqual(result.text, '喜欢哪种\n口味？"好"')
        self.assertNotIn("private reasoning", json.dumps(self.events))
        self.assertEqual(generator.closed, 1)

    async def test_fragmented_tool_calls_use_java_card_then_stream_grounded_public_text(self):
        generator = StreamingGenerator([
            tool_round("search_variants", {"changes": {"budgetCents": 500, "budgetBasis": "items"}}, "find"),
            tool_round("build_recommendation", {"changes": {}, "preferredVariants": [
                {"variantId": "101", "reason": "海盐口味"}]}, "build"),
            [chunk('{"replyType":"information","text":"给你挑了'), chunk('海盐饼干。"}', finish_reason="stop")],
        ])
        tools = FakeTools()
        result = await ShoppingAssistantAgent(tools, generator).run(
            self.runtime, self.conversation, "五元以内的咸口零食", emit=self.emit)
        self.assertEqual([name for name, _, _ in tools.calls], ["search_variants", "build_recommendation"])
        self.assertEqual(result.text, "给你挑了海盐饼干。")
        self.assertEqual(result.reply_type, "recommendation")
        self.assertEqual(result.recommendation.model_dump(mode="json", by_alias=True), authoritative_result()["recommendation"])
        self.assertEqual("".join(data["text"] for event, data in self.events if event == "delta"), result.text)
        self.assertEqual(result.model_calls, 3)
        self.assertEqual(result.tool_calls, 2)
        self.assertNotIn("tools", generator.calls[-1][1])

    async def test_public_explanation_keeps_the_authoritative_recommendation_and_reply_type(self):
        for reply_type in ("recommendation", "no_match"):
            with self.subTest(reply_type=reply_type):
                expected = authoritative_result()
                if reply_type == "no_match":
                    expected = {"replyType": "no_match", "text": "当前没有匹配的零食。", "recommendation": None}

                class ResultTools(FakeTools):
                    async def call(self, name, arguments, runtime):
                        value = await super().call(name, arguments, runtime)
                        return expected if name == "build_recommendation" else value

                tools = ResultTools()
                generator = StreamingGenerator([
                    tool_round("search_variants", {"changes": {"budgetCents": 500, "budgetBasis": "items"}}, "find"),
                    tool_round("build_recommendation", {"changes": {}, "preferredVariants": [
                        {"variantId": "101", "reason": "海盐口味"}]}, "build"),
                    [chunk(json.dumps({"replyType": "no_match" if reply_type == "recommendation" else "recommendation",
                                       "text": "这是按你的条件查询的结果。"},
                                      ensure_ascii=False), finish_reason="stop")],
                ])
                result = await ShoppingAssistantAgent(tools, generator).run(
                    self.runtime, self.conversation, "有甜的零食", emit=self.emit)
                self.assertEqual(result.reply_type, expected["replyType"])
                self.assertEqual(result.text, "这是按你的条件查询的结果。")
                card = result.recommendation.model_dump(mode="json", by_alias=True) if result.recommendation else None
                self.assertEqual(card, expected["recommendation"])
                self.assertEqual(result.constraints.budget_cents, 500)
                self.assertEqual((result.model_calls, result.tool_calls), (3, 2))

    async def test_completed_card_does_not_exceed_existing_model_round_limit(self):
        generator = StreamingGenerator([
            tool_round("search_variants", {"changes": {"budgetCents": 500, "budgetBasis": "items"}}, "find"),
            tool_round("build_recommendation", {"changes": {}, "preferredVariants": [
                {"variantId": "101", "reason": "海盐口味"}]}, "build"),
        ])
        result = await ShoppingAssistantAgent(FakeTools(), generator, max_model_rounds=2).run(
            self.runtime, self.conversation, "推荐", emit=self.emit)
        deltas = [data["text"] for event, data in self.events if event == "delta"]
        self.assertEqual(deltas, [authoritative_result()["text"]])
        self.assertEqual(result.model_calls, 2)


if __name__ == "__main__":
    unittest.main()
