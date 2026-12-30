import re
import time
from datetime import UTC, datetime, timedelta
from typing import Annotated

from fastapi import Depends, Header, HTTPException

from app.core.config import Settings, get_settings
from app.core.exceptions import AppException
from app.dependencies.service_auth import verify_service_credentials
from app.shopping_assistant.schemas import AssistantPrincipal, AssistantRuntime


async def get_assistant_runtime(
    x_service_token: Annotated[str | None, Header(alias="X-Service-Token")] = None,
    x_actor_type: Annotated[str | None, Header(alias="X-Actor-Type")] = None,
    x_customer_id: Annotated[str | None, Header(alias="X-Customer-Id")] = None,
    x_client_type: Annotated[str | None, Header(alias="X-Client-Type")] = None,
    x_trace_id: Annotated[str | None, Header(alias="X-Trace-Id")] = None,
    x_deadline_at: Annotated[str | None, Header(alias="X-Deadline-At")] = None,
    settings: Settings = Depends(get_settings),
) -> AssistantRuntime:
    try:
        verify_service_credentials(x_service_token, settings.rag_service_token,
                                   unavailable_message="AI 助手暂未开放")
    except HTTPException as exc:
        if exc.status_code == 503:
            raise AppException("AI 助手暂未开放", 50302, 503) from exc
        raise
    if x_actor_type != "app_customer":
        raise HTTPException(status_code=403, detail="无效的内部客户身份")
    if not x_customer_id or not re.fullmatch(r"[1-9][0-9]{0,18}", x_customer_id):
        raise HTTPException(status_code=401, detail="缺少有效的内部客户身份")
    if x_client_type not in ("h5", "ios", "android"):
        raise AppException("请求终端参数无效", 40001, 400)
    if not x_trace_id or not re.fullmatch(r"[A-Za-z0-9._:-]{1,128}", x_trace_id):
        raise AppException("请求追踪参数无效", 40001, 400)
    try:
        upstream = datetime.fromisoformat(x_deadline_at or "")
        if upstream.tzinfo is None or upstream.utcoffset() != timedelta(0):
            raise ValueError("截止时间须为UTC")
    except ValueError as exc:
        raise AppException("请求截止时间无效", 40001, 400) from exc
    now = datetime.now(UTC)
    seconds = min(settings.assistant_timeout_seconds, (upstream - now).total_seconds())
    if seconds <= 0:
        raise AppException("助手暂时无法回复，请稍后再试", 50301, 503)
    return AssistantRuntime(principal=AssistantPrincipal(customer_id=x_customer_id,
        client_type=x_client_type), trace_id=x_trace_id,
        deadline_at=now+timedelta(seconds=seconds), deadline=time.monotonic()+seconds)
