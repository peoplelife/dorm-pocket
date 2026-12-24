from collections.abc import Sequence
from dataclasses import dataclass

from app.llm.schemas import LLMMessage
from app.prompts.rag import RAG_QA_PROMPT_ID, RAG_QA_PROMPT_VERSION
from app.prompts.service import prompt_service


@dataclass(frozen=True)
class RagAnswerInput:
    context: str
    messages: list[LLMMessage]
    prompt_version: str | None
    fallback_answer: str | None


def build_rag_answer_input(*, question: str, sources: Sequence[tuple[str, str]]) -> RagAnswerInput:
    if not sources:
        return RagAnswerInput(
            context="", messages=[], prompt_version=None,
            fallback_answer="根据当前知识库无法确认。",
        )

    context = "\n".join(
        f"[{index}] {file_name}: {content[:1200]}"
        for index, (file_name, content) in enumerate(sources, 1)
    )
    messages = prompt_service.render_by_prompt_id(
        prompt_id=RAG_QA_PROMPT_ID, version=RAG_QA_PROMPT_VERSION,
        variables={"user_question": question, "retrieved_context": context},
    )
    return RagAnswerInput(
        context=context, messages=messages,
        prompt_version=f"{RAG_QA_PROMPT_ID}@{RAG_QA_PROMPT_VERSION}", fallback_answer=None,
    )
