from app.core.config import settings
from app.llm.base import BaseLLMProvider
from app.llm.providers import DeepSeekProvider
from app.llm.schemas import LLMProviderName


class LLMProviderFactory:
    @staticmethod
    def create(provider: LLMProviderName | str | None = None) -> BaseLLMProvider:
        provider_name = provider if provider is not None else settings.default_llm_provider

        if isinstance(provider_name, LLMProviderName):
            provider_name = provider_name.value

        if provider_name == LLMProviderName.DEEPSEEK:
            return DeepSeekProvider()

        

        raise ValueError(f"暂未接入模型厂商：{provider_name}")


def infer_provider_from_model(model: str) -> LLMProviderName:
    if model.startswith("deepseek"):
        return LLMProviderName.DEEPSEEK

    if model.startswith("qwen"):
        return LLMProviderName.QWEN

    if model.startswith("gpt"):
        return LLMProviderName.OPENAI

    raise ValueError(f"无法识别模型所属厂商：{model}")