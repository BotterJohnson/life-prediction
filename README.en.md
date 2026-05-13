# Life Prediction MICS

## Overview

`life-prediction-mics` is a multi-module microservices system designed for health data analysis and life expectancy prediction. It builds a complete business flow around personal health record collection, lifespan prediction, AI-powered health consultation, country-level life expectancy analysis, and backend permission management.

The project adopts a front-end/back-end separated architecture. The backend is built on Spring Cloud Alibaba microservices, the prediction engine is provided by a dedicated Python service, and the frontend is implemented with Vue 3 + TypeScript. It is suitable for graduation projects, course design demos, health data analysis systems, and secondary development.

## Core Highlights

- Microservices architecture: gateway, authentication, data service, AI chat service, and Python prediction service are deployed independently with clear responsibilities.
- Age-group-based lifespan prediction: different prediction strategies are used for `0-29`, `30-59`, and `60+` age groups.
- Questionnaire-driven prediction flow: the frontend dynamically loads questionnaires by age group and combines them with personal health records and checkup reports.
- AI health assistant: integrated with Spring AI and Zhipu models, supporting single-turn chat, SSE streaming chat, and chat history management.
- Intelligent checkup report parsing: the Python service can upload checkup images and extract health indicators through a vision model.
- Closed-loop health planning: prediction suggestions can be converted directly into health plans and tracked on the dashboard.
- Country life expectancy analytics: supports pagination, historical trends, region statistics, and country comparison.
- Complete admin system: includes user, role, menu, permission, operation log, and questionnaire management.
- Unified authentication and permission control: implemented with Sa-Token + Redis and shared across services.

## System Architecture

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

### Service Modules

| Module | Port | Tech Direction | Description |
| --- | --- | --- | --- |
| `life-prediction-web` | 3000 | Vue 3 frontend | Unified user-side and admin-side UI |
| `life-prediction-gateway` | 10000 | Spring Cloud Gateway | Unified entry, routing, CORS, and auth forwarding |
| `life-prediction-auth` | 10001 | Spring Boot | Authentication, RBAC, menu permissions, and operation logs |
| `life-prediction-data` | 10003 | Spring Boot | Country life expectancy data, personal health records, checkup reports, questionnaires, and statistics |
| `life-prediction-agent` | 10002 | Spring AI | AI health chat, SSE streaming output, and session history |
| `life-prediction-pre-py` | 10004 | FastAPI + ML | Lifespan prediction, model management, async tasks, and checkup image parsing |
| `life-prediction-common` | - | Shared module | Common response models, exceptions, filters, logging, and DB configuration |

## Tech Stack

### Frontend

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

### Java Microservices

- Java 17
- Spring Boot 3.2.5
- Spring Cloud 2023.0.3
- Spring Cloud Alibaba 2023.0.1.2
- Spring Cloud Gateway
- Nacos
- Sa-Token
- Redis
- MyBatis-Flex
- MapStruct
- Log4j2
- Hutool
- JustAuth
- Spring AI

### Python Prediction Service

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

### Data and Infrastructure

- MySQL 8.x
- Redis 7.x / Redis Stack
- Nacos 2.x+
- Docker (optional, for middleware startup)

## Main Features

### 1. User and Permission Management

- User registration, login, and login state checking
- Multiple login identifiers such as username, phone number, and email
- Third-party login integration with GitHub and Google
- Role, permission, and menu management
- Dynamic menu tree and frontend dynamic route generation
- Operation log recording and query

### 2. Personal Health Record Management

- Create, query, and analyze personal health data
- Latest health record retrieval
- Date-range-based health record query
- Admin access to all users' health records

### 3. Checkup Report Management

- Create, edit, delete, and view checkup reports
- Quick access to the latest report
- Admin access to all reports
- AI-based extraction of structured indicators from uploaded report images

### 4. Lifespan Prediction

- Dynamic questionnaires loaded by age group
- Synchronous and asynchronous prediction APIs
- Prediction result includes lifespan, confidence, risk factors, health score, and suggestions
- Prediction history and statistics
- Model metadata query, model reload, and manual incremental training trigger
- Downloadable or printable visualized lifespan analysis report

### 5. Health Plan Closed Loop

- One-click conversion from prediction suggestions to health plans
- Add, complete, and delete health plans
- Dashboard-based plan statistics and execution display

### 6. Country Life Expectancy Analytics

- Paged country life expectancy query
- Historical trend query by country
- Regional statistics
- Multi-country comparison analysis

### 7. AI Health Assistant

- Single-turn chat and SSE streaming chat
- Session persistence and title update
- Context-aware replies based on health data, checkup reports, prediction results, and health plans
- Chinese and English prompt templates

### 8. Research and Admin Extensions

- Questionnaire management: add, edit, delete, and reorder questions
- Research APIs: trends, cohorts, correlations, regional comparison, and export
- Statistics APIs: overview, age distribution, risk factors, prediction accuracy, and custom reports

## Prediction Model Design

The Python prediction service contains a built-in `life_prediction` model and applies different strategies for different age groups:

| Age Group | Model Idea | Feature Direction |
| --- | --- | --- |
| `0-29` | XGBoost regression | Genetic background, growth environment, behavior risk, mental stability |
| `30-59` | Deep learning + Cox-style risk modeling | Smoking, blood pressure, BMI, activity level, waist circumference, stress, family history |
| `60+` | XGBoost survival-risk-style modeling | ADL, cognition, chronic diseases, smoking |

The model also integrates five score dimensions:

- Lifestyle
- Physiological metrics
- Genetics and family history
- Environmental exposure
- Medical intervention

The repository already contains trained model files, model metadata, and incremental training related code, which makes the project suitable for both demonstration and further optimization.

## Frontend Pages

### User-side Pages

- Home
- Login / Register
- Dashboard
- Personal Health
- Lifespan Prediction
- AI Chat
- Country Data
- Checkup Report
- Settings

### Admin Pages

- User Management
- Role Management
- Menu Management
- Permission Management
- Operation Log
- Questionnaire Management

## Project Structure

```text
life-prediction-mics/
├─ docs/                         # Project docs, SQL scripts, thesis support materials
├─ life-prediction-web/         # Vue 3 frontend
├─ life-prediction-gateway/     # Gateway service
├─ life-prediction-auth/        # Authentication and permission service
├─ life-prediction-data/        # Data service
├─ life-prediction-agent/       # AI chat service
├─ life-prediction-pre-py/      # Python prediction service
├─ life-prediction-common/      # Shared Java module
├─ 画图工具/                     # drawio files for architecture, ER, and use-case diagrams
├─ pom.xml                      # Maven parent project
└─ README.en.md
```

## Environment Requirements

| Environment | Recommended Version |
| --- | --- |
| JDK | 17+ |
| Maven | 3.8+ |
| Node.js | 18+ |
| npm | 9+ |
| Python | 3.9+ |
| MySQL | 8.x |
| Redis | 7.x |
| Nacos | 2.x+ |

## Quick Start

### 1. Prepare Middleware

Start the following services first:

- MySQL
- Redis
- Nacos

Reference files already included in the repository:

- [中间件启动命令.md](./中间件启动命令.md)
- [docs/init_auth_data.sql](./docs/init_auth_data.sql)
- [life-prediction-data/doc/init_data.sql](./life-prediction-data/doc/init_data.sql)
- [life-prediction-data/doc/init_prediction_log.sql](./life-prediction-data/doc/init_prediction_log.sql)
- [life-prediction-agent/doc/init_chat_tables.sql](./life-prediction-agent/doc/init_chat_tables.sql)

### 2. Start the Frontend

```bash
cd life-prediction-web
npm install
npm run dev
```

Default access URL: `http://localhost:3000`

### 3. Start Java Microservices

Recommended commands:

```bash
mvn -pl life-prediction-auth -am spring-boot:run
mvn -pl life-prediction-data -am spring-boot:run
mvn -pl life-prediction-agent -am spring-boot:run
mvn -pl life-prediction-gateway -am spring-boot:run
```

You can also start them in IntelliJ IDEA via the corresponding startup classes:

- `com.botter.AuthStartApplication`
- `com.botter.DataStartApplication`
- `com.botter.AgentStartApplication`
- `com.botter.GateWayStartApplication`

### 4. Start the Python Prediction Service

```bash
cd life-prediction-pre-py
pip install -r requirements.txt
python -m uvicorn app.main:app --host 0.0.0.0 --port 10004 --reload
```

If asynchronous prediction is needed, start Celery Worker as well:

```bash
celery -A app.tasks.prediction_task worker --loglevel=info
```

## Recommended Startup Order

1. MySQL / Redis / Nacos
2. `life-prediction-auth`
3. `life-prediction-data`
4. `life-prediction-agent`
5. `life-prediction-pre-py`
6. `life-prediction-gateway`
7. `life-prediction-web`

## Ports and Access

| Service | Port | Description |
| --- | --- | --- |
| Frontend | 3000 | `http://localhost:3000` |
| Gateway | 10000 | `http://localhost:10000` |
| Auth Service | 10001 | Accessed via gateway |
| AI Service | 10002 | Accessed via gateway |
| Data Service | 10003 | Accessed via gateway |
| Python Prediction Service | 10004 | Forwarded by gateway via `/pre/**` |
| Nacos | 8848 | `http://localhost:8848/nacos` |
| MySQL | 3306 | Local database |
| Redis | 6379 | Local cache and session store |

### Gateway Route Prefixes

| Prefix | Target Service |
| --- | --- |
| `/auth/**` | Auth service |
| `/data/**` | Data service |
| `/ai/**` | AI service |
| `/pre/**` | Python prediction service |

## Documentation

The repository already contains detailed API and project documents:

- [API_SUMMARY.md](./API_SUMMARY.md)
- [life-prediction-auth/API_DOC.md](./life-prediction-auth/API_DOC.md)
- [life-prediction-data/API_DOC.md](./life-prediction-data/API_DOC.md)
- [life-prediction-pre-py/API_PARAMS.md](./life-prediction-pre-py/API_PARAMS.md)
- [docs/开发环境说明.md](./docs/开发环境说明.md)
- [docs/ER图与实体图说明.md](./docs/ER图与实体图说明.md)

## Development Notes

### Frontend Proxy

The Vite frontend already proxies:

- `/api -> http://localhost:10000`

So all frontend requests can go through the gateway in local development.

### Authentication Header

The system uses the `satoken` request header:

```text
satoken: Botter <token>
```

### Configuration Advice

- Some local development defaults are currently hardcoded in the repository. For production or public deployment, it is better to move them into environment variables or Nacos config.
- Sensitive values such as database credentials, Redis passwords, and third-party AI keys should not remain in plaintext in version-controlled files.

## Why This Project Stands Out

If this repository is used for a course project, graduation project, or demo presentation, its stronger points are:

- It is not a simple CRUD monolith, but a full microservices-based system
- It combines Web frontend, Java microservices, and Python AI/model services
- It has a complete business loop: collect data -> predict -> interpret with AI -> execute health plans
- It includes both user-facing features and backend/research capabilities
- It already contains model management, incremental training, image parsing, and streaming chat support

## License

This repository includes a [LICENSE](./LICENSE) file. Please check it before reuse or redistribution.
