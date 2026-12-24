import os
import unittest
from unittest.mock import patch

from app.core.config import Settings
from app.llm.factory import LLMProviderFactory, infer_provider_from_model
from app.llm.providers import DeepSeekProvider
from app.llm.schemas import LLMProviderName


@patch.dict(os.environ, {}, clear=True)
class ModelConfigTests(unittest.TestCase):
    def test_every_advertised_model_can_create_an_implemented_provider(self):
        config = Settings(_env_file=None, deepseek_api_key="test")

        with patch("app.llm.factory.settings", config), patch("app.llm.providers.deepseek.settings", config):
            for model in config.supported_model_list:
                with self.subTest(model=model):
                    provider = LLMProviderFactory.create(infer_provider_from_model(model))
                    self.assertIsInstance(provider, DeepSeekProvider)

    def test_multi_provider_models_and_defaults_remain_configurable(self):
        models = "deepseek-chat,qwen-plus,gpt-4o-mini"
        for provider, model in (("deepseek", "deepseek-chat"), ("qwen", "qwen-plus"), ("openai", "gpt-4o-mini")):
            with self.subTest(provider=provider):
                config = Settings(
                    _env_file=None, supported_models=models,
                    default_model=model, default_llm_provider=provider,
                )
                self.assertEqual(config.supported_model_list, models.split(","))
                self.assertEqual(config.default_model, model)
                self.assertEqual(config.default_llm_provider, provider)

    def test_settings_rejects_a_default_model_that_clients_cannot_select(self):
        with self.assertRaisesRegex(ValueError, "默认模型.*必须包含在.*启用模型列表"):
            Settings(_env_file=None, default_model="deepseek-reasoner", supported_models="deepseek-chat")

    def test_settings_rejects_an_empty_supported_model_list(self):
        with self.assertRaises(ValueError):
            Settings(_env_file=None, supported_models=" , ")

    def test_model_prefixes_route_to_their_providers(self):
        for model, provider in (
            ("deepseek-chat", LLMProviderName.DEEPSEEK),
            ("qwen-plus", LLMProviderName.QWEN),
            ("gpt-4o-mini", LLMProviderName.OPENAI),
        ):
            with self.subTest(model=model):
                self.assertEqual(infer_provider_from_model(model), provider)

    def test_unknown_model_never_falls_back_to_deepseek(self):
        with self.assertRaisesRegex(ValueError, "无法识别模型所属厂商"):
            infer_provider_from_model("unknown-model")

    def test_configured_deepseek_models_keep_the_existing_configuration_contract(self):
        config = Settings(
            _env_file=None,
            default_model="deepseek-reasoner",
            supported_models=" deepseek-chat, deepseek-reasoner ",
            deepseek_api_key="test",
        )

        with patch("app.llm.factory.settings", config), patch("app.llm.providers.deepseek.settings", config):
            self.assertEqual(infer_provider_from_model("deepseek-reasoner"), LLMProviderName.DEEPSEEK)
            self.assertIsInstance(LLMProviderFactory.create(), DeepSeekProvider)

    def test_factory_rejects_unimplemented_providers(self):
        for provider in ("qwen", "openai", "unknown"):
            with self.subTest(provider=provider), self.assertRaisesRegex(ValueError, "暂未接入模型厂商"):
                LLMProviderFactory.create(provider)

    def test_reserved_provider_credentials_remain_configurable(self):
        with patch.dict(os.environ, {
            "OPENAI_API_KEY": "test-openai",
            "OPENAI_BASE_URL": "https://openai.example/v1",
            "DASHSCOPE_API_KEY": "test-qwen",
            "QWEN_BASE_URL": "https://qwen.example/v1",
        }):
            config = Settings(_env_file=None)

        self.assertEqual(config.openai_api_key, "test-openai")
        self.assertEqual(config.openai_base_url, "https://openai.example/v1")
        self.assertEqual(config.dashscope_api_key, "test-qwen")
        self.assertEqual(config.qwen_base_url, "https://qwen.example/v1")

    def test_factory_uses_configured_default_provider_unless_explicitly_overridden(self):
        config = Settings(_env_file=None, deepseek_api_key="test")

        with patch("app.llm.factory.settings", default_llm_provider="openai", default_model="deepseek-chat",
                   supported_model_list=["deepseek-chat"]), patch("app.llm.providers.deepseek.settings", config):
            with self.assertRaises(ValueError):
                LLMProviderFactory.create()
            self.assertIsInstance(LLMProviderFactory.create(LLMProviderName.DEEPSEEK), DeepSeekProvider)
