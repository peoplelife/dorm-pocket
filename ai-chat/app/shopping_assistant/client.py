import time

import httpx
from pydantic import ValidationError

from app.core.exceptions import AppException
from app.schemas.shopping_assistant import JavaToolResponse
from app.shopping_assistant.schemas import AssistantRuntime
from app.shopping_assistant.tools import TOOL_INPUTS


class AssistantToolClient:
    def __init__(self, base_url: str, service_token: str, *, transport=None):
        self.base_url = base_url.rstrip("/")
        self.service_token = service_token
        self.transport = transport

    async def call(self, name: str, arguments: dict, runtime: AssistantRuntime) -> dict:
        if name not in TOOL_INPUTS:
            raise AppException("助手暂时无法回复，请稍后再试", 50301, 503)
        if not self.base_url or not self.service_token.strip():
            raise AppException("AI 助手暂未开放", 50302, 503)
        remaining = runtime.deadline - time.monotonic()
        if remaining <= 0:
            raise AppException("助手暂时无法回复，请稍后再试", 50301, 503)
        headers = {
            "X-Service-Token": self.service_token,
            "X-Actor-Type": runtime.principal.actor_type,
            "X-Customer-Id": runtime.principal.customer_id,
            "X-Client-Type": runtime.principal.client_type,
            "X-Trace-Id": runtime.trace_id,
            "X-Deadline-At": runtime.deadline_at.isoformat().replace("+00:00", "Z"),
        }
        try:
            async with httpx.AsyncClient(base_url=self.base_url, timeout=remaining,
                                         transport=self.transport, follow_redirects=False) as client:
                response = await client.post(f"/internal/ai/assistant/tools/{name}",
                                             headers=headers, json=arguments)
                response.raise_for_status()
                envelope = JavaToolResponse.model_validate(response.json())
        except (httpx.HTTPError, ValidationError, ValueError) as exc:
            raise AppException("助手暂时无法回复，请稍后再试", 50301, 503) from exc
        if envelope.code != 0 or not envelope.success or envelope.data is None:
            raise AppException("助手暂时无法回复，请稍后再试", 50301, 503)
        return envelope.data
