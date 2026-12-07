# 运营端模板复制记录

复制日期：2026-11-25。来源：`D:/myselfProject/adminTemplate` 当前工作区。

| 来源目录 | 当前项目目录 | 用途 |
|---|---|---|
| `frontend/` | `admin/` | Vue 3、Element Plus 运营端前端 |
| `java-backend/` | `admin-backend/` | 模板 Java 后端，包含认证、权限、文件及 AI 网关 |
| `ai-chat/` | `ai-chat/` | Python FastAPI AI 服务及 Alembic 迁移 |

本次只复制三个应用的源码、静态资源、依赖清单与锁文件、应用配置、测试和模块内部文档，未进行业务整合。现有 `frontend/`、`backend/`、工程规范及原模板保持不变。

## 复制范围

- 使用源项目当前文件内容，包括 Java 默认配置的未提交修改；保留原文件编码和换行。
- 不复制原项目根目录的 Git 历史、部署资源、共享文档、工作流等其他内容。
- 不复制 `node_modules`、`.venv`、`target`、`dist`、`dist.zip`、日志、缓存、IDE 配置、上传文件及私有数据。
- 不复制各应用本地 `.env` 配置；新副本的 Java 默认配置移除了数据库密码和 AI 服务令牌的本机默认值，改由 `SPRING_DATASOURCE_PASSWORD`、`AI_RAG_SERVICE_TOKEN` 提供。
- 三个副本补充各自的忽略规则，避免依赖原模板根目录的 `.gitignore`。其他复制文件保持源内容。

目录调整记录（2026-11-25）：寝口袋用户端 `frontend/` 已改名为 `app/`，上述来源表中的 frontend 仍指原模板的运营前端，不能改为 app。原模板与复制副本业务源码未因改名而修改。后续策略已改为在模板 dorm 域依据 app 页面重新实现，见 [业务重建设计](./docs/design/app-backend/README.md)；原复制迁移计划已归档。

## 当前边界

- `admin/` 仍是模板前端，尚未连接寝口袋业务接口。
- `admin-backend/` 仍是模板后端，与现有 `backend/` 分开；数据库和认证尚未合并。
- AI 服务依然需要 PostgreSQL、Redis、模型服务配置及 Java/Python 一致的内部服务凭证。
- 模块原有文档中指向原模板根目录 `deploy/`、共享 `docs/` 或原绝对路径的引用保留原样；这些配套文件不在本次复制范围，不能直接按原文部署。
- 未安装新副本依赖、执行数据库脚本、启动服务、构建或部署。文件复制完成不代表应用已经可运行。

后续修改 Java 先读 `admin-backend/AGENTS.md` 和 `admin-backend/docs/java-backend-spec.md`；修改 AI 服务先读 `ai-chat/AGENTS.md`。这些规则仅用于对应副本，寝口袋现有业务约定继续以根目录 `AGENTS.md` 和 `spec.md` 为准。
