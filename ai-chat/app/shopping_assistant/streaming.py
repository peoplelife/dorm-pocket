"""App 导购自己的工具增量累加与公开 JSON text 提取。"""

import json
from collections.abc import Awaitable, Callable

from app.answer_generation.service import AnswerGenerator
from app.llm.schemas import LLMMessage, LLMResponse, LLMToolCall


AssistantEmitter = Callable[[str, dict], Awaitable[None]]


def _public_text_prefix(source: str) -> str:
    """只解码顶层 text 字符串已经完整收到的字符，保留未收完的转义。"""
    decoder = json.JSONDecoder()
    index = len(source) - len(source.lstrip())
    if source[index:index + 1] != "{":
        return ""
    index += 1
    while index < len(source):
        while index < len(source) and source[index] in " \r\n\t,":
            index += 1
        try:
            key, index = decoder.raw_decode(source, index)
        except json.JSONDecodeError:
            return ""
        while index < len(source) and source[index].isspace():
            index += 1
        if source[index:index + 1] != ":":
            return ""
        index += 1
        while index < len(source) and source[index].isspace():
            index += 1
        if key != "text":
            try:
                _, index = decoder.raw_decode(source, index)
            except json.JSONDecodeError:
                return ""
            continue
        if source[index:index + 1] != '"':
            return ""
        start = index
        index += 1
        while index < len(source):
            char = source[index]
            if char == '"':
                return json.loads(source[start:index + 1])
            if char == "\\":
                if index + 1 >= len(source):
                    break
                if source[index + 1] == "u":
                    if index + 6 > len(source):
                        break
                    codepoint = int(source[index + 2:index + 6], 16)
                    if 0xD800 <= codepoint <= 0xDBFF:
                        if index + 12 > len(source):
                            break
                        index += 6
                    index += 6
                else:
                    index += 2
            else:
                index += 1
        return json.loads(source[start:index] + '"')
    return ""


async def stream_model_response(generator: AnswerGenerator, messages: list[LLMMessage],
                                emit: AssistantEmitter, *, tools: list[dict] | None = None) -> LLMResponse:
    options = dict(response_format={"type": "json_object"}, thinking=False)
    if tools is not None:
        options.update(tools=tools, tool_choice="auto")
    stream = generator.stream(messages, **options)
    content = ""
    reasoning = ""
    emitted = ""
    calls: dict[int, dict[str, str]] = {}
    usage = None
    finish_reason = None
    last_chunk = None
    try:
        async for chunk in stream:
            last_chunk = chunk
            content += chunk.content
            reasoning += chunk.reasoning_content
            for delta in chunk.tool_calls:
                call = calls.setdefault(delta.index, {"id": "", "name": "", "arguments": ""})
                call["id"] += delta.id
                call["name"] += delta.name
                call["arguments"] += delta.arguments
            if chunk.content and not calls:
                public = _public_text_prefix(content)
                delta_text = public[len(emitted):]
                if delta_text:
                    await emit("delta", {"text": delta_text})
                    emitted = public
            if chunk.usage is not None:
                usage = chunk.usage
            if chunk.finish_reason is not None:
                finish_reason = chunk.finish_reason
    finally:
        await stream.aclose()
    if last_chunk is None or finish_reason not in ("stop", "tool_calls"):
        raise ValueError("模型回复未完整结束")
    return LLMResponse(provider=last_chunk.provider, model=last_chunk.model, content=content,
        reasoning_content=reasoning, finish_reason=finish_reason,
        usage=usage or {}, raw_response={"usage": usage.model_dump()} if usage is not None else {},
        tool_calls=[LLMToolCall(id=call["id"], name=call["name"],
            arguments=json.loads(call["arguments"]), raw_arguments=call["arguments"])
            for _, call in sorted(calls.items())])
