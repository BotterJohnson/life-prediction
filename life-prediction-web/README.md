# Life Prediction Web

寿命预测与健康数据智能分析系统 - 前端项目

## 技术栈

- **框架**: Vue 3 + TypeScript
- **构建工具**: Vite 5
- **状态管理**: Pinia
- **路由**: Vue Router 4
- **样式**: Tailwind CSS + SCSS
- **国际化**: Vue I18n
- **HTTP**: Axios
- **图表**: Chart.js + vue-chartjs

## 设计规范

### 配色方案（浅蓝色主题）

| 颜色 | 色值 | 用途 |
|------|------|------|
| Primary-50 | #E3F2FD | 背景色 |
| Primary-100 | #BBDEFB | 浅色背景 |
| Primary-200 | #90CAF9 | 边框、分割线 |
| Primary-500 | #2196F3 | 主色调 |
| Primary-600 | #1E88E5 | 悬停状态 |
| Primary-700 | #1976D2 | 激活状态 |

### 圆角规范

- 小组件（标签、徽章）: 8px
- 中等组件（按钮、输入框）: 12px
- 大组件（卡片、模态框）: 16px
- 特大组件（容器）: 20px

### 阴影规范

- 柔和阴影: `0 2px 15px -3px rgba(0, 0, 0, 0.07)`
- 卡片阴影: `0 4px 20px -2px rgba(33, 150, 243, 0.1)`
- 悬停阴影: `0 8px 30px -4px rgba(33, 150, 243, 0.15)`

## 项目结构

```
src/
├── api/          # API 接口封装
├── assets/       # 静态资源
├── components/   # 公共组件
├── composables/  # 组合式函数
├── layouts/      # 布局组件
├── locales/      # 国际化文件
├── router/       # 路由配置
├── stores/       # Pinia 状态管理
├── styles/       # 全局样式
├── types/        # TypeScript 类型
├── utils/        # 工具函数
└── views/        # 页面组件
```

## 快速开始

```bash
# 安装依赖
npm install

# 启动开发服务器
npm run dev

# 构建生产版本
npm run build

# 预览生产版本
npm run preview
```

## 页面路由

### 官网页面（无需登录）
- `/` - 首页
- `/login` - 登录
- `/register` - 注册

### 应用系统（需要登录）
- `/app/dashboard` - 仪表盘
- `/app/country-data` - 国家寿命数据
- `/app/personal-health` - 个人健康数据
- `/app/checkup-report` - 体检报告
- `/app/prediction` - 寿命预测
- `/app/ai-chat` - AI健康助手
- `/app/settings` - 设置

## API 代理配置

开发环境下，所有 `/api` 请求会被代理到 `http://localhost:10000`（网关服务）。

## 国际化

支持中文（zh-CN）和英文（en-US），可在设置页面切换语言。

## 认证

使用 Sa-Token 进行认证，Token 存储在 localStorage 中，请求时自动添加到请求头：

```
Header: satoken: Botter <token_value>
```
