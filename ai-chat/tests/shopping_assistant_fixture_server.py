"""Only for AppShoppingAssistantFlowIT: real Agent/HTTP, scripted model and memory storage."""

import os
import sys

port, java_url, service_token = sys.argv[1:]
os.environ["RAG_SERVICE_TOKEN"] = service_token
os.environ["ASSISTANT_BUSINESS_BASE_URL"] = java_url

import uvicorn
from fastapi import FastAPI

from app.api.v1.shopping_assistant import get_shopping_assistant_service, router
from app.core.exception_handlers import register_exception_handlers
from app.core.middleware import register_middleware
from app.llm.schemas import LLMRole
from app.repositories.shopping_assistant_repository import ShoppingAssistantRepository
from app.services.shopping_assistant_service import ShoppingAssistantService
from app.shopping_assistant.agent import ShoppingAssistantAgent
from app.shopping_assistant.client import AssistantToolClient
from test_shopping_assistant import MemoryHistory, MemoryRedis, response, tool


class ToolCallingModel:
    async def generate(self, messages, **kwargs):
        if messages[-1].role == LLMRole.TOOL:
            return response("", tool("build_recommendation", {
                "preferredVariants": [{"variantId": "101", "reason": "符合海盐口味偏好"}],
            }))
        return response("", tool("search_variants", {"keyword": "海盐"},
                                 changes={"budgetCents": 500, "budgetBasis": "items"}))


service = ShoppingAssistantService(
    ShoppingAssistantRepository(MemoryRedis(), ttl_seconds=1800),
    ShoppingAssistantAgent(AssistantToolClient(java_url, service_token), generator=ToolCallingModel()),
    MemoryHistory(),
)
app = FastAPI()
register_middleware(app)
register_exception_handlers(app)
app.dependency_overrides[get_shopping_assistant_service] = lambda: service
app.include_router(router, prefix="/api/v1")


@app.get("/ready")
async def ready():
    return {"ready": True}


uvicorn.run(app, host="127.0.0.1", port=int(port), log_level="warning")
