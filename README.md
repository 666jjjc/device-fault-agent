# 设备故障排查 Agent

面向已有**设备管理系统**的后端 Agent。用户描述故障后，系统会查询真实台账与历史维修工单，检索对应型号的维修手册，返回带手册出处的排查步骤。报修属于写操作，助手只能生成待确认提案，人工确认后才会写入 `device_repair`。

本仓库是独立后端服务，通过同一套表结构对接设备管理系统，不改动对方业务代码。

## 它解决什么问题

设备管理系统里已经有台账、分类和维修工单，但现场排障仍要人工翻记录、对手册。本 Agent 把这条链路做成可追踪的工具调用：

1. 用户描述故障，可附带设备编号或设备名称。
2. `lookup_device` 读取 `device`，并用 `device_category` 补充分类名。
3. `list_repair_history` 读取该设备在 `device_repair` 中的历史工单。
4. `retrieve_manuals` 按品牌、型号和故障现象检索维修手册段落。
5. 回答给出排查步骤，并用 `[手册:手册编号#章节]` 标注出处。
6. 若用户要求报修，只调用 `propose_repair_order` 写入 `agent_repair_proposal`。
7. 管理员调用确认接口后，才向 `device_repair` 插入正式工单。

未确认的提案不会插入 `device_repair`。

## 与设备管理系统的表关系

表结构与设备管理系统保持一致：

| 表名 | 用途 |
| --- | --- |
| `device` | 设备台账，按 `device_code` / `device_name` / 品牌型号查询 |
| `device_category` | 设备分类，用于补全 `category_name` |
| `device_repair` | 历史维修工单；确认报修后写入新工单 |

字段定义与设备管理系统 `sql/init.sql` 保持一致，见 `sql/device-tables.sql`。Agent 自己的会话、摘要、工具轨迹和报修提案放在：

- `agent_session`：保存压缩后的早期对话摘要
- `agent_message`：保存完整多轮原文
- `agent_tool_trace`：工具名、参数、成功或失败、耗时、重试次数
- `agent_repair_proposal`：待确认 / 已确认 / 已拒绝的报修提案

如果目标库已经是设备管理系统的 `device_management`，只需追加执行 `sql/agent-tables.sql`。

## 关键行为

### 故障排查流程

`POST /api/agent/chat` 进入显式 Agent 循环：模型决定调用哪个工具，工具读写真实表或检索手册，结果再交回模型。演示模式下不访问外部大模型，但仍走同一套工具和落库逻辑。

### 报修确认

- 助手调用 `propose_repair_order` 后，接口返回 `pendingProposalId`。
- `GET /api/repairs/proposals` 查看待确认提案。
- `POST /api/repairs/proposals/{id}/confirm` 确认后写入 `device_repair`，状态为待处理。
- `POST /api/repairs/proposals/{id}/reject` 拒绝后不写工单。

### 失败、重试与步数上限

工具抛错时，错误文本会返回给模型，便于改参数重试。每个工具最多重试 `fault-agent.agent.tool-max-retries` 次。单轮最多 `fault-agent.agent.max-steps` 步，避免死循环。每次尝试都会写入 `agent_tool_trace`。

### 多轮记忆

会话消息全部落库。当消息数超过 `memory-compress-threshold` 时，较早轮次被压缩进 `agent_session.summary`，最近 `memory-keep-messages` 条保持原文。后续提示词同时带上摘要和未压缩原文。

### 模型失败回退

模型超时或调用异常时，接口不直接失败，而是返回事先检索到的手册原文，并标记 `fallback=true`。

### 演示模式与真实模型

未配置有效 API Key 时自动进入演示模式，测试和评测可离线运行。配置 `OPENAI_API_KEY` 或 `DEEPSEEK_API_KEY` 后，走 OpenAI 兼容接口，默认 `https://api.deepseek.com`。

## 目录

```
.
├── pom.xml
├── docker-compose.yml
├── sql/                      # 与设备管理系统一致的表结构、演示数据和 Agent 表
├── scripts/run-eval.sh       # 实际跑评测集
├── eval/eval-set.json
└── src/main/
    ├── java/com/dms/faultagent/
    │   ├── agent/            # 工具、执行器、排查循环
    │   ├── llm/              # 演示模型与 OpenAI 兼容客户端
    │   ├── retrieval/        # 手册加载与 BM25 检索
    │   ├── service/          # 台账查询、提案确认、记忆、轨迹
    │   └── eval/             # 评测入口
    └── resources/
        ├── manuals/          # 按品牌型号编写的维修手册
        ├── db/               # 独立运行用的 H2 结构与演示数据
        └── eval/eval-set.json
```

## 运行

需要 JDK 21 与 Maven。

### 测试

```bash
mvn test
```

测试使用内存库，表结构与设备管理系统一致，并加载同一批设备编号与历史工单。

### 本地演示（无需 MySQL、无需模型 Key）

```bash
mvn spring-boot:run
```

默认 `standalone` 配置，端口 `8088`。示例：

```bash
curl -s http://127.0.0.1:8088/api/agent/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"demo-1","deviceCode":"SB-2024-0003","message":"开机后显示器无信号"}'
```

提交报修（只生成提案）：

```bash
curl -s http://127.0.0.1:8088/api/agent/chat \
  -H 'Content-Type: application/json' \
  -d '{"sessionId":"demo-2","deviceCode":"SB-2024-0005","message":"空调不制冷，请提交报修"}'
```

确认后才写入工单，把返回的 `pendingProposalId` 代入：

```bash
curl -s -X POST http://127.0.0.1:8088/api/repairs/proposals/1/confirm
```

查看工具轨迹：

```bash
curl -s http://127.0.0.1:8088/api/agent/sessions/demo-1/traces
```

### 对接已有 MySQL

1. 确认库中已有 `device`、`device_category`、`device_repair`。
2. 执行 `sql/agent-tables.sql`。
3. 启动：

```bash
SPRING_PROFILES_ACTIVE=default \
DB_HOST=127.0.0.1 DB_PASSWORD=你的数据库密码 \
mvn spring-boot:run
```

如需真实模型，再设置 `DEEPSEEK_API_KEY` 或 `OPENAI_API_KEY`。

### Docker Compose

```bash
docker compose up --build
```

会启动 MySQL，并导入与设备管理系统一致的台账演示数据。

### 评测

```bash
./scripts/run-eval.sh
```

脚本会加载 `eval/eval-set.json`，对每条故障描述做手册检索，再跑一遍演示模式 Agent，统计：

- 检索命中率：期望手册章节是否出现在 Top-K
- 引用命中率：最终回答或回退结果是否引用该章节

结果同时写入 `eval/last-run.json`。评测集目前 10 条，只覆盖检索与引用命中，不评估真实模型回答质量。

## 接口一览

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/agent/chat` | 故障排查对话 |
| GET | `/api/agent/sessions/{sessionId}` | 查看原文与摘要 |
| GET | `/api/agent/sessions/{sessionId}/traces` | 查看工具轨迹 |
| GET | `/api/repairs/proposals` | 待确认提案 |
| POST | `/api/repairs/proposals/{id}/confirm` | 确认并写入 `device_repair` |
| POST | `/api/repairs/proposals/{id}/reject` | 拒绝提案 |
| GET | `/api/devices/{deviceCode}` | 查询台账 |
| GET | `/api/devices/{deviceCode}/repairs` | 查询历史工单 |

## 设计取舍与已知边界

- **检索用 BM25 而不是向量**：手册只有 18 份、按品牌型号组织，故障描述里型号与现象关键词明确，BM25 离线可复现、不用维护 embedding 服务。代价是同义说法（如“黑屏”和“无信号”）的语义召回弱于向量检索，手册规模变大后需要重新评估。
- **Agent 循环自己写、不用框架**：步数上限、工具重试、轨迹落库和失败回退都在显式循环里，行为可预测、好排查；代价是工具编排能力不如成熟框架，复杂多步规划需要自己补。
- **写操作必须人工确认**：模型只能生成报修提案，确认后才写 `device_repair`。多一道人工环节，换取模型误判时不产生错误工单。
- **已知边界**：演示模式是规则驱动的离线模型，只验证工具链路，不代表真实大模型效果；多轮记忆的摘要是规则截断拼接，不是模型生成的语义摘要，长会话下会丢细节；评测集 10 条，覆盖面有限。

