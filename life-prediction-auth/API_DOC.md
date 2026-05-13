# Auth 服务接口文档

> 版本: v1.1  
> 更新时间: 2024-12-05  
> 基础路径: `/auth`

---

## 目录

- [概述](#概述)
- [认证说明](#认证说明)
- [用户接口](#用户接口)
- [角色接口](#角色接口)
- [权限接口](#权限接口)
- [错误码说明](#错误码说明)

---

## 概述

Auth服务提供用户认证、角色管理、权限管理等功能。采用 Sa-Token 框架实现会话管理和权限控制。

### 技术栈
- **框架**: Spring Boot 3.x
- **认证**: Sa-Token + Redis
- **ORM**: MyBatis-Flex
- **数据库**: MySQL 8.x

---

## 认证说明

### 登录认证

本系统采用 Token 认证方式，登录成功后会返回 Token，后续请求需在请求头中携带 Token。

**Token 传递方式:**
```
Header: satoken: Botter <token_value>
```

### 免认证接口

以下接口无需登录即可访问：
- `POST /user/register` - 用户注册
- `POST /user/login` - 用户登录
- `GET /user/checkLogin` - 检查登录状态

### 仅需登录接口

以下接口仅需登录即可访问，无需特定权限：
- `GET /user/getCurrentUserRolePermission` - 获取当前用户角色权限信息

### 权限码说明

| 权限码 | 说明 |
|--------|------|
| `system:user:view` | 查看用户 |
| `system:user:create` | 创建用户 |
| `system:user:edit` | 编辑用户 |
| `system:user:delete` | 删除用户 |
| `system:role:view` | 查看角色 |
| `system:role:create` | 创建角色 |
| `system:role:edit` | 编辑角色 |
| `system:role:delete` | 删除角色 |
| `system:role:assign` | 分配权限 |

---

## 用户接口

### 1. 用户注册

注册新用户，成功后自动分配"普通用户"角色。

**请求:**
```
POST /user/register
Content-Type: application/json
```

**请求体:**
```json
{
  "username": "string",     // 必填，用户名，5-128字符
  "password": "string",     // 必填，密码，≥6字符
  "phone": "string",        // 必填，手机号，11位
  "email": "string",        // 选填，邮箱
  "nickname": "string"      // 选填，昵称，默认为用户名
}
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

**错误响应:**
```json
{
  "code": 500,
  "message": "用户名已存在",
  "data": null
}
```

---

### 2. 用户登录

用户登录，支持用户名、手机号、邮箱三种方式。

**请求:**
```
POST /user/login
Content-Type: application/json
```

**请求体:**
```json
{
  "username": "string",     // 用户名/手机号/邮箱 三选一
  "phone": "string",
  "email": "string",
  "password": "string"      // 必填，密码
}
```

**响应:**
```json
{
  "code": 200,
  "message": "登录成功",
  "data": "t0_rtyLAkq6D2NpBP_rLgVHKbNI5UlSsHi__"
}
```

> 登录成功后，Token 会自动设置到响应头 `satoken` 中。

---

### 3. 检查登录状态

检查指定用户是否已登录。

**请求:**
```
GET /user/checkLogin?loginId={loginId}
```

**参数:**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| loginId | string | 是 | 用户ID |

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true    // true-已登录, false-未登录
}
```

---

### 4. 更新用户信息

更新用户信息。

**请求:**
```
POST /user/update
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:user:edit`

**请求体:**
```json
{
  "id": 123456789,          // 必填，用户ID
  "nickname": "string",     // 选填
  "email": "string",        // 选填
  "phone": "string",        // 选填
  "avatar": "string"        // 选填，头像URL
}
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

---

### 5. 批量更新用户信息

批量更新多个用户信息。

**请求:**
```
POST /user/updateBatch
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:user:edit`

**请求体:**
```json
[
  {
    "id": 123456789,
    "nickname": "string"
  },
  {
    "id": 987654321,
    "email": "test@example.com"
  }
]
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

---

### 6. 删除用户

删除单个用户。

**请求:**
```
POST /user/delete
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:user:delete`

**请求体:**
```json
{
  "id": 123456789    // 必填，用户ID
}
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

---

### 7. 批量删除用户

批量删除多个用户。

**请求:**
```
POST /user/deleteBatch
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:user:delete`

**请求体:**
```json
[
  { "id": 123456789 },
  { "id": 987654321 }
]
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

---

### 8. 根据ID查询用户

根据用户ID获取用户详情。

**请求:**
```
GET /user/getUserInfoById?id={id}
Authorization: satoken: <token>
```

**权限:** `system:user:view`

**参数:**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | string | 是 | 用户ID |

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 123456789,
    "username": "testuser",
    "nickname": "测试用户",
    "phone": "13800138000",
    "email": "test@example.com",
    "avatar": "https://...",
    "userType": "normal_user",
    "status": 1,
    "createTime": "2024-01-01 12:00:00"
  }
}
```

---

### 9. 根据实体查询用户

根据实体条件查询用户信息。

**请求:**
```
POST /user/getUserInfoByEntity
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:user:view`

**请求体:**
```json
{
  "id": 123456789    // 必填，用户ID
}
```

---

### 10. 条件查询用户列表

根据条件查询用户列表。

**请求:**
```
POST /user/getUserInfoByCondition
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:user:view`

**请求体:**
```json
{
  "username": "string",     // 选填，模糊匹配
  "phone": "string",        // 选填
  "status": 1               // 选填，状态
}
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 123456789,
      "username": "testuser",
      "nickname": "测试用户"
    }
  ]
}
```

---

### 11. 获取当前用户角色权限信息

获取当前登录用户的角色和权限信息，该接口对外提供，用于其他服务获取当前用户的权限和角色。

**请求:**
```
GET /user/getCurrentUserRolePermission
Authorization: satoken: <token>
```

**权限:** 仅需登录

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "userId": 123456789,
    "username": "testuser",
    "nickname": "测试用户",
    "roles": ["normal_user", "vip_user"],
    "permissions": ["system:user:view", "system:role:view"]
  }
}
```

**响应字段说明:**
| 字段 | 类型 | 说明 |
|------|------|------|
| userId | long | 用户ID |
| username | string | 用户名 |
| nickname | string | 昵称 |
| roles | array | 角色编码列表 |
| permissions | array | 权限编码列表 |

**错误响应:**
```json
{
  "code": 500,
  "message": "用户不存在",
  "data": null
}
```

---

## 角色接口

### 1. 添加角色

创建新角色，必须关联至少一个权限。

**请求:**
```
POST /role/add
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:role:create`

**请求体:**
```json
{
  "roleCode": "string",         // 必填，角色编码，唯一
  "roleName": "string",         // 必填，角色名称
  "roleLevel": 100,             // 选填，角色级别
  "scopeType": 1,               // 选填，数据范围
  "remark": "string",           // 选填，备注
  "permissionIds": [1, 2, 3]    // 必填，权限ID列表，至少一个
}
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

**错误响应:**
```json
{
  "code": 500,
  "message": "权限ID列表不能为空，新增角色必须关联至少一个权限",
  "data": null
}
```

---

### 2. 更新角色

更新角色信息，必须关联至少一个权限。

**请求:**
```
PUT /role/update
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** `system:role:edit`

**请求体:**
```json
{
  "id": 123456789,              // 必填，角色ID
  "roleName": "string",         // 选填
  "roleLevel": 100,             // 选填
  "remark": "string",           // 选填
  "permissionIds": [1, 2, 3]    // 必填，权限ID列表
}
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

---

### 3. 删除角色

根据ID删除角色。

**请求:**
```
DELETE /role/remove/{id}
Authorization: satoken: <token>
```

**权限:** `system:role:delete`

**参数:**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | long | 是 | 角色ID |

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

---

### 4. 查询角色列表

获取所有角色列表。

**请求:**
```
GET /role/list
Authorization: satoken: <token>
```

**权限:** `system:role:view`

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "roleCode": "root",
      "roleName": "超级管理员",
      "roleLevel": 1,
      "status": 1
    },
    {
      "id": 3,
      "roleCode": "normal_user",
      "roleName": "普通用户",
      "roleLevel": 100,
      "status": 1
    }
  ]
}
```

---

### 5. 查询角色详情

根据ID获取角色详情。

**请求:**
```
GET /role/getInfo/{id}
Authorization: satoken: <token>
```

**权限:** `system:role:view`

**参数:**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | long | 是 | 角色ID |

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "id": 1,
    "roleCode": "root",
    "roleName": "超级管理员",
    "roleLevel": 1,
    "scopeType": 4,
    "status": 1,
    "isSystem": 1,
    "remark": "系统最高权限",
    "createTime": "2024-01-01 00:00:00"
  }
}
```

---

### 6. 分页查询角色

分页获取角色列表。

**请求:**
```
GET /role/page?pageNumber={pageNumber}&pageSize={pageSize}
Authorization: satoken: <token>
```

**权限:** `system:role:view`

**参数:**
| 参数 | 类型 | 必填 | 默认值 | 说明 |
|------|------|------|--------|------|
| pageNumber | int | 否 | 1 | 页码 |
| pageSize | int | 否 | 10 | 每页数量 |

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": {
    "pageNumber": 1,
    "pageSize": 10,
    "totalPage": 1,
    "totalRow": 5,
    "records": [
      {
        "id": 1,
        "roleCode": "root",
        "roleName": "超级管理员"
      }
    ]
  }
}
```

---

## 权限接口

> ⚠️ 注意：权限的增删改操作需要 `root` 角色，查询操作需要 `system:role:assign` 权限。

### 1. 添加权限

创建新权限（仅超级管理员可操作）。

**请求:**
```
POST /permission/add
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** 需要 `root` 角色

**请求体:**
```json
{
  "permissionCode": "string",   // 必填，权限编码，唯一
  "permissionName": "string",   // 必填，权限名称
  "permissionType": 4,          // 必填，类型：1-目录,2-菜单,3-按钮,4-API
  "parentId": 0,                // 选填，父权限ID，默认0为顶级
  "path": "string",             // 选填，路由路径
  "component": "string",        // 选填，组件路径
  "icon": "string",             // 选填，图标
  "apiUrl": "string",           // 选填，API地址
  "apiMethod": "string",        // 选填，HTTP方法
  "sort": 0,                    // 选填，排序
  "remark": "string"            // 选填，备注
}
```

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": true
}
```

---

### 2. 更新权限

更新权限信息（仅超级管理员可操作）。

**请求:**
```
PUT /permission/update
Content-Type: application/json
Authorization: satoken: <token>
```

**权限:** 需要 `root` 角色

**请求体:**
```json
{
  "id": 123456789,              // 必填，权限ID
  "permissionName": "string",   // 选填
  "path": "string",             // 选填
  "sort": 1                     // 选填
}
```

---

### 3. 删除权限

删除权限（仅超级管理员可操作）。

**请求:**
```
DELETE /permission/remove/{id}
Authorization: satoken: <token>
```

**权限:** 需要 `root` 角色

**参数:**
| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| id | long | 是 | 权限ID |

---

### 4. 查询权限列表

获取所有权限列表。

**请求:**
```
GET /permission/list
Authorization: satoken: <token>
```

**权限:** `system:role:assign`

**响应:**
```json
{
  "code": 200,
  "message": "success",
  "data": [
    {
      "id": 1,
      "permissionCode": "system:user:view",
      "permissionName": "查看用户列表",
      "permissionType": 4,
      "status": 1
    }
  ]
}
```

---

### 5. 查询权限详情

根据ID获取权限详情。

**请求:**
```
GET /permission/getInfo/{id}
Authorization: satoken: <token>
```

**权限:** `system:role:assign`

---

### 6. 分页查询权限

分页获取权限列表。

**请求:**
```
GET /permission/page?pageNumber={pageNumber}&pageSize={pageSize}
Authorization: satoken: <token>
```

**权限:** `system:role:assign`

---

## 错误码说明

| 状态码 | 说明 |
|--------|------|
| 200 | 成功 |
| 401 | 未登录或Token失效 |
| 403 | 无权限访问 |
| 500 | 服务器内部错误 |

### 常见错误信息

| 错误信息 | 说明 |
|----------|------|
| `用户名已存在` | 注册时用户名重复 |
| `手机号已注册` | 注册时手机号重复 |
| `用户名或密码错误` | 登录凭证错误 |
| `权限ID列表不能为空` | 创建/更新角色时未关联权限 |
| `Token无效` | Sa-Token校验失败 |
| `无此权限` | 当前用户缺少所需权限 |

---

## 数据字典

### 用户状态 (status)
| 值 | 说明 |
|----|------|
| 0 | 禁用 |
| 1 | 正常 |

### 权限类型 (permissionType)
| 值 | 说明 |
|----|------|
| 1 | 目录 |
| 2 | 菜单 |
| 3 | 按钮 |
| 4 | API |

### 数据范围 (scopeType)
| 值 | 说明 |
|----|------|
| 1 | 仅本人数据 |
| 2 | 本部门数据 |
| 3 | 本部门及下级 |
| 4 | 全部数据 |

### 默认角色
| 角色编码 | 角色名称 | 说明 |
|----------|----------|------|
| root | 超级管理员 | 系统最高权限 |
| system_admin | 系统管理员 | 平台运营管理 |
| normal_user | 普通用户 | 注册默认分配 |
| vip_user | VIP用户 | 高级功能 |
| doctor | 医生 | 医疗专业人员 |

---

## 更新日志

### v1.1 (2024-12-05)
- 新增获取当前用户角色权限信息接口 `GET /user/getCurrentUserRolePermission`
- 新增 `UserRolePermissionVO` 用于返回用户角色权限信息

### v1.0 (2024-12-04)
- 初始版本
- 实现用户注册、登录、CRUD功能
- 实现角色管理，新增角色必须关联权限
- 实现权限管理
- 实现Sa-Token接口级别权限校验
- 用户注册自动分配普通用户角色
