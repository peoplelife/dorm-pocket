# Docker 与 GitHub Actions 部署

本目录配置用于一台 Linux 服务器：后台管理前端 `admin`、用户端 H5 `app`、Java API `api`、MySQL 8.4 `mysql`、Redis `redis`、Python AI `ai` 和 PostgreSQL `postgres`，共七个服务，由同一份 `compose.yaml` 统一部署。默认发布后台的 8081 和 App H5 的 8082 端口，其他服务通过 Compose 内部网络连接。本配置不构建 iOS 或 Android 安装包。

AI 的首次配置、密钥生成和数据库迁移，直接看 [AI 配置和部署步骤](commands/2026-12-30-01-enable-ai.md)。配置已准备，尚未在实际服务器迁移或部署。

镜像由 GitHub Actions 构建并上传到 GHCR，服务器只下载和运行镜像。因此服务器只需上传本 `deploy/` 目录的运行文件，不需要 `admin/`、`app/`、`admin-backend/` 源码或构建用 Dockerfile；首次初始化 MySQL 使用的 `schema.sql`、`seed.sql` 已包含在本目录。

## 文件职责

| 文件                            | 作用                                                  |
| ------------------------------- | ----------------------------------------------------- |
| 各模块的 Dockerfile             | 编译并制作对应模块镜像                                |
| 各模块的 .dockerignore          | 排除本机依赖、产物和本地文件                          |
| compose.yaml                    | 配置全部七个服务、镜像、网络、端口和持久卷            |
| nginx.conf                      | 两个前端共用的静态页面、API 代理、公开文件和 SSE 配置 |
| .env                            | 镜像版本、数据库密码和模型配置，手工填写              |
| application-prod.yml            | Java 生产配置，手工填写                               |
| schema.sql                      | 首次建库和完整表结构的上传副本                        |
| seed.sql                        | 基础数据和示例数据的上传副本                          |
| updates/                        | 已有数据库需要执行的增量更新脚本                      |
| commands/                       | 每次变更对应的执行命令、执行位置和发布顺序              |
| ../.github/workflows/deploy.yml | 自动检查、构建镜像、发布到服务器                      |

App H5 镜像使用 `./app` 作为构建上下文、`./app/Dockerfile` 作为构建文件，执行 `npm run build:h5:prod`，将 `dist/build/h5` 放入 Nginx 静态目录。各模块的 Dockerfile 和 .dockerignore 均放在对应模块根目录，仅用于构建，服务器运行时不需要它们。

构建文件跟随各自模块维护，`deploy/` 集中维护 Compose、Nginx 和服务器运行参数，并包含完整初始化 SQL 的上传副本与增量更新脚本。完整初始化 SQL 的维护源为 `admin-backend/sql/`，修改后同步本目录对应副本；增量脚本只维护在 `deploy/updates/`。本地从仓库根目录构建 App H5 时执行 `docker build -f app/Dockerfile -t dorm-pocket/app ./app`，构建上下文仍为 `app/`，与后管、Java 后端和 AI 模块的目录组织方式一致。

需要 Docker Engine 和 Docker Compose v2.20+。以下运行命令均在服务器上传后的 `deploy/` 目录、Linux 终端执行。所有命令统一读取原 `.env` 和 `compose.yaml`，首次部署先完成 MySQL 初始化和 AI 数据库迁移，再启动全部服务，顺序见下文和上述 AI 指南。当前生产数据如已存在，应先核对原服务器部署，不能直接用本配置替换原数据库。

## 首次配置

```text
deploy/
├── compose.yaml
├── nginx.conf
├── .env
├── application-prod.yml
├── schema.sql
├── seed.sql
├── updates/
│   └── 2026-12-23-01-add-cart.sql
├── commands/
│   └── 2026-12-23-01-add-cart.md
└── README.md
```

实际配置继续使用原 `.env` 和 `application-prod.yml`；上传前核对镜像版本、数据库密码和下表必填项。两份实际配置被 Git 忽略；上传目录时需要包含它们，不能只依赖 Git 拉取，密码和密钥不提交。

编辑 `.env`：`IMAGE_PREFIX` 使用 `ghcr.io/peoplelife/dorm-pocket`，`IMAGE_TAG` 填写已经成功发布镜像对应的完整 Git 提交 SHA。`admin`、`app`、`api`、`ai` 四个镜像必须都存在该标签；不能填写未发布的提交或沿用本机构建标签。`HTTP_PORT` 默认 8081，`APP_HTTP_PORT` 默认 8082，分别对应后台和 App H5。再分别填写 `MYSQL_ROOT_PASSWORD`、`MYSQL_PASSWORD`。密码可分别用 `openssl rand -hex 24` 生成。

编辑 `application-prod.yml`，填写或核对以下值：

| 字段                       | 本 Compose 对应值                                                                                                                       |
| -------------------------- | --------------------------------------------------------------------------------------------------------------------------------------- |
| spring.datasource.url      | jdbc:mysql://mysql:3306/dorm_pocket?useUnicode=true&characterEncoding=utf8&connectionTimeZone=UTC&forceConnectionTimeZoneToSession=true |
| spring.datasource.username | dorm_pocket                                                                                                                             |
| spring.datasource.password | 与 .env 的 MYSQL_PASSWORD 一致                                                                                                          |
| spring.data.redis.host     | redis                                                                                                                                   |
| spring.data.redis.port     | 6379                                                                                                                                    |
| app.jwt.secret             | 核对已生成的独立随机签名密钥，至少 32 个 UTF-8 字节，不提交密钥                                                                         |
| dorm.app.public-url        | 实际 App H5 对外根地址，包含 HTTP/HTTPS 协议，不带 API 前缀、页面路径或 # 片段                                                          |

数据库名和 MySQL 用户名均为 `dorm_pocket`。当前 `dorm.app.public-url` 已填写为 `http://189.24.64.102:8082`。App H5 直接通过 IP 访问时，分享地址填写实际服务器 IP 和 App 端口对应的完整根地址；使用域名时填写实际 H5 域名的完整根地址，修改后重启后端。若留空仍可使用口令邀请，公开分享链接不可用。

按 [AI 指南](commands/2026-12-30-01-enable-ai.md) 把 PostgreSQL 密码、模型配置和内部令牌填写在原 `.env`，原 Java YAML 的 `app.ai-rag.base-url` 填 `http://ai:8000`，`app.ai-rag.service-token` 与 `.env` 的 `RAG_SERVICE_TOKEN` 一致。首次启动全部服务前先手工执行 AI 数据库迁移。

容器里的 `127.0.0.1` 指容器自身，所以数据库和 Redis 地址要改成上表的服务名。Redis 在 Compose 内部网络使用无密码连接，不发布宿主机端口。Java 运行时明确选择 `prod`，读取挂载的 YAML；不需要把数据库配置改为环境变量。生产 YAML 和 `.env` 保存在服务器，不写入发布镜像或 Git。

## 首次拉取镜像和初始化

先让 GitHub Actions 构建并发布镜像；流水线构建并部署 `admin`、`app`、`api`、`ai` 四个应用镜像。推送 `master` 会自动检查和构建镜像，但不会部署；也可在 Actions 的 Run workflow 中手动运行，保持“申请生产部署”未勾选。首次手动运行前，工作流文件需要已进入仓库默认分支。取得这四个镜像对应的提交 SHA 后，再执行本节初始化步骤。

服务器预先登录 GitHub Container Registry，以便拉取仓库的私有镜像：

```bash
docker login ghcr.io -u 你的GitHub用户名
```

交互输入具有 `read:packages` 权限的 GitHub Personal Access Token。不要把令牌写到命令参数或提交进仓库。

在服务器进入上传的 `deploy/` 目录，拉取镜像并启动两个基础服务，不执行源码构建：

```bash
docker compose --env-file .env -f compose.yaml pull
docker compose --env-file .env -f compose.yaml up -d --wait mysql redis
```

首次初始化使用本目录的 `schema.sql`、`seed.sql`。两份文件的维护源仍为 `admin-backend/sql/`，本目录只保存随运行文件上传的副本，不独立修改；源文件更新后，重新复制到本目录再上传。仅对准备好的新业务库，手工先导入结构，再导入种子：

```bash
docker compose --env-file .env -f compose.yaml exec -T mysql \
  sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4' \
  < ./schema.sql

docker compose --env-file .env -f compose.yaml exec -T mysql \
  sh -c 'MYSQL_PWD="$MYSQL_ROOT_PASSWORD" mysql -uroot --default-character-set=utf8mb4' \
  < ./seed.sql
```

已有库按 [SQL 说明](../admin-backend/sql/README.md) 执行尚未应用的 `updates/` 增量脚本，`schema.sql` 不承担升级现有表的功能。新库通过最新完整结构初始化后，不再执行其中已包含的历史增量。Compose、应用启动和流水线都不自动导入 SQL。

MySQL 初始化完成后，先按 [AI 指南第 6～7 步](commands/2026-12-30-01-enable-ai.md) 启动 PostgreSQL 并执行 Alembic 迁移，确认 `0006_assistant_history (head)` 后，再启动全部七个服务：

```bash
docker compose --env-file .env -f compose.yaml up -d --no-build --wait --wait-timeout 180
docker compose --env-file .env -f compose.yaml ps
curl --fail http://127.0.0.1:8081/healthz
curl --fail http://127.0.0.1:8082/healthz
```

当前直连地址分别为 `http://189.24.64.102:8081`（后台）和 `http://189.24.64.102:8082`（App H5），以 `.env` 中 `HTTP_PORT`、`APP_HTTP_PORT` 的实际配置为准。两个前端各自部署在站点根路径。不带端口的 `http://189.24.64.102/` 需要服务器另设 80 端口转发。对外的 HTTPS 域名使用服务器现有网关或 Nginx 终止 TLS，并转发到对应前端端口；本配置不附带域名或证书。

两个前端共用 `nginx.conf`，通过各自站点的 `/api/v1/...` 同源请求 Java 的 `/v1/...`，保留 Host 和 Authorization，无需额外配置 CORS；`/public/...` 转发公开上传文件。根健康检查只表示进程可访问，不证明真实支付或短信供应商已接通。

MySQL、Redis 和上传文件使用独立命名卷。更新容器保留数据；不要通过 `docker compose down -v` 更新服务。数据库及上传文件备份需要另外安排。

## 更新已有数据库

新增表、修改字段或索引时，同时维护完整 `schema.sql`，并在 `deploy/updates/` 新增本次增量脚本。增量脚本只放这一个目录，按 `YYYY-MM-DD-序号-说明.sql` 命名；已执行的脚本保留不改，后续变更新增脚本。

每次需要人工执行命令的变更，在 `deploy/commands/` 放对应说明文档，使用相同日期、序号和用途命名，扩展名为 `.md`。文档写明上传哪些文件、命令在哪台电脑或服务器执行、执行顺序及成功结果。

发布时手动把本次需要的脚本上传到服务器 `deploy/updates/`，按顺序执行本环境尚未应用的脚本，每份仅执行一次并记入发布记录，再批准程序部署。当前流水线不会上传或执行 SQL。

本次 [2026-12-23-01-add-cart.sql](updates/2026-12-23-01-add-cart.sql) 用于已有旧版库，创建 `customer_carts`、`cart_items`；不需重新导入 `schema.sql` 或 `seed.sql`。具体命令见 [购物袋上线执行命令](commands/2026-12-23-01-add-cart.md)，通用规则见 [部署步骤第14步](部署步骤.md#14-更新已有数据库)。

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
| DEPLOY_PATH     | 服务器现有部署目录的绝对路径，当前为 /www/wwwroot/dorm-pocket/deploy             |

`DEPLOY_PATH` 对应本地 `deploy/` 的内容：其中必须已存在 `.env`、`application-prod.yml`，并已完成数据库初始化。流水线只传输 `compose.yaml`、`nginx.conf`，保留服务器实际配置。首次上线前还须在原 `.env` 和 `application-prod.yml` 填好 AI 配置，并完成 PostgreSQL 迁移。

流水线的触发方式如下：

| 操作                         | 检查和构建 | 上传 GHCR | 部署服务器                         |
| ---------------------------- | ---------- | --------- | ---------------------------------- |
| 向 `master` 提 PR            | 执行       | 不上传    | 不部署                             |
| 推送 `master`                | 执行       | 上传      | 不部署                             |
| 手动运行，不勾选申请生产部署 | 执行       | 上传      | 不部署                             |
| 手动运行，勾选申请生产部署   | 执行       | 上传      | 按 `production` 审批规则放行后部署 |

发布时，在 Actions → Build and deploy → Run workflow 选择要发布的分支，勾选申请生产部署。构建成功后，已配置的审批人在该次运行的 Review deployments 中批准，部署任务才会取得环境凭证并连接服务器。审批未通过前，镜像可以已经构建完成，服务器继续运行原版本。

当前开发分支的普通推送不会触发工作流。流水线先检查 Compose 配置和后台前端类型，再构建四个 Linux amd64 镜像；ARM 服务器需先调整构建平台。

流水线用 `GITHUB_TOKEN` 向 GHCR 发布镜像，不需要另设写入令牌。本仓库的四个镜像分别为 `ghcr.io/peoplelife/dorm-pocket/admin`、`ghcr.io/peoplelife/dorm-pocket/app`、`ghcr.io/peoplelife/dorm-pocket/api`、`ghcr.io/peoplelife/dorm-pocket/ai`，标签是本次完整 Git 提交 SHA，名称统一小写。全部七个服务由同一份 `compose.yaml` 启动。

服务器固定拉取该 SHA 的 `admin`、`app`、`api`、`ai` 四个镜像，并执行 `up --wait` 更新全部七个服务。成功后仅把 `.env` 中 `IMAGE_PREFIX`、`IMAGE_TAG` 更新为已发布版本，后续手动 Compose 命令继续使用同一版本。数据库镜像与持久卷沿用现有服务。

流水线不自动修改业务库结构。更新部署配置不表示实际服务器已经上线。
