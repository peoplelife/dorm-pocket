import json
import unittest

from app.core.exceptions import AppException
from app.llm.schemas import LLMProviderName, LLMResponse, LLMStreamChunk, LLMToolCall
from app.page_generation.agent import PageAgent
from app.page_generation.schemas import PageAgentResult, PageAgentTextDelta, PageSpec
from tests.test_page_generation import FakeGenerator


class SummaryGenerator(FakeGenerator):
    def __init__(self, responses=None, summary="已生成客户管理页面，可在右侧预览。"):
        super().__init__(responses)
        self.summary = summary
        self.summary_calls = []

    async def stream(self, messages, **kwargs):
        if kwargs.get("tools"):
            async for chunk in super().stream(messages, **kwargs):
                yield chunk
            return
        self.summary_calls.append((messages, kwargs))
        yield LLMStreamChunk(provider=LLMProviderName.DEEPSEEK, model="deepseek-chat", content=self.summary, finish_reason="stop")


class PageGenerationSummaryTests(unittest.IsolatedAsyncioTestCase):
    async def test_only_final_summary_is_displayed_and_uses_verified_results(self):
        generator = SummaryGenerator()
        generator.responses[0].content = "我先查询组件用法，然后创建页面。"
        generator.responses[-1].content = "已生成，下面逐项介绍所有字段、配置和工具结果。"
        events = [event async for event in PageAgent(generator).stream("生成客户管理页面")]
        displayed = "".join(event.content for event in events if isinstance(event, PageAgentTextDelta))
        self.assertEqual(displayed, "已生成客户管理页面，可在右侧预览。")
        self.assertIsInstance(events[-1], PageAgentResult)
        self.assertEqual(events[-1].assistant_message, displayed)
        self.assertEqual(len(generator.summary_calls), 1)
        messages, options = generator.summary_calls[0]
        context = json.loads(messages[-1].content)
        self.assertEqual(context["user_request"], "生成客户管理页面")
        self.assertIsNone(context["previous_page"])
        self.assertEqual(context["current_page"]["title"], "客户管理")
        self.assertEqual(context["preview_row_count"], 3)
        self.assertTrue(context["page_changed"])
        self.assertEqual(context["tool_results"], [{"tool_name": "create_page_spec", "ok": True, "message": ""}])
        self.assertFalse(options.get("thinking"))
        self.assertIsNone(options.get("model"))
        self.assertIsNone(options.get("tools"))

    async def test_partial_update_summary_receives_before_and_after(self):
        original = PageSpec(page_key="customer", title="客户", table={"border": True}, fields=[
            {"key": "name", "label": "客户名称", "kind": "input"},
        ])
        mutation = LLMResponse(provider=LLMProviderName.DEEPSEEK, model="deepseek-chat", content="准备更新。", tool_calls=[
            LLMToolCall(id="patch", name="patch_page_spec", arguments={"table": {"border": False}}),
        ])
        terminal = LLMResponse(provider=LLMProviderName.DEEPSEEK, model="deepseek-chat", content="边框配置现在为 false。")
        generator = SummaryGenerator([mutation, terminal], summary="已取消表格边框。")
        result = await PageAgent(generator).run("取消表格边框", original)
        context = json.loads(generator.summary_calls[0][0][-1].content)
        self.assertTrue(context["previous_page"]["table"]["border"])
        self.assertFalse(context["current_page"]["table"]["border"])
        self.assertFalse(result.page_spec.table.border)
        self.assertTrue(original.table.border)
        self.assertEqual(result.assistant_message, "已取消表格边框。")

    async def test_clarification_skips_summary_and_discards_tool_narration(self):
        response = LLMResponse(provider=LLMProviderName.DEEPSEEK, model="deepseek-chat", content="还要确认一下。", tool_calls=[
            LLMToolCall(id="question", name="ask_clarification", arguments={"question": "需要哪些字段？"}),
        ])
        generator = SummaryGenerator([response])
        events = [event async for event in PageAgent(generator).stream("生成页面")]
        self.assertEqual("".join(event.content for event in events if isinstance(event, PageAgentTextDelta)), "需要哪些字段？")
        self.assertEqual(events[-1].assistant_message, "需要哪些字段？")
        self.assertEqual(generator.summary_calls, [])

    async def test_question_without_mutation_does_not_report_a_page_change(self):
        current = PageSpec(page_key="customer", title="客户", fields=[
            {"key": "name", "label": "客户名称", "kind": "input"},
        ])
        response = LLMResponse(provider=LLMProviderName.DEEPSEEK, model="deepseek-chat", content="此页面只有客户名称字段。")
        generator = SummaryGenerator([response], summary="客户名称用于填写客户的姓名或公司名。")
        result = await PageAgent(generator).run("解释一下客户名称", current)
        context = json.loads(generator.summary_calls[0][0][-1].content)
        self.assertFalse(context["page_changed"])
        self.assertEqual(context["previous_page"], context["current_page"])
        self.assertEqual(context["tool_results"], [])
        self.assertFalse(result.page_changed)

    async def test_empty_summary_is_a_failure_instead_of_replaying_the_execution_draft(self):
        with self.assertRaises(AppException) as raised:
            await PageAgent(SummaryGenerator(summary="")).run("生成客户页面")
        self.assertIn("总结", raised.exception.message)


if __name__ == "__main__":
    unittest.main()
