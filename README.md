# Life Prediction MICS

## 项目简介

`life-prediction-mics` 是一个面向健康数据分析与寿命预测场景的多模块微服务系统，围绕“个人健康档案采集、寿命预测分析、AI 健康问答、国家寿命数据展示、后台权限管理”构建完整业务闭环。

项目采用前后端分离架构，后端以 Spring Cloud Alibaba 微服务体系为核心，配合 Python 预测服务承载机器学习模型推理，前端使用 Vue 3 + TypeScript 提供统一交互界面，适合课程设计、毕业设计、健康数据分析类项目展示与二次开发。

## 核心特色

- 多模块微服务架构：网关、认证、数据、AI 对话、Python 预测服务解耦部署，职责边界清晰。
- 寿命预测分年龄分层：针对 `0-29`、`30-59`、`60+` 三类年龄段使用不同模型策略进行预测。
- 问卷驱动预测流程：前端根据年龄段动态加载问卷，结合个人健康数据和体检报告进行预填与推理。
- AI 健康助手：集成 Spring AI + 智谱模型，支持单轮问答、流式 SSE 对话、历史会话管理。
- 体检报告智能解析：Python 服务支持上传体检图片，通过视觉模型自动抽取关键健康指标。
- 健康计划闭环：预测结果中的建议可以直接转为待执行健康计划，并在仪表盘展示执行情况。
- 国家寿命数据分析：支持国家寿命数据分页查询、历史趋势、区域统计、国家对比分析。
- 完整后台管理能力：包含用户、角色、菜单、权限、操作日志、问卷题库等管理模块。
- 权限体系完整：基于 Sa-Token + Redis 实现登录态、权限校验、菜单控制与微服务共享认证。

## 系统架构

```text
life-prediction-web (Vue 3)
        |
        v
life-prediction-gateway : 10000
   |          |           |           |
   v          v           v           v
auth:10001  data:10003  agent:10002  pre-py:10004
   |          |           |           |
   +----------+-----------+-----------+
                    |
              MySQL / Redis / Nacos
```

### 服务划分

| 模块 | 端口 | 技术方向 | 说明 |
| --- | --- | --- | --- |
| `life-prediction-web` | 3000 | Vue 3 前端 | 用户端与管理端统一界面 |
| `life-prediction-gateway` | 10000 | Spring Cloud Gateway | 统一入口、路由转发、跨域与鉴权 |
| `life-prediction-auth` | 10001 | Spring Boot | 用户认证、RBAC、菜单权限、日志管理 |
| `life-prediction-data` | 10003 | Spring Boot | 国家寿命数据、个人健康数据、体检报告、问卷、统计分析 |
| `life-prediction-agent` | 10002 | Spring AI | AI 健康问答、SSE 流式输出、会话历史管理 |
| `life-prediction-pre-py` | 10004 | FastAPI + ML | 寿命预测、模型管理、异步任务、体检图片解析 |
| `life-prediction-common` | - | 公共模块 | 通用响应、异常、过滤器、日志、数据库配置 |

## 技术栈

### 前端

- Vue 3
- TypeScript
- Vite
- Pinia
- Vue Router
- Vue I18n
- Axios
- Tailwind CSS
- Sass
- Chart.js / vue-chartjs
- Three.js / OGL

### Java 微服务

- Java 17
- Spring Boot 3.2.5
- Spring Cloud 2023.0.3
- Spring Cloud Alibaba 2023.0.1.2
- Spring Cloud Gateway
- Nacos 注册中心与配置中心
- Sa-Token
- Redis
- MyBatis-Flex
- MapStruct
- Log4j2
- Hutool
- JustAuth
- Spring AI

### Python 预测服务

- FastAPI
- Uvicorn
- Pydantic
- Celery
- Redis
- Watchdog
- NumPy
- Pandas
- Scikit-learn
- XGBoost
- PyTorch
- Lifelines
- httpx

### 数据与基础设施

- MySQL 8.x
- Redis 7.x / Redis Stack
- Nacos 2.x+
- Docker（可选，用于中间件启动）

## 业务功能

### 1. 用户与权限体系

- 用户注册、登录、登录状态校验
- 支持用户名 / 手机号 / 邮箱等登录方式
- 支持 GitHub、Google 第三方登录接入
- 角色、权限、菜单三位一体管理
- 动态菜单树与前端动态路由生成
- 操作日志记录与后台查询

### 2. 个人健康档案管理

- 个人健康数据录入、分页查询、趋势分析
- 最近一次健康数据展示
- 指定日期范围内健康记录查询
- 管理员查看与维护所有用户健康数据

### 3. 体检报告管理

- 体检报告录入、编辑、删除、详情查看
- 最近一次体检报告快速读取
- 管理员查看全量体检报告
- 上传体检图片后由 AI 自动解析指标并回填表单

### 4. 寿命预测

- 前端按年龄段动态加载问卷
- 支持同步预测与异步预测
- 返回预测寿命、置信度、风险因子、健康评分、建议列表
- 支持预测历史与预测统计查询
- 支持模型元数据查询、模型重载、手动触发增量训练
- 支持下载或打印可视化长寿分析报告

### 5. 健康计划闭环

- 将预测建议一键加入健康计划
- 支持计划新增、完成、删除
- 仪表盘展示计划总量、待办量、完成率和分布情况

### 6. 国家寿命数据分析

- 国家寿命数据分页查询
- 国家历史寿命趋势查看
- 区域统计分析
- 多国家横向对比分析
- 适合课程设计中的可视化展示与研究分析

### 7. AI 健康助手

- 单轮问答与 SSE 流式输出
- 会话历史保存与会话标题修改
- 结合用户健康数据、体检报告、预测结果、健康计划进行上下文回答
- 支持中文和英文两种系统提示词

### 8. 科研与管理扩展

- 问卷管理：题目新增、编辑、删除、排序
- 研究分析接口：趋势、队列、相关性、区域对比、导出
- 统计分析接口：概览、年龄分布、风险因素、预测准确率、自定义报告

## 预测模型设计

项目中的 Python 预测服务内置 `life_prediction` 模型，并按年龄段拆分为三类策略：

| 年龄段 | 模型思路 | 特征方向 |
| --- | --- | --- |
| `0-29` | XGBoost 回归 | 遗传背景、成长环境、行为风险、心理稳定性 |
| `30-59` | 深度学习 + Cox 风险思路 | 吸烟、血压、BMI、活动水平、腰围、压力、家族史 |
| `60+` | XGBoost 生存风险思路 | ADL、认知能力、慢病数量、吸烟情况 |

同时模型还融合了五个维度的量表评分：

- 生活方式
- 生理指标
- 遗传与家族史
- 环境暴露
- 医疗干预

当前仓库中已包含模型文件、模型元数据以及增量训练相关代码，便于直接演示与后续优化。

## 前端页面概览

### 用户端

- 首页
- 登录 / 注册
- 仪表盘
- 个人健康数据
- 寿命预测
- AI 健康助手
- 国家数据
- 体检报告
- 设置

### 管理端

- 用户管理
- 角色管理
- 菜单管理
- 权限管理
- 操作日志
- 问卷管理

## 目录结构

```text
life-prediction-mics/
├─ docs/                         # 项目说明、数据库脚本、论文辅助文档
├─ life-prediction-web/         # Vue 3 前端
├─ life-prediction-gateway/     # 网关服务
├─ life-prediction-auth/        # 认证与权限服务
├─ life-prediction-data/        # 数据服务
├─ life-prediction-agent/       # AI 对话服务
├─ life-prediction-pre-py/      # Python 预测服务
├─ life-prediction-common/      # Java 公共模块
├─ 画图工具/                     # 架构图、ER 图、用例图等 drawio 文件
├─ pom.xml                      # Maven 聚合工程
└─ README.md
```

## 运行环境要求

| 环境 | 建议版本 |
| --- | --- |
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| npm | 9+ |
| Python | 3.9+ |
| MySQL | 8.x |
| Redis | 7.x |
| Nacos | 2.x+ |

## 快速开始

### 1. 准备基础服务

需要先启动以下中间件：

- MySQL
- Redis
- Nacos

仓库中已提供参考命令：

- [中间件启动命令.md](./中间件启动命令.md)
- [docs/init_auth_data.sql](./docs/init_auth_data.sql)
- [life-prediction-data/doc/init_data.sql](./life-prediction-data/doc/init_data.sql)
- [life-prediction-data/doc/init_prediction_log.sql](./life-prediction-data/doc/init_prediction_log.sql)
- [life-prediction-agent/doc/init_chat_tables.sql](./life-prediction-agent/doc/init_chat_tables.sql)

### 2. 启动前端

```bash
cd life-prediction-web
npm install
npm run dev
```

默认访问地址：`http://localhost:3000`

### 3. 启动 Java 微服务

推荐按模块分别启动：

```bash
mvn -pl life-prediction-auth -am spring-boot:run
mvn -pl life-prediction-data -am spring-boot:run
mvn -pl life-prediction-agent -am spring-boot:run
mvn -pl life-prediction-gateway -am spring-boot:run
```

也可以在 IDEA 中分别运行各模块启动类：

- `com.botter.AuthStartApplication`
- `com.botter.DataStartApplication`
- `com.botter.AgentStartApplication`
- `com.botter.GateWayStartApplication`

### 4. 启动 Python 预测服务

```bash
cd life-prediction-pre-py
pip install -r requirements.txt
python -m uvicorn app.main:app --host 0.0.0.0 --port 10004 --reload
```

如果需要异步预测任务，请额外启动 Celery Worker：

```bash
celery -A app.tasks.prediction_task worker --loglevel=info
```

## 推荐启动顺序

1. MySQL / Redis / Nacos
2. `life-prediction-auth`
3. `life-prediction-data`
4. `life-prediction-agent`
5. `life-prediction-pre-py`
6. `life-prediction-gateway`
7. `life-prediction-web`

## 服务端口与访问入口

| 服务 | 端口 | 说明 |
| --- | --- | --- |
| 前端 | 3000 | `http://localhost:3000` |
| 网关 | 10000 | `http://localhost:10000` |
| 认证服务 | 10001 | 由网关转发访问 |
| AI 服务 | 10002 | 由网关转发访问 |
| 数据服务 | 10003 | 由网关转发访问 |
| Python 预测服务 | 10004 | 由网关 `/pre/**` 转发 |
| Nacos | 8848 | `http://localhost:8848/nacos` |
| MySQL | 3306 | 本地数据库 |
| Redis | 6379 | 本地缓存与会话 |

### 网关路由前缀

| 前缀 | 对应服务 |
| --- | --- |
| `/auth/**` | 认证服务 |
| `/data/**` | 数据服务 |
| `/ai/**` | AI 服务 |
| `/pre/**` | Python 预测服务 |

## 文档与接口说明

仓库中已经包含较完整的接口和说明文档：

- [API_SUMMARY.md](./API_SUMMARY.md)
- [life-prediction-auth/API_DOC.md](./life-prediction-auth/API_DOC.md)
- [life-prediction-data/API_DOC.md](./life-prediction-data/API_DOC.md)
- [life-prediction-pre-py/API_PARAMS.md](./life-prediction-pre-py/API_PARAMS.md)
- [docs/开发环境说明.md](./docs/开发环境说明.md)
- [docs/ER图与实体图说明.md](./docs/ER图与实体图说明.md)

## 开发说明

### 前端代理

前端 Vite 已配置代理：

- `/api -> http://localhost:10000`

因此前端开发时统一请求网关即可。

### 权限与认证

系统使用 `satoken` 请求头传递登录态，格式如下：

```text
satoken: Botter <token>
```

### 配置建议

- 当前仓库中的部分配置采用本地开发默认值，部署前建议统一迁移到环境变量或 Nacos 配置中心。
- 数据库、Redis、第三方 AI Key 等敏感信息不建议继续以明文形式保留在提交内容中。

## 项目亮点总结

如果这个仓库用于课程设计、毕业设计或答辩展示，比较有竞争力的点主要在于：

- 不是单体 CRUD，而是完整的微服务拆分架构
- 同时覆盖 Web 前端、Java 微服务、Python AI/模型服务三类技术栈
- 有真实业务闭环：采集数据 -> 问卷预测 -> AI 解读 -> 健康计划执行
- 有研究与后台能力，不只面向普通用户页面
- 具备模型管理、增量训练、图像解析、流式问答等扩展能力

## License

本项目当前仓库附带 [LICENSE](./LICENSE) 文件，使用前请结合实际需求确认许可范围。
