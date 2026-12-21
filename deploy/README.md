# Docker 与 GitHub Actions 部署

本目录配置用于一台 Linux 服务器：后台管理前端、Java API、Python AI，以及 MySQL 8.4、PostgreSQL 17（pgvector）、Redis。默认只发布前端的 8080 端口，其他服务通过 Compose 内部网络连接。本配置不构建用户端 H5、iOS 或 Android 安装包。

镜像由 GitHub Actions 构建并上传到 GHCR，服务器只下载和运行镜像。因此服务器只需上传本 `deploy/` 目录，不需要 `admin/`、`admin-backend/`、`ai-chat/` 源码或各模块的 Dockerfile；首次初始化 MySQL 时另行临时上传原有两份 SQL。

## 文件职责

| 文件                            | 作用                                   |
| ------------------------------- | -------------------------------------- |
| 各模块的 Dockerfile             | 编译并制作该模块镜像                   |
| 各模块的 .dockerignore          | 排除本机依赖、产物和本地文件           |
| compose.yaml                    | 配置服务、镜像、网络、端口和持久卷     |
| nginx.conf                      | 后台静态页面、API 代理、公开文件和 SSE |
| .env.example                    | 部署参数示例                           |
| .env                            | 实际镜像版本、密码和 AI 参数，手工填写 |
| application-prod.yml            | Java 生产配置，手工填写                |
| ../.github/workflows/deploy.yml | 自动检查、构建镜像、发布到服务器       |

需要 Docker Engine 和 Docker Compose v2.20+。以下运行命令均在服务器上传后的 `deploy/` 目录、Linux 终端执行。当前生产数据如已存在，应先核对原服务器部署，不能直接用本配置替换原数据库。

## 首次配置

```text
deploy/
├── compose.yaml
├── nginx.conf
├── .env
├── .env.example
├── application-prod.yml
└── README.md
```

本地已准备 `.env` 和 `application-prod.yml`，密码等字段留空，尚不能直接启动。两份实际配置被 Git 忽略；上传目录时需要包含它们，不能只依赖 Git 拉取。

编辑 `.env`：`IMAGE_PREFIX` 使用 `ghcr.io/peoplelife/dorm-pocket`，`IMAGE_TAG` 填写已经成功发布镜像对应的完整 Git 提交 SHA。三个镜像必须都存在该标签；不能填写未发布的提交或沿用本机构建标签。再分别填写四个数据库/Redis 密码和 `RAG_SERVICE_TOKEN`，并填写需要使用的模型凭证。密码可分别用 `openssl rand -hex 24` 生成；PostgreSQL 和 Redis 密码会进入连接 URL，因此这里使用十六进制字符串。

编辑 `application-prod.yml`，填写或核对以下值：

| 字段                       | 本 Compose 对应值                                                                                                                       |
| -------------------------- | --------------------------------------------------------------------------------------------------------------------------------------- |
| spring.datasource.url      | jdbc:mysql://mysql:3306/dorm_pocket?useUnicode=true&characterEncoding=utf8&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true |
| spring.datasource.username | dorm                                                                                                                                    |
| spring.datasource.password | 与 .env 的 MYSQL_PASSWORD 一致                                                                                                          |
| spring.data.redis.host     | redis                                                                                                                                   |
| spring.data.redis.port     | 6379                                                                                                                                    |
| spring.data.redis.password | 与 .env 的 REDIS_PASSWORD 一致                                                                                                          |
| app.jwt.secret             | 独立生成至少 32 个 UTF-8 字节的签名密钥，例如 openssl rand -hex 32                                                                      |
| app.ai-rag.base-url        | http://ai:8000                                                                                                                          |
| app.ai-rag.service-token   | 与 .env 的 RAG_SERVICE_TOKEN 一致                                                                                                       |
| dorm.app.public-url        | 实际的用户端 H5 分享地址；未部署 H5 时留空                                                                                              |

容器里的 `127.0.0.1` 指容器自身，所以数据库和 AI 地址要改成上表的服务名。Java 运行时明确选择 `prod`，读取挂载的 YAML；不需要把数据库配置改为环境变量。生产 YAML 和 `.env` 保存在服务器，不写入发布镜像或 Git。

## 首次拉取镜像和初始化

先让 GitHub Actions 构建并发布三个镜像。推送 `master` 会自动检查和构建镜像，但不会部署；也可在 Actions 的 Run workflow 中手动运行，保持“申请生产部署”未勾选。首次手动运行前，工作流文件需要已进入仓库默认分支。取得三个镜像对应的提交 SHA 后，再执行本节初始化步骤。

服务器预先登录 GitHub Container Registry，以便拉取仓库的私有镜像：

```bash
docker login ghcr.io -u 你的GitHub用户名
```

交互输入具有 `read:packages` 权限的 GitHub Personal Access Token。不要把令牌写到命令参数或提交进仓库。

在服务器进入上传的 `deploy/` 目录，拉取镜像并启动三个基础服务，不执行源码构建：

```bash
docker compose --env-file .env -f compose.yaml pull
docker compose --env-file .env -f compose.yaml up -d --wait mysql postgres redis
```

首次初始化时，把本地现有的 `admin-backend/sql/schema.sql`、`admin-backend/sql/seed.sql` 分别临时上传到服务器的 `/tmp/schema.sql`、`/tmp/seed.sql`。不需要上传后端源码，也不在 `deploy/` 下新增或维护 SQL 副本。仅对准备好的新业务库，手工按顺序导入结构和种子：

```bash
docker compose --env-file .env -f compose.yaml exec -T mysql \
  sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4' \
  < /tmp/schema.sql

docker compose --env-file .env -f compose.yaml exec -T mysql \
  sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4' \
  < /tmp/seed.sql
```

已有库按 [SQL 说明](../admin-backend/sql/README.md) 单独核对，`schema.sql` 不承担升级现有表的功能。Compose、应用启动和流水线都不自动导入这两份 SQL。

AI 的迁移文件已经包含在镜像中，直接使用镜像初始化 AI 数据库，再启动全部服务：

```bash
docker compose --env-file .env -f compose.yaml run --rm --no-deps ai alembic upgrade head
docker compose --env-file .env -f compose.yaml up -d --no-build --wait --wait-timeout 180
docker compose --env-file .env -f compose.yaml ps
curl --fail http://127.0.0.1:8080/healthz
```

浏览器访问 `http://服务器地址:8080`。如修改了 `HTTP_PORT`，同步修改访问端口。对外的 HTTPS 域名使用服务器现有网关或 Nginx 终止 TLS，并转发到该端口；本配置不附带域名或证书。

`/api/v1/...` 转发为 Java 的 `/v1/...`；`/public/...` 转发公开上传文件；AI 经 Java 入口调用，不直接发布到公网。根健康检查只表示进程可访问，不证明真实支付、短信或 AI 供应商已接通。

MySQL、PostgreSQL、Redis、上传文件和知识库原文件使用独立命名卷。更新容器保留数据；不要通过 `docker compose down -v` 更新服务。数据库及私有文档备份需要另外安排。

## 接入 GitHub Actions

先完成上面的手动部署，确认使用部署用户登录 GHCR 后能够拉取镜像，再配置需要审批的发布。

在 GitHub 仓库 Settings → Environments 创建名为 `production` 的环境，在 Required reviewers 中添加审批人并保存。需要由另一人审核时，启用 Prevent self-review。仅在工作流中写 `environment: production` 不会自动启用审批；必须完成此处的仓库设置。

Required reviewers 的可用性取决于仓库可见性和 GitHub 套餐。若当前仓库没有此选项，手动运行仍能避免推送立即部署，但不能宣称已经实现独立审批。

在该 `production` 环境的 Environment secrets 中添加：

| Secret          | 内容                                                                   |
| --------------- | ---------------------------------------------------------------------- |
| SSH_HOST        | 服务器地址                                                             |
| SSH_USER        | 部署用户，需能访问部署目录并运行 Docker                                |
| SSH_PORT        | SSH 端口，未设置时使用 22                                              |
| SSH_PRIVATE_KEY | 对应服务器已授权公钥的私钥                                             |
| SSH_KNOWN_HOSTS | 已经核实指纹的服务器 known_hosts 条目，非 22 端口使用 [主机]:端口 形式 |
| DEPLOY_PATH     | 服务器现有部署目录的绝对路径，例如 /opt/dorm-pocket/deploy             |

`DEPLOY_PATH` 对应本地 `deploy/` 的内容：其中必须已存在 `.env`、`application-prod.yml`，并已完成数据库初始化。流水线只传输 `compose.yaml`、`nginx.conf`，保留这两份服务器实际配置。

流水线的触发方式如下：

| 操作                         | 检查和构建 | 上传 GHCR | 部署服务器                         |
| ---------------------------- | ---------- | --------- | ---------------------------------- |
| 向 `master` 提 PR            | 执行       | 不上传    | 不部署                             |
| 推送 `master`                | 执行       | 上传      | 不部署                             |
| 手动运行，不勾选申请生产部署 | 执行       | 上传      | 不部署                             |
| 手动运行，勾选申请生产部署   | 执行       | 上传      | 按 `production` 审批规则放行后部署 |

发布时，在 Actions → Build and deploy → Run workflow 选择要发布的分支，勾选申请生产部署。构建成功后，已配置的审批人在该次运行的 Review deployments 中批准，部署任务才会取得环境凭证并连接服务器。审批未通过前，镜像可以已经构建完成，服务器继续运行原版本。

当前开发分支的普通推送不会触发工作流。流水线先检查 Compose 配置和前端类型，再构建三个 Linux amd64 镜像；ARM 服务器需先调整构建平台。

流水线用 `GITHUB_TOKEN` 向 GHCR 发布镜像，不需要另设写入令牌。本仓库的三个镜像分别为 `ghcr.io/peoplelife/dorm-pocket/admin`、`ghcr.io/peoplelife/dorm-pocket/api`、`ghcr.io/peoplelife/dorm-pocket/ai`，标签是本次完整 Git 提交 SHA，名称统一小写。

服务器拉取该 SHA 的三个镜像并执行 `up --wait`。成功后仅把 `.env` 中 `IMAGE_PREFIX`、`IMAGE_TAG` 更新为已发布版本，后续手动 Compose 命令继续使用同一版本。数据库镜像与持久卷沿用现有服务。

有 AI 数据库变更时，应先按对应版本的迁移说明手工执行 Alembic；流水线不自动修改业务库或 AI 数据库结构。更新部署配置不表示实际服务器已经上线。
