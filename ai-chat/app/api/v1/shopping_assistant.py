from uuid import UUID

from fastapi import APIRouter, Depends, Query
from fastapi.exceptions import RequestValidationError
from fastapi.responses import StreamingResponse
from fastapi.routing import APIRoute
from redis.asyncio import Redis

from app.core.config import Settings, get_settings
from app.core.exceptions import AppException
from app.dependencies.redis import get_redis_client
from app.dependencies.shopping_assistant import get_assistant_runtime
from app.repositories.shopping_assistant_repository import ShoppingAssistantRepository
from app.schemas.response import ApiResponse
from app.schemas.shopping_assistant import (
    AssistantConversationPage, AssistantHistoryPage, AssistantMessageData, AssistantMessageInput,
)
from app.services.shopping_assistant_service import ShoppingAssistantService
from app.shopping_assistant.agent import ShoppingAssistantAgent
from app.shopping_assistant.client import AssistantToolClient
from app.shopping_assistant.schemas import AssistantRuntime


class AssistantRoute(APIRoute):
    def get_route_handler(self):
        handler = super().get_route_handler()

        async def validate(request):
            try:
                return await handler(request)
            except RequestValidationError as exc:
                raise AppException("请检查会话标识、分页参数及 1～500 字的问题", 40001, 400) from exc

        return validate


router = APIRouter(prefix="/shopping-assistant", route_class=AssistantRoute)


def get_shopping_assistant_service(
    redis: Redis = Depends(get_redis_client), settings: Settings = Depends(get_settings),
) -> ShoppingAssistantService:
    return ShoppingAssistantService(
        ShoppingAssistantRepository(redis, ttl_seconds=settings.assistant_session_ttl_seconds),
        ShoppingAssistantAgent(
            tool_client=AssistantToolClient(settings.assistant_business_base_url, settings.rag_service_token),
            max_model_rounds=settings.assistant_max_model_rounds,
            max_tool_calls=settings.assistant_max_tool_calls,
        ),
    )


@router.post("/messages", response_model=ApiResponse[AssistantMessageData])
async def send_message(body: AssistantMessageInput,
    runtime: AssistantRuntime = Depends(get_assistant_runtime),
    service: ShoppingAssistantService = Depends(get_shopping_assistant_service)):
    result = await service.send(runtime, body.conversation_id, body.text)
    return ApiResponse(message="回复成功", data=result, trace_id=runtime.trace_id)


@router.post("/messages/stream")
async def stream_message(body: AssistantMessageInput,
    runtime: AssistantRuntime = Depends(get_assistant_runtime),
    service: ShoppingAssistantService = Depends(get_shopping_assistant_service)):
    events = await service.stream_send(runtime, body.conversation_id, body.text)
    return StreamingResponse(events, media_type="text/event-stream",
        headers={"Cache-Control": "no-cache", "X-Accel-Buffering": "no"})


@router.get("/conversations", response_model=ApiResponse[AssistantConversationPage])
async def list_conversations(page: int = Query(default=1, ge=1),
    page_size: int = Query(default=20, alias="pageSize", ge=1, le=50),
    runtime: AssistantRuntime = Depends(get_assistant_runtime),
    service: ShoppingAssistantService = Depends(get_shopping_assistant_service)):
    result = await service.list_conversations(runtime, page=page, page_size=page_size)
    return ApiResponse(data=result, trace_id=runtime.trace_id)


@router.get("/conversations/{conversation_id}/messages", response_model=ApiResponse[AssistantHistoryPage])
async def list_messages(conversation_id: UUID, page: int = Query(default=1, ge=1),
    page_size: int = Query(default=30, alias="pageSize", ge=1, le=50),
    runtime: AssistantRuntime = Depends(get_assistant_runtime),
    service: ShoppingAssistantService = Depends(get_shopping_assistant_service)):
    result = await service.list_messages(runtime, conversation_id, page=page, page_size=page_size)
    return ApiResponse(data=result, trace_id=runtime.trace_id)


@router.delete("/conversations/{conversation_id}", response_model=ApiResponse[None])
async def clear_conversation(conversation_id: UUID,
    runtime: AssistantRuntime = Depends(get_assistant_runtime),
    service: ShoppingAssistantService = Depends(get_shopping_assistant_service)):
    await service.clear(runtime, conversation_id)
    return ApiResponse(message="对话已清空", data=None, trace_id=runtime.trace_id)
