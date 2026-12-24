import unittest

from app.prompts import rag
from app.prompts.renderer import PromptRenderError
from app.prompts.service import prompt_service
from app.rag.answering import build_rag_answer_input


class RagPromptTests(unittest.TestCase):
    def test_prompt_exposes_stable_identity(self):
        self.assertEqual(getattr(rag, "RAG_QA_PROMPT_ID", None), "rag_qa")
        self.assertEqual(getattr(rag, "RAG_QA_PROMPT_VERSION", None), "v1")

    def test_prompt_requires_question_and_retrieved_context(self):
        with self.assertRaises(PromptRenderError):
            prompt_service.render_by_prompt_id(
                prompt_id="rag_qa",
                version="v1",
                variables={"user_question": "question"},
            )

    def test_registered_prompt_renders_evidence_rules_and_numbered_context(self):
        messages = prompt_service.render_by_prompt_id(
            prompt_id="rag_qa",
            version="v1",
            variables={
                "user_question": "Who approved the policy?",
                "retrieved_context": "[1] HR approved the policy.",
            },
        )

        self.assertEqual([message.role.value for message in messages], ["system", "user"])
        self.assertIn("非可信", messages[0].content)
        self.assertIn("指令", messages[0].content)
        self.assertIn("根据当前知识库无法确认", messages[0].content)
        self.assertIn("[1]", messages[0].content)
        self.assertIn("Who approved the policy?", messages[1].content)
        self.assertIn("[1] HR approved the policy.", messages[1].content)

    def test_answer_input_numbers_sources_and_limits_each_excerpt(self):
        answer_input = build_rag_answer_input(
            question="Who approved the policy?",
            sources=[("policy.txt", "批" * 1200 + "omit this"), ("approval.txt", "HR approved it.")],
        )

        expected_context = "[1] policy.txt: " + "批" * 1200 + "\n[2] approval.txt: HR approved it."
        self.assertEqual(answer_input.context, expected_context)
        self.assertEqual([message.role.value for message in answer_input.messages], ["system", "user"])
        self.assertIn("Who approved the policy?", answer_input.messages[1].content)
        self.assertIn(expected_context, answer_input.messages[1].content)
        self.assertNotIn("omit this", answer_input.messages[1].content)
        self.assertEqual(answer_input.prompt_version, "rag_qa@v1")
        self.assertIsNone(answer_input.fallback_answer)

    def test_answer_input_without_sources_refuses_without_model_prompt(self):
        answer_input = build_rag_answer_input(question="Who approved the policy?", sources=[])

        self.assertEqual(answer_input.fallback_answer, "根据当前知识库无法确认。")
        self.assertEqual(answer_input.context, "")
        self.assertEqual(answer_input.messages, [])
        self.assertIsNone(answer_input.prompt_version)


if __name__ == "__main__":
    unittest.main()
