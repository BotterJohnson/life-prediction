```mysql
CREATE TABLE `auth_user` (
                             `id` BIGINT NOT NULL  COMMENT '用户ID',
                             `username` VARCHAR(64) NOT NULL COMMENT '用户名',
                             `password` VARCHAR(128) NOT NULL COMMENT '密码(加密)',
                             `nickname` VARCHAR(64) DEFAULT NULL COMMENT '昵称',
                             `real_name` VARCHAR(64) DEFAULT NULL COMMENT '真实姓名',
                             `id_card` VARCHAR(32) DEFAULT NULL COMMENT '身份证号(加密)',
                             `phone` VARCHAR(32) DEFAULT NULL COMMENT '手机号(加密)',
                             `email` VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
                             `avatar` VARCHAR(512) DEFAULT NULL COMMENT '头像URL',
                             `gender` TINYINT DEFAULT 0 COMMENT '性别:0-未知,1-男,2-女',
                             `birthday` DATE DEFAULT NULL COMMENT '生日',
                             `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态:0-禁用,1-正常,2-锁定',
                             `user_type` VARCHAR(32) NOT NULL DEFAULT 'user' COMMENT '用户类型:user-普通用户,doctor-医生等',
                             `register_source` VARCHAR(32) DEFAULT 'web' COMMENT '注册来源:web,mobile,wechat,hospital',
                             `register_ip` VARCHAR(64) DEFAULT NULL COMMENT '注册IP',
                             `last_login_time` DATETIME DEFAULT NULL COMMENT '最后登录时间',
                             `last_login_ip` VARCHAR(64) DEFAULT NULL COMMENT '最后登录IP',
                             `login_count` INT DEFAULT 0 COMMENT '登录次数',
                             `remark` VARCHAR(512) DEFAULT NULL COMMENT '备注',
                             `creator` BIGINT DEFAULT NULL COMMENT '创建人',
                             `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                             `updater` BIGINT DEFAULT NULL COMMENT '更新人',
                             `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                             `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除:0-未删除,1-已删除',
                             `extend_json` JSON DEFAULT NULL COMMENT "扩展json字段",
                             PRIMARY KEY (`id`),
                             UNIQUE KEY `uk_username` (`username`, `deleted`),
                             UNIQUE KEY `uk_phone` (`phone`, `deleted`),
                             KEY `idx_user_type` (`user_type`),
                             KEY `idx_status` (`status`),
                             KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户表';

-- ========================================
-- 2. 角色表
-- ========================================
CREATE TABLE `auth_role` (
                             `id` BIGINT NOT NULL  COMMENT '角色ID',
                             `role_code` VARCHAR(64) NOT NULL COMMENT '角色编码(唯一标识)',
                             `role_name` VARCHAR(64) NOT NULL COMMENT '角色名称',
                             `role_level` INT NOT NULL DEFAULT 100 COMMENT '角色级别(数字越小权限越高)',
                             `scope_type` TINYINT NOT NULL DEFAULT 1 COMMENT '数据权限范围:1-仅本人,2-本部门,3-本部门及子部门,4-全部,5-自定义',
                             `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态:0-禁用,1-正常',
                             `is_system` TINYINT NOT NULL DEFAULT 0 COMMENT '是否系统内置:0-否,1-是(不可删除)',
                             `sort` INT DEFAULT 0 COMMENT '排序',
                             `remark` VARCHAR(512) DEFAULT NULL COMMENT '备注',
                             `creator` BIGINT DEFAULT NULL COMMENT '创建人',
                             `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                             `updater` BIGINT DEFAULT NULL COMMENT '更新人',
                             `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                             `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
                             `extend_json` JSON DEFAULT NULL COMMENT "扩展json字段",
                             PRIMARY KEY (`id`),
                             UNIQUE KEY `uk_role_code` (`role_code`, `deleted`),
                             KEY `idx_role_level` (`role_level`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色表';

-- ========================================
-- 3. 权限表(资源/菜单)
-- ========================================
CREATE TABLE `auth_permission` (
                                   `id` BIGINT NOT NULL  COMMENT '权限ID',
                                   `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父权限ID(0为顶级)',
                                   `permission_code` VARCHAR(128) NOT NULL COMMENT '权限编码',
                                   `permission_name` VARCHAR(64) NOT NULL COMMENT '权限名称',
                                   `permission_type` TINYINT NOT NULL COMMENT '类型:1-目录,2-菜单,3-按钮,4-API',
                                   `path` VARCHAR(256) DEFAULT NULL COMMENT '路由路径',
                                   `component` VARCHAR(256) DEFAULT NULL COMMENT '组件路径',
                                   `icon` VARCHAR(128) DEFAULT NULL COMMENT '图标',
                                   `api_url` VARCHAR(512) DEFAULT NULL COMMENT 'API接口地址(支持ant匹配)',
                                   `api_method` VARCHAR(16) DEFAULT NULL COMMENT 'HTTP方法:GET,POST,PUT,DELETE',
                                   `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态:0-禁用,1-正常',
                                   `visible` TINYINT NOT NULL DEFAULT 1 COMMENT '是否可见:0-隐藏,1-显示',
                                   `sort` INT DEFAULT 0 COMMENT '排序',
                                   `remark` VARCHAR(512) DEFAULT NULL COMMENT '备注',
                                   `creator` BIGINT DEFAULT NULL COMMENT '创建人',
                                   `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                   `updater` BIGINT DEFAULT NULL COMMENT '更新人',
                                   `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
                                   `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
                                   `extend_json` JSON DEFAULT NULL COMMENT "扩展json字段",
                                   PRIMARY KEY (`id`),
                                   UNIQUE KEY `uk_permission_code` (`permission_code`, `deleted`),
                                   KEY `idx_parent_id` (`parent_id`),
                                   KEY `idx_type` (`permission_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='权限表';

-- ========================================
-- 4. 用户-角色关联表
-- ========================================
CREATE TABLE `auth_user_role` (
                                  `id` BIGINT NOT NULL  COMMENT 'ID',
                                  `user_id` BIGINT NOT NULL COMMENT '用户ID',
                                  `role_id` BIGINT NOT NULL COMMENT '角色ID',
                                  `grant_scope` VARCHAR(512) DEFAULT NULL COMMENT '授权范围(JSON格式,用于自定义数据权限)',
                                  `effective_time` DATETIME DEFAULT NULL COMMENT '生效时间',
                                  `expire_time` DATETIME DEFAULT NULL COMMENT '失效时间',
                                  `creator` BIGINT DEFAULT NULL COMMENT '创建人',
                                  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                  `extend_json` JSON DEFAULT NULL COMMENT "扩展json字段",
                                  PRIMARY KEY (`id`),
                                  UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
                                  KEY `idx_role_id` (`role_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户角色关联表';

-- ========================================
-- 5. 角色-权限关联表
-- ========================================
CREATE TABLE `auth_role_permission` (
                                        `id` BIGINT NOT NULL  COMMENT 'ID',
                                        `role_id` BIGINT NOT NULL COMMENT '角色ID',
                                        `permission_id` BIGINT NOT NULL COMMENT '权限ID',
                                        `creator` BIGINT DEFAULT NULL COMMENT '创建人',
                                        `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
                                        `extend_json` JSON DEFAULT NULL COMMENT "扩展json字段",
                                        PRIMARY KEY (`id`),
                                        UNIQUE KEY `uk_role_permission` (`role_id`, `permission_id`),
                                        KEY `idx_permission_id` (`permission_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='角色权限关联表';





-- ========================================
-- 6. 部门/组织表(用于数据权限范围)
-- ========================================
CREATE TABLE `sys_dept` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '部门ID',
  `parent_id` BIGINT NOT NULL DEFAULT 0 COMMENT '父部门ID',
  `dept_code` VARCHAR(64) NOT NULL COMMENT '部门编码',
  `dept_name` VARCHAR(128) NOT NULL COMMENT '部门名称',
  `dept_type` VARCHAR(32) DEFAULT NULL COMMENT '部门类型:hospital-医院,department-科室',
  `leader_user_id` BIGINT DEFAULT NULL COMMENT '负责人ID',
  `phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
  `email` VARCHAR(128) DEFAULT NULL COMMENT '邮箱',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态:0-禁用,1-正常',
  `sort` INT DEFAULT 0 COMMENT '排序',
  `remark` VARCHAR(512) DEFAULT NULL COMMENT '备注',
  `creator` BIGINT DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` BIGINT DEFAULT NULL COMMENT '更新人',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_dept_code` (`dept_code`, `deleted`),
  KEY `idx_parent_id` (`parent_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='部门表';

-- ========================================
-- 7. 用户-部门关联表
-- ========================================
CREATE TABLE `sys_user_dept` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT 'ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `dept_id` BIGINT NOT NULL COMMENT '部门ID',
  `is_primary` TINYINT NOT NULL DEFAULT 1 COMMENT '是否主部门:0-否,1-是',
  `post` VARCHAR(64) DEFAULT NULL COMMENT '岗位',
  `creator` BIGINT DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_dept` (`user_id`, `dept_id`),
  KEY `idx_dept_id` (`dept_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='用户部门关联表';

-- ========================================
-- 8. 医院信息表(扩展)
-- ========================================
CREATE TABLE `sys_hospital` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '医院ID',
  `hospital_code` VARCHAR(64) NOT NULL COMMENT '医院编码',
  `hospital_name` VARCHAR(256) NOT NULL COMMENT '医院名称',
  `hospital_level` VARCHAR(32) DEFAULT NULL COMMENT '医院等级:三甲,三乙等',
  `province` VARCHAR(64) DEFAULT NULL COMMENT '省份',
  `city` VARCHAR(64) DEFAULT NULL COMMENT '城市',
  `address` VARCHAR(512) DEFAULT NULL COMMENT '详细地址',
  `contact_person` VARCHAR(64) DEFAULT NULL COMMENT '联系人',
  `contact_phone` VARCHAR(32) DEFAULT NULL COMMENT '联系电话',
  `contract_start_date` DATE DEFAULT NULL COMMENT '合作开始日期',
  `contract_end_date` DATE DEFAULT NULL COMMENT '合作结束日期',
  `api_key` VARCHAR(128) DEFAULT NULL COMMENT 'API密钥',
  `api_secret` VARCHAR(256) DEFAULT NULL COMMENT 'API密钥(加密)',
  `status` TINYINT NOT NULL DEFAULT 1 COMMENT '状态:0-禁用,1-正常',
  `remark` VARCHAR(512) DEFAULT NULL COMMENT '备注',
  `creator` BIGINT DEFAULT NULL COMMENT '创建人',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` BIGINT DEFAULT NULL COMMENT '更新人',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` TINYINT NOT NULL DEFAULT 0 COMMENT '逻辑删除',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_hospital_code` (`hospital_code`, `deleted`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='医院信息表';

-- ========================================
-- 9. 操作日志表(审计)
-- ========================================
CREATE TABLE `sys_operation_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `trace_id` VARCHAR(64) DEFAULT NULL COMMENT '链路追踪ID',
  `user_id` BIGINT DEFAULT NULL COMMENT '操作用户ID',
  `username` VARCHAR(64) DEFAULT NULL COMMENT '用户名',
  `operation` VARCHAR(128) NOT NULL COMMENT '操作描述',
  `method` VARCHAR(256) DEFAULT NULL COMMENT '方法名',
  `params` TEXT DEFAULT NULL COMMENT '请求参数',
  `result` TEXT DEFAULT NULL COMMENT '返回结果',
  `ip` VARCHAR(64) DEFAULT NULL COMMENT '操作IP',
  `location` VARCHAR(256) DEFAULT NULL COMMENT 'IP位置',
  `user_agent` VARCHAR(512) DEFAULT NULL COMMENT 'User-Agent',
  `status` TINYINT NOT NULL COMMENT '状态:0-失败,1-成功',
  `error_msg` TEXT DEFAULT NULL COMMENT '错误信息',
  `cost_time` INT DEFAULT NULL COMMENT '耗时(毫秒)',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`),
  KEY `idx_trace_id` (`trace_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='操作日志表';

-- ========================================
-- 10. 登录日志表
-- ========================================
CREATE TABLE `sys_login_log` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '日志ID',
  `user_id` BIGINT DEFAULT NULL COMMENT '用户ID',
  `username` VARCHAR(64) DEFAULT NULL COMMENT '用户名',
  `login_type` VARCHAR(32) NOT NULL COMMENT '登录类型:password,sms,wechat,hospital_sso',
  `ip` VARCHAR(64) DEFAULT NULL COMMENT '登录IP',
  `location` VARCHAR(256) DEFAULT NULL COMMENT 'IP位置',
  `browser` VARCHAR(128) DEFAULT NULL COMMENT '浏览器',
  `os` VARCHAR(128) DEFAULT NULL COMMENT '操作系统',
  `device` VARCHAR(128) DEFAULT NULL COMMENT '设备类型',
  `status` TINYINT NOT NULL COMMENT '状态:0-失败,1-成功',
  `message` VARCHAR(512) DEFAULT NULL COMMENT '提示信息',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '登录时间',
  PRIMARY KEY (`id`),
  KEY `idx_user_id` (`user_id`),
  KEY `idx_create_time` (`create_time`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='登录日志表';
```