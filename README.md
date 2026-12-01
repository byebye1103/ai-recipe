<div align="center">

**AI SaaS Starter** - 基于大语言模型的通用多租户 SaaS 基础脚手架

[![Java](https://img.shields.io/badge/Java-21-orange?logo=openjdk)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.2-green?logo=springboot)](https://spring.io/projects/spring-boot)
[![Spring AI](https://img.shields.io/badge/Spring%20AI-2.0-brightgreen?logo=spring)](https://spring.io/projects/spring-ai)
[![Spring AI Alibaba](https://img.shields.io/badge/Spring%20AI%20Alibaba-2.0--M1.1-FF6A00)](https://java-ai.cn/)
[![Vue](https://img.shields.io/badge/Vue-3.5-41B883?logo=vue.js)](https://vuejs.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.0-4479A1?logo=mysql)](https://www.mysql.com/)

</div>

---

一句话：**把 AI 应用落地要踩的坑提前踩完的多租户 SaaS 底座**——租户隔离、RBAC、AG-UI 流式对话、工具 HITL 确认、Token 额度全部开箱即用，你只写业务。

## 架构总览

```mermaid
graph TB
    subgraph frontend["frontend · Vue 3 + TS"]
        UI["动态路由页面<br/>CopilotKit 对话界面"]
    end

    subgraph business["business · 二开业务层"]
        AGUI["AG-UI 对话<br/>ChatHistory"]
        HITL["HITL 二次确认<br/>检查点持久化"]
        QUOTA["额度拦截"]
    end

    subgraph core["core · 平台架子层"]
        RBAC["user / role / menu<br/>tenant"]
        TOOL["tool 域<br/>sys_tool 管理 + runtime<br/>自动入库·装配·执行"]
        BIZ["dict · notification<br/>quota · upload · auth"]
    end

    subgraph common["common · 通用层"]
        JWT["JWT 认证<br/>租户上下文"]
        AICFG["AI 模型装配<br/>内置工具注册表"]
        BASE["统一返回体<br/>全局异常"]
    end

    subgraph infra["依赖服务 · docker compose 自动托管"]
        MySQL[("MySQL<br/>Flyway")]
        Redis[("Redis")]
        RustFS[("RustFS")]
    end

    LLM["大模型<br/>OpenAI 兼容 / Anthropic / DashScope"]

    UI -->|"/api · AG-UI SSE"| AGUI
    UI --> RBAC
    AGUI --> HITL --> TOOL
    AGUI --> QUOTA --> BIZ
    AGUI -->|ReactAgent| LLM
    TOOL --> AICFG
    RBAC --> JWT
    BIZ --> BASE
    core & business & common --> MySQL
    BIZ --> Redis
    BIZ --> RustFS
```

依赖方向严格单向：`business → core → common`。新业务永远只加在 `business`，升级底座不碰业务代码。

## 核心特点

### 1. AI 工具系统：管理、装配、确认、执行全链路

这是本项目和普通"接个大模型"项目最大的差别——工具不是写死在代码里的，而是一套可管理的数据：

```mermaid
graph LR
    subgraph 入库
        A["@Tool 注解方法"] -->|启动时自动同步| B["sys_tool<br/>新增入库·描述同步<br/>孤儿自动停用"]
        C["HTTP 端点"] -->|管理页录入| B
        D["MCP 服务"] -->|管理页录入·执行器预留| B
    end
    subgraph 装配
        B --> E["角色授权 ∩ 租户分配"]
        E --> F["仅启用状态的工具<br/>包装为 ToolCallback"]
    end
    subgraph 执行
        F --> G{"require_confirm?"}
        G -->|是| H["中断等待人工确认<br/>HITL"]
        G -->|否| I["builtin 进程内 / http 直连"]
        H -->|同意| I
    end
```

- **零 SQL 接入内置工具**：写一个 `@Tool` 注解方法，启动时自动进 `sys_tool`，管理配置（名称/状态/排序）不被覆盖；
- **按权限装配**：不同用户看到不同的工具集，未授权工具模型侧根本不可见；
- **HITL 精确拦截**：确认名单按**实际注册名**匹配（builtin 用 `@Tool` 名、http/mcp 用 code 清洗后的名字），不会出现"配了确认却拦不住"的静默失效；`ai.confirm.tools` 全局名单可作运维兜底。

### 2. AG-UI 流式对话 + 可恢复的多轮上下文

```mermaid
sequenceDiagram
    participant FE as 前端 CopilotKit
    participant C as ChatController
    participant Q as 额度拦截器
    participant A as ReactAgent
    participant DB as MySQL
    FE->>C: 用户消息（AG-UI SSE）
    C->>Q: 校验剩余额度
    Q-->>C: 不足则返回友好提示（不落库）
    C->>DB: 加载会话检查点
    C->>A: 携带历史上下文调用
    A->>A: 模型推理 / 工具调用循环
    A-->>FE: AG-UI 事件流（打字机式）
    C->>DB: 保存检查点 + 真实 usage 扣减额度
```

- 对话检查点持久化到数据库：**应用重启、多实例部署，会话上下文不丢**；
- 多模型可视化配置：OpenAI 兼容（百炼 / Ollama）、Anthropic、DashScope，按租户启用；
- Token 计量用模型返回的**真实 usage**，不用估算；调整流水完整可审计（谁改的、改了多少、为什么）。

### 3. 行级多租户隔离，业务代码零感知

```mermaid
flowchart LR
    REQ["HTTP 请求"] --> F["JwtAuthenticationFilter<br/>解析用户身份"]
    F --> TC["租户上下文<br/>ThreadLocal"]
    TC --> TI["TenantLineInnerInterceptor<br/>自动改写 SQL 追加 tenant_id"]
    TI --> S["业务 Service<br/>无需任何租户代码"]
```

- 业务表不用写一行租户条件，隔离在 SQL 层自动完成；
- RBAC 细到按钮级（目录/页面/按钮三类菜单 + `perms` 标识）；
- 菜单由后端动态下发，前端路由自动生成；租户管理员只能分配自己已授权的菜单，越权扩散被结构性堵死。

### 4. 前端架构：动态路由 + CRUD 组合式封装

```mermaid
graph TB
    subgraph 入口
        main["main.ts"] --> router["router/index.ts"]
    end
    subgraph 动态路由
        menu["后端下发菜单树<br/>/api/auth/menus"] --> router
        glob["import.meta.glob<br/>views/**/index.vue"] --> router
        router -->|"登录后按菜单生成<br/>RouteRecord"| page["页面组件<br/>views/xxx/index.vue"]
    end
    subgraph 页面层
        page --> shell["PageShell / FormPageShell<br/>页面骨架壳"]
        page --> comp["公共组件<br/>DataTable · SidebarNav · TenantPicker<br/>ImageUpload · ClickTransfer ..."]
    end
    subgraph 状态与请求
        page --> stores["Pinia stores<br/>auth · menu · notification(SSE)"]
        page --> hooks["composables<br/>useCrudPage · useCrudForm<br/>useDictOptions · useTheme"]
        hooks --> api["api/request.ts<br/>Axios 统一封装"]
    end
```

- **页面即文件**：新建 `views/xxx/index.vue` 就能被路由发现，配合 `app_menu` 插入菜单即上线，前端零路由代码；
- **CRUD 十分钟出页**：`useCrudPage` + `useCrudForm` + `PageShell`/`DataTable` 把列表查询、分页、弹窗表单、删除确认全部封装成组合式函数，常规管理页只写业务差异部分；
- **AI 对话独立集成**：Chat 页基于 `@ag-ui/client` 的 `HttpAgent` 扩展出 `BusinessHttpAgent`，直接消费后端 AG-UI SSE 事件流；
- **布局与体验**：单 Layout（`SidebarNav` + `RouterHost`）、多主题一键切换、SSE 通知未读徽标（notification store）。

### 5. 克隆即跑，依赖自动托管

dev 环境启动应用时，通过 Spring Boot Docker Compose 集成**自动拉起 MySQL / Redis / RustFS** 并等待健康检查通过——不用先起容器再起应用。Flyway 单脚本 `V1__init.sql` 一次性完成建表、基础数据与测试数据。接口文档（Knife4j）仅 dev 开放，prod 默认全关。

### 6. 三模块分层，业务扩展有明确的家

多数脚手架业务代码和框架代码混在一层越滚越乱，这里从第一天就分干净：`common` 是换项目还能带走的通用层，`core` 是 SaaS 都要的架子（纯 jar 库），`business` 是二开业务 + 启动类。

## 快速开始

```bash
git clone https://github.com/byebye1103/ai-saas-starter.git && cd ai-saas-starter
cp .env.example .env        # 填入 OPENAI_API_KEY
```

IDEA 运行 `business` 模块的 `BusinessApplication`（工作目录设为项目根），依赖容器自动拉起。前端：

```bash
cd frontend && npm install && npm run dev
```

| 地址 | 说明 |
| --- | --- |
| http://localhost:5173 | 前端应用 |
| http://localhost:8080/api/doc.html | 接口文档（仅 dev 开放） |

测试账号：`admin / 123456`（超管），`zhangsan / 123456`（普通用户）。

> admin 首次使用 AI 前需在「额度管理 → 人员额度管理」给自己分配额度。

命令行启动（工作目录在 `business/`，需覆盖 compose 路径）：

```bash
mvn spring-boot:run -pl business \
  -Dspring-boot.run.jvmArguments="-Dspring.docker.compose.file=../docker-compose-dev.yaml"
```

## 分支说明

仓库按「底座 + 业务分支」组织，**业务分支一律基于 `main` 的三模块结构开发，业务代码只写在自己的 `business` 模块里**（两个业务分支当前仍为旧结构，业务开发待完成）：

| 分支 | 定位 | 业务内容 |
| --- | --- | --- |
| `main` | 底座分支 | 三模块脚手架（common / core / business），AG-UI 对话作为 `business` 的参考实现 |
| `project/ai-recipe` | 菜谱 SaaS 分支 🚧 | 菜谱管理（receipt）、收藏（favorite）、菜谱步骤（setup），落位 `business/receipt`（**业务待完成**） |
| `project/education` | 教育业务分支 🚧 | 试卷上传 AI 解析、题目结构化入库（EduPaper / EduQuestion），落位 `business/edu`（**业务待完成**） |

在新分支上扩展业务的标准动作：`business` 下新增业务包（controller / service / mapper / entity），前端在 `views` 下新增页面目录，`db` 迁移脚本追加业务表，`app_menu` 插入菜单即可。

## 项目结构

```
├── common/          # 通用层：config / context / exception / JWT / ai(模型装配·内置工具注册表)
├── core/            # 架子层：auth · user · role · menu · tenant · dict · quota · notification
│   │                #          upload · tool(sys_tool 管理 + runtime 自动入库·装配·执行)
├── business/        # 业务层：ai(controller · service · checkpoint · persist · HITL) + 启动类 + 配置
├── frontend/        # Vue 3 + TS + Element Plus：api/request 统一封装 · stores(auth/menu/notification)
│                  #          composables(useCrudPage/useCrudForm 等六件套) · 公共组件 14 个 · 动态路由
│                  #          Element Plus 按需导入(unplugin) · vendor 分包 · Dockerfile(nginx + /api 反代)
├── Dockerfile                        # 后端镜像（eclipse-temurin:21-jre，prod 默认）
└── docker-compose-dev.yaml   # MySQL + Redis + RustFS（含健康检查）
```

## 技术栈

Spring Boot 4.2 · Java 21 · Spring AI 2.0 · Spring AI Alibaba（agent-framework / DashScope / ARMS）· MyBatis-Plus · Flyway · Redisson · JWT · Knife4j · MapStruct | Vue 3.5 · TypeScript · Vite · Element Plus · Pinia · AG-UI Client · CopilotKit Vue

## TODO

- [ ] **RAG 知识库**：文档上传与切片向量化、向量库接入、知识库挂载到对话（检索增强生成）
- [ ] **MCP 工具接入**：运行时执行器落地（当前管理侧已就绪），支持 MCP 服务器动态挂载与 HITL 确认打通
- [ ] **AG-UI 协议通用解析工具类**：抽取 `Flux<NodeOutput>` 响应式数据流的通用解析器（事件类型分发、文本/usage/工具调用提取），沉淀到 common 供业务直接复用
- [ ] **消息裁剪联动用户画像更新**：上下文压缩触发摘要时，从被裁剪的历史中提取用户偏好与关键事实，增量更新长期用户画像供后续会话注入
- [ ] **个人模型配置应用**：`ai_config` 已按 `user_id` 归属并支持密钥密文与末四位脱敏，但对话仍只消费 `ai.api-key` 装配的全局单例 `ChatModel`。待打通三处：按「用户默认配置（`is_default`）→ 平台配置」优先级在请求侧动态装配 `ChatModel`（含 OpenAI 兼容 / Anthropic / DashScope 三协议与 `ChatOptions` 工厂复用）、面向终端用户的自助配置页（当前仅系统管理菜单可见）、token 用量按实际使用的模型归属计量
- [ ] **评估迁移 AgentScope Java**：官方规划 Spring AI Alibaba 2.0 底层集成 AgentScope 编排能力（ReactAgent 范式官方建议迁往 AgentScope）。影响面集中在 Agent 构建与 hooks 装配（ModelController / AgentGuardConfig），checkpoint、AG-UI、工具管理均为自研代码不受影响

## 贡献与许可

欢迎 Issue / PR · MIT License
