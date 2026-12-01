-- =====================================================
-- SaaS 基础框架初始化脚本（全量）
-- MySQL 8.0+，配合 Flyway（classpath:db）执行
-- 包含：用户 / 多租户 / RBAC / 菜单 / 字典 / 通知 / AI 对话与额度
-- 测试数据 ID 为确定性 UUID，可重复执行（INSERT IGNORE）
-- =====================================================

-- =====================================================
-- 一、表结构
-- =====================================================

-- 1. 用户基本信息表
CREATE TABLE if not exists `app_user`
(
    `id` VARCHAR(20) NOT NULL COMMENT '主键ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID，NULL为平台用户',
    `username`        VARCHAR(64)      NOT NULL COMMENT '用户名',
    `password_hash`   VARCHAR(255)     NOT NULL COMMENT '密码哈希',
    `nickname`        VARCHAR(64)      NOT NULL COMMENT '用户昵称',
    `avatar_url`      VARCHAR(512)              DEFAULT NULL COMMENT '头像地址',
    `email`           VARCHAR(128)              DEFAULT NULL COMMENT '邮箱',
    `phone`           VARCHAR(20)               DEFAULT NULL COMMENT '手机号',
    `status`          TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0禁用，1正常',
    `last_login_time` DATETIME                  DEFAULT NULL COMMENT '最后登录时间',
    `is_deleted`      TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否删除：0否，1是',
    `gmt_create`      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`    DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`(64)),
    UNIQUE KEY `uk_email` (`email`(128)),
    UNIQUE KEY `uk_phone` (`phone`(20)),
    KEY `idx_user_tenant` (`tenant_id`)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='用户基本信息表';

-- 2. AI模型配置表
CREATE TABLE if not exists `ai_config`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID',
    `user_id` VARCHAR(20) NOT NULL COMMENT '所属用户ID',

    `config_code`        CHAR(32)         NOT NULL COMMENT '配置唯一编码',
    `config_name`        VARCHAR(128)     NOT NULL COMMENT '配置名称',

    `provider_code`      VARCHAR(32)      NOT NULL COMMENT '供应商编码',
    `model_type`         TINYINT UNSIGNED NOT NULL DEFAULT 1
        COMMENT '模型类型：1对话，2向量，3重排，4图片',
    `model_name`         VARCHAR(128)     NOT NULL COMMENT '模型名称',

    `base_url`           VARCHAR(512)              DEFAULT NULL COMMENT 'API地址',
    `api_key_ciphertext` VARCHAR(2048)             DEFAULT NULL COMMENT '加密后的API密钥',
    `api_key_last4`      CHAR(4)                   DEFAULT NULL COMMENT '密钥末四位，用于脱敏展示',

    `temperature`        DECIMAL(4, 2)    NOT NULL DEFAULT 0.70 COMMENT '温度参数',
    `top_p`              DECIMAL(4, 3)    NOT NULL DEFAULT 1.000 COMMENT '核采样参数',
    `max_tokens`         INT UNSIGNED              DEFAULT 2048 COMMENT '最大生成Token数',
    `timeout_seconds`    INT UNSIGNED     NOT NULL DEFAULT 60 COMMENT '请求超时时间（秒）',

    `extra_config`       JSON                      DEFAULT NULL COMMENT '供应商扩展参数',
    `remark`             VARCHAR(500)              DEFAULT NULL COMMENT '配置备注',

    `is_default`         TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否默认配置：0否，1是',
    `status`             TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0禁用，1启用',

    `is_deleted`         TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否删除：0否，1是',
    `gmt_create`         DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`       DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),

    UNIQUE KEY `uk_user_config_code`
        (`user_id`, `config_code`),

    KEY `idx_user_model_status`
        (`user_id`, `model_type`, `status`, `is_default`),

    KEY `idx_ai_config_tenant` (`tenant_id`)

) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='AI模型配置表';

-- 3. AI会话表
CREATE TABLE if not exists `ai_chat_session`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID',
    `user_id` VARCHAR(20) NOT NULL COMMENT '用户ID',
    `session_code`      CHAR(32)         NOT NULL COMMENT '会话唯一编码',

    `title`             VARCHAR(128)              DEFAULT NULL COMMENT '会话标题',
    `biz_type`          TINYINT UNSIGNED NOT NULL DEFAULT 0
        COMMENT '业务类型：0普通对话',

    `summary`           TEXT                      DEFAULT NULL COMMENT '会话摘要，用于上下文记忆',
    `checkpoint_state`  MEDIUMTEXT                DEFAULT NULL COMMENT 'AI图检查点状态（含消息历史，base64编码）',
    `last_message_time` DATETIME                  DEFAULT CURRENT_TIMESTAMP COMMENT '最后消息时间',

    `status`            TINYINT UNSIGNED NOT NULL DEFAULT 1
        COMMENT '状态：0关闭，1正常',

    `is_deleted`        TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    `gmt_create`        DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_session_code` (`user_id`, `session_code`),
    KEY `idx_user_last_message` (`user_id`, `is_deleted`, `last_message_time`),
    KEY `idx_ai_session_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='AI会话表';

-- 4. AI消息记录表
CREATE TABLE if not exists `ai_chat_message`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID',
    `session_id` VARCHAR(36) NOT NULL COMMENT '会话ID',
    `user_id` VARCHAR(20) NOT NULL COMMENT '用户ID',

    `seq_no`          BIGINT UNSIGNED  NOT NULL COMMENT '消息顺序',

    `role_type`       TINYINT UNSIGNED NOT NULL
        COMMENT '角色：1用户，2助手，3系统，4工具',

    `message_type`    TINYINT UNSIGNED NOT NULL DEFAULT 1
        COMMENT '类型：1文本，2多模态，3工具调用，4工具结果',

    `content`         LONGTEXT                  DEFAULT NULL COMMENT '消息文本内容',
    `content_json`    JSON                      DEFAULT NULL COMMENT '多模态或结构化消息内容',

    `request_id`      CHAR(32)                  DEFAULT NULL COMMENT '模型请求追踪ID',
    `model_config_id` VARCHAR(36) DEFAULT NULL COMMENT '使用的模型配置ID',
    `model_name`      VARCHAR(128)              DEFAULT NULL COMMENT '实际使用的模型名称',

    `status`          TINYINT UNSIGNED NOT NULL DEFAULT 1
        COMMENT '状态：0生成中，1完成，2失败',

    `gmt_create`      DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_session_seq` (`session_id`, `seq_no`),
    KEY `idx_user_session` (`user_id`, `session_id`),
    KEY `idx_request_id` (`request_id`),
    KEY `idx_ai_message_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='AI消息记录表';

-- 5. AI模型调用记录表
CREATE TABLE if not exists `ai_usage_log`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID',

    `user_id` VARCHAR(20) NOT NULL COMMENT '用户ID',
    `session_id` VARCHAR(36) DEFAULT NULL COMMENT '会话ID',
    `message_id` VARCHAR(36) DEFAULT NULL COMMENT '关联消息ID',
    `config_id` VARCHAR(36) DEFAULT NULL COMMENT '模型配置ID',

    `request_id`        CHAR(32)         NOT NULL COMMENT '模型调用追踪ID',

    `provider_code`     VARCHAR(32)      NOT NULL COMMENT '供应商编码',
    `model_name`        VARCHAR(128)     NOT NULL COMMENT '模型名称',

    `call_type`         TINYINT UNSIGNED NOT NULL DEFAULT 1
        COMMENT '调用类型：1对话，2向量，3重排，4图片',

    `prompt_tokens`     BIGINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '输入Token数',
    `completion_tokens` BIGINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '输出Token数',
    `total_tokens`      BIGINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '总Token数',

    `latency_ms`        BIGINT UNSIGNED           DEFAULT NULL COMMENT '调用耗时（毫秒）',

    `status`            TINYINT UNSIGNED NOT NULL DEFAULT 1
        COMMENT '调用状态：0失败，1成功',

    `error_code`        VARCHAR(64)               DEFAULT NULL COMMENT '错误编码',
    `error_message`     VARCHAR(1000)             DEFAULT NULL COMMENT '错误信息',

    `gmt_create`        DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '调用时间',

    PRIMARY KEY (`id`),
    KEY `idx_user_create` (`user_id`, `gmt_create`),
    KEY `idx_session` (`session_id`),
    KEY `idx_request_id` (`request_id`),
    KEY `idx_config_create` (`config_id`, `gmt_create`),
    KEY `idx_ai_usage_tenant` (`tenant_id`, `gmt_create`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='AI模型调用记录表';

-- 6. 系统菜单配置表（若依式：M目录 C页面 F按钮）
CREATE TABLE if not exists `app_menu`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `parent_id` VARCHAR(36) DEFAULT NULL COMMENT '父菜单ID，NULL为顶级',
    `name`         VARCHAR(64)     NOT NULL COMMENT '菜单标题',
    `path`         VARCHAR(128)    NOT NULL COMMENT '路由路径（相对布局）',
    `icon`         VARCHAR(64)     NOT NULL DEFAULT 'Document' COMMENT 'Element Plus 图标名',
    `menu_type`    CHAR(1)         NOT NULL DEFAULT 'C' COMMENT '菜单类型：M目录 C页面 F按钮',
    `perms`        VARCHAR(128)    NULL COMMENT '权限标识，如 system:user:remove',
    `component`    VARCHAR(128)    NOT NULL COMMENT '页面组件路径，相对 src（如 views/Dashboard/index.vue）',
    `route_meta`   VARCHAR(255)    DEFAULT NULL COMMENT '路由元信息 JSON，如 {"readonly":true}',
    `sort_no`      INT             NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    `visible`      TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '是否显示：0隐藏，1显示',
    `status`       TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `gmt_create`   DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    KEY `idx_menu_parent` (`parent_id`),
    KEY `idx_menu_sort` (`sort_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='系统菜单配置表';

-- 7. 系统字典类型表
CREATE TABLE if not exists `sys_dict_type`
(
    `id`          VARCHAR(36)  NOT NULL COMMENT '主键ID',
    `dict_name`   VARCHAR(64)  NOT NULL COMMENT '字典名称，如 用户状态',
    `dict_type`   VARCHAR(64)  NOT NULL COMMENT '字典类型标识，如 USER_STATUS',
    `sort_no`     INT          NOT NULL DEFAULT 0 COMMENT '排序号',
    `status`      TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `remark`      VARCHAR(255)          DEFAULT NULL COMMENT '备注',
    `gmt_create`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dict_type_name` (`dict_name`),
    UNIQUE KEY `uk_dict_type_code` (`dict_type`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='系统字典类型表';

-- 8. 系统字典表
CREATE TABLE if not exists `sys_dict`
(
    `id`          VARCHAR(36)  NOT NULL COMMENT '主键ID',
    `dict_type`   VARCHAR(64)  NOT NULL COMMENT '字典类型，如 USER_STATUS',
    `dict_code`   VARCHAR(64)  NOT NULL COMMENT '类型内编码',
    `dict_label`  VARCHAR(128) NOT NULL COMMENT '展示文案',
    `dict_value`  VARCHAR(128) NOT NULL COMMENT '业务值',
    `tag_type`    VARCHAR(32)           DEFAULT 'info' COMMENT 'Element Plus 标签类型',
    `sort_no`     INT          NOT NULL DEFAULT 0 COMMENT '排序号',
    `status`      TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `gmt_create`  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_dict_type_code` (`dict_type`, `dict_code`),
    KEY `idx_dict_type_status` (`dict_type`, `status`, `sort_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='系统字典表';

-- 9. 租户信息表
CREATE TABLE if not exists `sys_tenant`
(
    `id`             VARCHAR(36)      NOT NULL COMMENT '主键ID',
    `tenant_name`    VARCHAR(64)      NOT NULL COMMENT '租户名称',
    `tenant_code`    VARCHAR(32)      NOT NULL COMMENT '租户编码',
    `contact_person` VARCHAR(64)               DEFAULT NULL COMMENT '联系人',
    `contact_phone`  VARCHAR(20)               DEFAULT NULL COMMENT '联系电话',
    `invite_code`    VARCHAR(32)      NULL COMMENT '注册邀请码（全局唯一）',
    `status`         TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `remark`         VARCHAR(255)              DEFAULT NULL COMMENT '备注',
    `is_deleted`     TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否删除：0否，1是',
    `gmt_create`     DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`   DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_code` (`tenant_code`),
    UNIQUE KEY `uk_tenant_invite_code` (`invite_code`),
    KEY `idx_tenant_name` (`tenant_name`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='租户信息表';

-- 10. 角色信息表
CREATE TABLE if not exists `sys_role`
(
    `id`           VARCHAR(36)      NOT NULL COMMENT '主键ID',
    `tenant_id`    VARCHAR(36)               DEFAULT NULL COMMENT '所属租户ID，NULL为平台级角色',
    `role_name`    VARCHAR(64)      NOT NULL COMMENT '角色名称',
    `role_code`    VARCHAR(64)      NOT NULL COMMENT '角色编码，如 SUPER_ADMIN',
    `sort_no`      INT              NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    `status`       TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `remark`       VARCHAR(255)              DEFAULT NULL COMMENT '备注',
    `is_deleted`   TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否删除：0否，1是',
    `gmt_create`   DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_code` (`tenant_id`, `role_code`),
    KEY `idx_role_tenant` (`tenant_id`, `status`, `sort_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='角色信息表';

-- 11. 用户角色绑定表
CREATE TABLE if not exists `sys_user_role`
(
    `id`         VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id`  VARCHAR(36)          DEFAULT NULL COMMENT '所属租户ID',
    `user_id`    VARCHAR(20) NOT NULL COMMENT '用户ID',
    `role_id`    VARCHAR(36) NOT NULL COMMENT '角色ID',
    `gmt_create` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '绑定时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_role` (`user_id`, `role_id`),
    KEY `idx_user_role_role` (`role_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='用户角色绑定表';

-- 12. 角色菜单授权表
CREATE TABLE if not exists `sys_role_menu`
(
    `id`         VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id`  VARCHAR(36)          DEFAULT NULL COMMENT '所属租户ID',
    `role_id`    VARCHAR(36) NOT NULL COMMENT '角色ID',
    `menu_id`    VARCHAR(36) NOT NULL COMMENT '菜单ID',
    `gmt_create` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_menu` (`role_id`, `menu_id`),
    KEY `idx_role_menu_menu` (`menu_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='角色菜单授权表';

-- 13. 站内通知表
CREATE TABLE if not exists `sys_notification`
(
    `id`          VARCHAR(36)      NOT NULL COMMENT '主键ID',
    `tenant_id`   VARCHAR(36)               DEFAULT NULL COMMENT '所属租户ID',
    `user_id`     VARCHAR(20)      NOT NULL COMMENT '接收用户ID',
    `title`       VARCHAR(128)     NOT NULL COMMENT '通知标题',
    `content`     VARCHAR(2000)             DEFAULT NULL COMMENT '通知内容',
    `notify_type` VARCHAR(32)      NOT NULL DEFAULT 'INFO' COMMENT '通知类型：INFO/SUCCESS/WARNING',
    `biz_type`    VARCHAR(32)               DEFAULT NULL COMMENT '业务类型：USER/SYSTEM',
    `biz_id`      VARCHAR(36)               DEFAULT NULL COMMENT '业务记录ID',
    `read_flag`   TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否已读：0未读，1已读',
    `read_time`   DATETIME                  DEFAULT NULL COMMENT '已读时间',
    `gmt_create`  DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '通知时间',

    PRIMARY KEY (`id`),
    KEY `idx_notification_user` (`user_id`, `read_flag`, `gmt_create`),
    KEY `idx_notification_tenant` (`tenant_id`, `gmt_create`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='站内通知表';

-- 14. 用户Token额度表
CREATE TABLE IF NOT EXISTS `user_token_quota`
(
    `id`             VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id`      VARCHAR(36)  DEFAULT NULL COMMENT '所属租户ID，NULL为平台用户',
    `user_id`        VARCHAR(36) NOT NULL COMMENT '用户ID',
    `total_quota`    BIGINT      NOT NULL DEFAULT 0 COMMENT '总额度（token）',
    `available_quota` BIGINT     NOT NULL DEFAULT 0 COMMENT '可用额度（token）',
    `gmt_create`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`   DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_quota_user` (`user_id`),
    KEY `idx_quota_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='用户Token额度表';

-- 15. 用户Token额度调整流水表
CREATE TABLE IF NOT EXISTS `user_token_quota_log`
(
    `id`             VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id`      VARCHAR(36)  DEFAULT NULL COMMENT '所属租户ID',
    `quota_id`       VARCHAR(36) NOT NULL COMMENT '额度记录ID',
    `user_id`        VARCHAR(36) NOT NULL COMMENT '被调整用户ID',
    `change_type`    TINYINT     NOT NULL COMMENT '变动类型：1增加，2扣减，3初始化',
    `change_amount`  BIGINT      NOT NULL COMMENT '变动额度（正数）',
    `before_total`   BIGINT      NOT NULL COMMENT '变动前总额度',
    `after_total`    BIGINT      NOT NULL COMMENT '变动后总额度',
    `before_available` BIGINT    NOT NULL COMMENT '变动前可用额度',
    `after_available`  BIGINT    NOT NULL COMMENT '变动后可用额度',
    `operator_id`    VARCHAR(36)  DEFAULT NULL COMMENT '操作人ID',
    `operator_name`  VARCHAR(64)  DEFAULT NULL COMMENT '操作人名称',
    `remark`         VARCHAR(255) DEFAULT NULL COMMENT '备注',
    `gmt_create`     DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (`id`),
    KEY `idx_quota_log_quota` (`quota_id`, `gmt_create`),
    KEY `idx_quota_log_user` (`user_id`, `gmt_create`),
    KEY `idx_quota_log_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='用户Token额度调整流水表';

-- 15. AI 工具配置表（全局定义，超管维护）
CREATE TABLE if not exists `sys_tool`
(
    `id`           VARCHAR(36)      NOT NULL COMMENT '主键ID',
    `code`         VARCHAR(64)      NOT NULL COMMENT '工具编码，全局唯一',
    `name`         VARCHAR(64)      NOT NULL COMMENT '工具名称',
    `description`  VARCHAR(500)     DEFAULT NULL COMMENT '工具描述，供 AI 选择工具时参考',
    `tool_type`    VARCHAR(32)      NOT NULL DEFAULT 'http' COMMENT '工具类型：builtin内置，http接口，mcp服务',
    `endpoint`     VARCHAR(512)     DEFAULT NULL COMMENT '调用端点：http 完整URL，mcp 服务地址',
    `config_json`  JSON             DEFAULT NULL COMMENT '扩展配置 JSON：参数 Schema、鉴权信息等',
    `sort_no`      INT              NOT NULL DEFAULT 0 COMMENT '排序号，越小越靠前',
    `status`       TINYINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '状态：0停用，1启用',
    `require_confirm` TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否二次确认：0否，1是',
    `gmt_create`   DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified` DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tool_code` (`code`),
    KEY `idx_tool_sort` (`sort_no`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='AI 工具配置表';

-- 16. 租户工具分配表（超管把工具分配给租户）
CREATE TABLE if not exists `sys_tenant_tool`
(
    `id`         VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id`  VARCHAR(36) NOT NULL COMMENT '租户ID',
    `tool_id`    VARCHAR(36) NOT NULL COMMENT '工具ID',
    `gmt_create` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '分配时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_tenant_tool` (`tenant_id`, `tool_id`),
    KEY `idx_tenant_tool_tool` (`tool_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='租户工具分配表';

-- 17. 角色工具授权表（租户管理员把权限内工具分配给角色）
CREATE TABLE if not exists `sys_role_tool`
(
    `id`         VARCHAR(36) NOT NULL COMMENT '主键ID',
    `tenant_id`  VARCHAR(36) DEFAULT NULL COMMENT '所属租户ID',
    `role_id`    VARCHAR(36) NOT NULL COMMENT '角色ID',
    `tool_id`    VARCHAR(36) NOT NULL COMMENT '工具ID',
    `gmt_create` DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '授权时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_role_tool` (`role_id`, `tool_id`),
    KEY `idx_role_tool_tool` (`tool_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='角色工具授权表';

-- =====================================================
-- 二、初始化数据
-- =====================================================

START TRANSACTION;

-- 1. 默认租户
INSERT IGNORE INTO sys_tenant (id, tenant_name, tenant_code, invite_code, status, remark)
VALUES ('00000000-0000-0000-0000-000000000001', '默认租户', 'default', 'DEFAULT-INVITE', 1, '系统内置租户，存量数据归属');

-- 2. 测试用户
INSERT IGNORE INTO app_user
(id, username, password_hash, nickname, avatar_url, email, phone, status)
VALUES
('13312272853823524976', 'admin', '$2a$10$9vlpYwIqMPmI4wCYRbNyteHMKmVminfW3cHEs1YPnxopqSfuBay3O', '管理员', 'https://example.com/avatar/admin.png', 'admin@test.com', '13800000001', 1),
       ('16651303023971821024', 'zhangsan', '$2a$10$9vlpYwIqMPmI4wCYRbNyteHMKmVminfW3cHEs1YPnxopqSfuBay3O', '张三', 'https://example.com/avatar/zhangsan.png', 'zhangsan@test.com', '13800000002', 1),
       ('2985317393036144099', 'lisi', '$2a$10$9vlpYwIqMPmI4wCYRbNyteHMKmVminfW3cHEs1YPnxopqSfuBay3O', '李四', 'https://example.com/avatar/lisi.png', 'lisi@test.com', '13800000003', 1);

-- 3. 内置角色：超管 / 普通用户 / 租户管理员
-- 新租户内置角色由 SysTenantService 创建时按种子角色复制生成
INSERT IGNORE INTO sys_role (id, tenant_id, role_name, role_code, sort_no, status, remark)
VALUES ('10000000-0000-0000-0000-000000000001', NULL, '超级管理员', 'SUPER_ADMIN', 1, 1, '平台超管内置角色，拥有全部权限，不可删除'),
       ('10000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001', '普通用户', 'USER', 10, 1, '默认租户内置角色：业务功能可用，系统管理不可见'),
       ('10000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000001', '租户管理员', 'TENANT_ADMIN', 5, 1, '租户内置角色：本租户用户与角色管理');

-- 4. 用户绑定：admin → 超管，zhangsan/lisi → 普通用户
INSERT IGNORE INTO sys_user_role (id, tenant_id, user_id, role_id)
VALUES ('20000000-0000-0000-0000-000000000001', NULL, '13312272853823524976', '10000000-0000-0000-0000-000000000001'),
       ('20000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001', '16651303023971821024', '10000000-0000-0000-0000-000000000002'),
       ('20000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000001', '2985317393036144099', '10000000-0000-0000-0000-000000000002');

-- 5. 菜单（M目录 C页面 F按钮；隐藏项 visible=0 注册为新增/编辑/详情路由）
-- 顶级菜单
INSERT IGNORE INTO app_menu (id, parent_id, name, path, icon, menu_type, perms, component, route_meta, sort_no, visible, status)
VALUES
       ('9b86518a-1848-5835-8a29-9af1878bcc64', NULL, '首页', 'dashboard', 'House', 'C', NULL, 'views/Dashboard/index.vue', NULL, 10, 1, 1),
       ('0a1b2c3d-4e5f-4a6b-8c7d-90e1f2a3b4c5', NULL, '通知中心', 'notification', 'Bell', 'C', NULL, 'views/Notification/index.vue', NULL, 40, 1, 1),
       ('6e7125da-1735-55f1-aefc-6e80ef486e31', NULL, 'AG-UI 对话', 'chat', 'ChatDotRound', 'C', NULL, 'views/Chat/index.vue', NULL, 50, 1, 1),
       ('c3b9b0c4-d668-5da0-a075-8437c0a042bb', NULL, '系统管理', 'system', 'Setting', 'M', NULL, 'views/System/index.vue', NULL, 55, 1, 1);

-- 系统管理子菜单（目录与页面）
INSERT IGNORE INTO app_menu (id, parent_id, name, path, icon, menu_type, perms, component, route_meta, sort_no, visible, status)
VALUES
       ('63028b94-4d38-5902-848e-f78dc36d3751', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', 'AI 模型配置', 'aiConfig', 'Setting', 'M', NULL, 'views/System/AiConfig/index.vue', NULL, 60, 1, 1),
       ('e8a1f0d2-5b6c-4d7e-9a2f-31c8b4d5e6f7', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '租户管理', 'tenant', 'OfficeBuilding', 'M', NULL, 'views/System/Tenant/index.vue', NULL, 65, 1, 1),
       ('459cd495-c7b5-5b4a-a76e-3fb9c9de1cba', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '用户管理', 'user', 'User', 'M', NULL, 'views/System/User/index.vue', NULL, 70, 1, 1),
       ('2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a20', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '额度管理', 'quota', 'Coin', 'M', NULL, NULL, NULL, 72, 1, 1),
       ('f4a2b3c4-5d6e-4f70-8a91-22b3c4d5e6f8', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '角色管理', 'role', 'UserFilled', 'M', NULL, 'views/System/Role/index.vue', NULL, 75, 1, 1),
       ('75ef4d58-b701-5f59-8994-e5317b0fd0c1', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '菜单管理', 'menu', 'Connection', 'M', NULL, 'views/System/MenuManagement/index.vue', NULL, 80, 1, 1),
       ('a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '租户设置', 'tenantSetting', 'Setting', 'C', NULL, 'views/System/TenantSetting/index.vue', NULL, 85, 1, 1),
       ('d1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '字典管理', 'dict', 'Collection', 'M', NULL, 'views/System/Dict/index.vue', NULL, 90, 1, 1),
       ('2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a21', '2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a20', '人员额度管理', 'user', 'Wallet', 'C', 'system:quota:list', 'views/System/Quota/index.vue', NULL, 73, 1, 1);

-- 工具管理：页面 + 隐藏表单路由 + 操作按钮（超管专属，不授权给租户管理员）
INSERT IGNORE INTO app_menu (id, parent_id, name, path, icon, menu_type, perms, component, route_meta, sort_no, visible, status)
VALUES
       ('7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d401', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb', '工具管理', 'tool', 'Tools', 'M', NULL, 'views/System/Tool/index.vue', NULL, 84, 1, 1),
       ('7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d402', '7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d401', '新增工具', 'new', 'Document', 'C', 'system:tool:create', 'views/System/Tool/Form/index.vue', NULL, 85, 0, 1),
       ('7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d403', '7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d401', '编辑工具', ':id/edit', 'Document', 'C', 'system:tool:edit', 'views/System/Tool/Form/index.vue', NULL, 86, 0, 1),
       ('7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d404', '7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d401', '工具详情', ':id/view', 'Document', 'C', NULL, 'views/System/Tool/Form/index.vue', '{"readonly":true}', 87, 0, 1),
       ('7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d405', '7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d401', '删除工具按钮', 'btn-remove', NULL, 'F', 'system:tool:remove', NULL, NULL, 88, 0, 1),
       ('7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d406', '7c1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d401', '工具分配按钮', 'btn-assign', NULL, 'F', 'system:tool:assign', NULL, NULL, 89, 0, 1);

-- 隐藏表单路由：新增 / 编辑 / 查看，详情页用 route_meta 标记 readonly
INSERT IGNORE INTO app_menu (id, parent_id, name, path, icon, menu_type, perms, component, route_meta, sort_no, visible, status)
VALUES
       ('44cc9efa-f3e7-5260-9533-6fbfb5c8655d', '63028b94-4d38-5902-848e-f78dc36d3751', '新增 AI 模型配置', 'new', 'Document', 'C', 'system:aiConfig:create', 'views/System/AiConfig/Form/index.vue', NULL, 61, 0, 1),
       ('28becdcc-ec79-588f-9a68-b2f4ce368e53', '63028b94-4d38-5902-848e-f78dc36d3751', '编辑 AI 模型配置', ':id/edit', 'Document', 'C', 'system:aiConfig:edit', 'views/System/AiConfig/Form/index.vue', NULL, 62, 0, 1),
       ('263016c9-ed85-5e3f-9607-0574cce6a715', '63028b94-4d38-5902-848e-f78dc36d3751', '配置详情', ':id/view', 'Document', 'C', NULL, 'views/System/AiConfig/Form/index.vue', '{"readonly":true}', 63, 0, 1),
       ('a484eadb-e9ac-55c9-8019-ffb38198000a', '459cd495-c7b5-5b4a-a76e-3fb9c9de1cba', '新增用户', 'new', 'Document', 'C', 'system:user:create', 'views/System/User/Form/index.vue', NULL, 71, 0, 1),
       ('82e2aeec-29c6-5b75-a6c6-32cf79ab2282', '459cd495-c7b5-5b4a-a76e-3fb9c9de1cba', '编辑用户', ':id/edit', 'Document', 'C', 'system:user:edit', 'views/System/User/Form/index.vue', NULL, 72, 0, 1),
       ('a182c57b-406e-5361-8a9d-6c5d00c1a10f', '459cd495-c7b5-5b4a-a76e-3fb9c9de1cba', '用户详情', ':id/view', 'Document', 'C', NULL, 'views/System/User/Form/index.vue', '{"readonly":true}', 73, 0, 1),
       ('a5b6c7d8-9e0f-4a81-9b02-33c4d5e6f7a9', 'f4a2b3c4-5d6e-4f70-8a91-22b3c4d5e6f8', '新增角色', 'new', 'Document', 'C', 'system:role:create', 'views/System/Role/Form/index.vue', NULL, 76, 0, 1),
       ('b6c7d8e9-0f1a-4b92-8c13-44d5e6f7a8b0', 'f4a2b3c4-5d6e-4f70-8a91-22b3c4d5e6f8', '编辑角色', ':id/edit', 'Document', 'C', 'system:role:edit', 'views/System/Role/Form/index.vue', NULL, 77, 0, 1),
       ('c7d8e9f0-1a2b-4c03-9d24-55e6f7a8b9c1', 'f4a2b3c4-5d6e-4f70-8a91-22b3c4d5e6f8', '角色详情', ':id/view', 'Document', 'C', NULL, 'views/System/Role/Form/index.vue', '{"readonly":true}', 78, 0, 1),
       ('c0f4c295-3ec0-52cc-8f8b-ee38c1cf5879', '75ef4d58-b701-5f59-8994-e5317b0fd0c1', '新增菜单', 'new', 'Document', 'C', 'system:menu:create', 'views/System/MenuManagement/Form/index.vue', NULL, 81, 0, 1),
       ('e539a918-95bb-5344-9ebb-b4c52a148916', '75ef4d58-b701-5f59-8994-e5317b0fd0c1', '编辑菜单', ':id/edit', 'Document', 'C', 'system:menu:edit', 'views/System/MenuManagement/Form/index.vue', NULL, 82, 0, 1),
       ('1fffd514-83a2-55ea-b928-7bf364894c00', '75ef4d58-b701-5f59-8994-e5317b0fd0c1', '菜单详情', ':id/view', 'Document', 'C', NULL, 'views/System/MenuManagement/Form/index.vue', '{"readonly":true}', 83, 0, 1),
       ('b7d2e3a4-8c15-4f69-92ab-53d1c0e7f8a2', 'e8a1f0d2-5b6c-4d7e-9a2f-31c8b4d5e6f7', '新增租户', 'new', 'Document', 'C', 'system:tenant:create', 'views/System/Tenant/Form/index.vue', NULL, 66, 0, 1),
       ('c9e4f5b6-2d37-4a18-8b3f-64e2d1a9c0b5', 'e8a1f0d2-5b6c-4d7e-9a2f-31c8b4d5e6f7', '编辑租户', ':id/edit', 'Document', 'C', 'system:tenant:edit', 'views/System/Tenant/Form/index.vue', NULL, 67, 0, 1),
       ('d1f5a6c7-3e48-4b29-9c40-75f3e2b0d1c6', 'e8a1f0d2-5b6c-4d7e-9a2f-31c8b4d5e6f7', '租户详情', ':id/view', 'Document', 'C', NULL, 'views/System/Tenant/Form/index.vue', '{"readonly":true}', 68, 0, 1),
       ('58e8c02f-fcf6-5104-bfe6-aa89e53fb9a4', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '新增字典项', 'new', 'Document', 'C', 'system:dict:create', 'views/System/Dict/Form/index.vue', NULL, 91, 0, 1),
       ('00da60f3-50d0-5565-a909-e95e07291b97', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '编辑字典项', ':id/edit', 'Document', 'C', 'system:dict:edit', 'views/System/Dict/Form/index.vue', NULL, 92, 0, 1),
       ('92624fc0-c886-5f33-b9a8-2160573c0dd2', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '字典详情', ':id/view', 'Document', 'C', NULL, 'views/System/Dict/Form/index.vue', '{"readonly":true}', 93, 0, 1),
       ('4ff9374c-8b3f-5ebc-85b8-7147a2f215bd', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '新增字典类型', 'type/new', 'Document', 'C', 'system:dict:create', 'views/System/Dict/TypeForm/index.vue', NULL, 94, 0, 1),
       ('621ac5cd-3cae-54c0-a0fa-fc8545c90a68', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '编辑字典类型', 'type/:id/edit', 'Document', 'C', 'system:dict:edit', 'views/System/Dict/TypeForm/index.vue', NULL, 95, 0, 1),
       ('babf76c8-1e83-513a-b71f-ae4024cb4ce4', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '字典类型详情', 'type/:id/view', 'Document', 'C', NULL, 'views/System/Dict/TypeForm/index.vue', '{"readonly":true}', 96, 0, 1),
       ('e2edaa01-870e-549a-a14d-b9c661767e40', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '字典数据', 'data', 'Document', 'C', NULL, 'views/System/Dict/Data/index.vue', NULL, 97, 0, 1);

-- 页面内操作按钮：F 型菜单，无路由无组件，仅承载 perms 参与授权
INSERT IGNORE INTO app_menu (id, parent_id, name, path, icon, menu_type, perms, component, route_meta, sort_no, visible, status)
VALUES
       ('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e1', '459cd495-c7b5-5b4a-a76e-3fb9c9de1cba', '删除用户按钮', 'btn-remove', NULL, 'F', 'system:user:remove', NULL, NULL, 74, 0, 1),
       ('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e2', '63028b94-4d38-5902-848e-f78dc36d3751', '删除AI配置按钮', 'btn-remove', NULL, 'F', 'system:aiConfig:remove', NULL, NULL, 64, 0, 1),
       ('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e3', 'd1c9f6a2-7b45-4f8e-9a31-6c2d5e8f0b13', '删除字典按钮', 'btn-remove', NULL, 'F', 'system:dict:remove', NULL, NULL, 98, 0, 1),
       ('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e4', '75ef4d58-b701-5f59-8994-e5317b0fd0c1', '删除菜单按钮', 'btn-remove', NULL, 'F', 'system:menu:remove', NULL, NULL, 84, 0, 1),
       ('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e6', 'e8a1f0d2-5b6c-4d7e-9a2f-31c8b4d5e6f7', '删除租户按钮', 'btn-remove', NULL, 'F', 'system:tenant:remove', NULL, NULL, 69, 0, 1),
       ('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e7', 'f4a2b3c4-5d6e-4f70-8a91-22b3c4d5e6f8', '删除角色按钮', 'btn-remove', NULL, 'F', 'system:role:remove', NULL, NULL, 79, 0, 1),
       ('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e8', 'f4a2b3c4-5d6e-4f70-8a91-22b3c4d5e6f8', '角色授权按钮', 'btn-grant', NULL, 'F', 'system:role:grant', NULL, NULL, 80, 0, 1),
       ('a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5e', 'a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d', '设置邀请码按钮', 'btn-invite', NULL, 'F', 'system:tenant:invite', NULL, NULL, 86, 0, 1),
       ('2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a22', '2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a21', '调整额度按钮', 'btn-adjust', NULL, 'F', 'system:quota:adjust', NULL, NULL, 74, 0, 1);

-- 6. 角色菜单授权
-- 普通用户：首页/对话/通知中心（通知是个人数据，全员可见自己的）
-- 超管角色不落 role_menu：代码层 SUPER_ADMIN 直接放行全部菜单
INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES
       ('30000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '9b86518a-1848-5835-8a29-9af1878bcc64'),
       ('30000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '6e7125da-1735-55f1-aefc-6e80ef486e31'),
       ('30000000-0000-0000-0000-000000000010', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '0a1b2c3d-4e5f-4a6b-8c7d-90e1f2a3b4c5');

-- 租户管理员：业务菜单 + 用户/角色管理 + 租户设置 + 额度（不含平台级租户/菜单/字典/AI 配置）
INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES
       -- 业务与通用
       ('40000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '9b86518a-1848-5835-8a29-9af1878bcc64'),
       ('40000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '6e7125da-1735-55f1-aefc-6e80ef486e31'),
       ('40000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '0a1b2c3d-4e5f-4a6b-8c7d-90e1f2a3b4c5'),
       -- 系统管理（父）+ 用户管理
       ('40000000-0000-0000-0000-00000000000b', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'c3b9b0c4-d668-5da0-a075-8437c0a042bb'),
       ('40000000-0000-0000-0000-00000000000c', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '459cd495-c7b5-5b4a-a76e-3fb9c9de1cba'),
       ('40000000-0000-0000-0000-00000000000d', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'a484eadb-e9ac-55c9-8019-ffb38198000a'),
       ('40000000-0000-0000-0000-00000000000e', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '82e2aeec-29c6-5b75-a6c6-32cf79ab2282'),
       ('40000000-0000-0000-0000-00000000000f', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'a182c57b-406e-5361-8a9d-6c5d00c1a10f'),
       ('40000000-0000-0000-0000-000000000010', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e1'),
       -- 角色管理（含新增/编辑/删除/授权）
       ('40000000-0000-0000-0000-000000000011', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'f4a2b3c4-5d6e-4f70-8a91-22b3c4d5e6f8'),
       ('40000000-0000-0000-0000-000000000012', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'a5b6c7d8-9e0f-4a81-9b02-33c4d5e6f7a9'),
       ('40000000-0000-0000-0000-000000000013', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'b6c7d8e9-0f1a-4b92-8c13-44d5e6f7a8b0'),
       ('40000000-0000-0000-0000-000000000014', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'c7d8e9f0-1a2b-4c03-9d24-55e6f7a8b9c1'),
       ('40000000-0000-0000-0000-000000000015', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e7'),
       ('40000000-0000-0000-0000-000000000016', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e8'),
       -- 租户设置（邀请码）
       ('40000000-0000-0000-0000-000000000017', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5d'),
       ('40000000-0000-0000-0000-000000000018', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'a1b2c3d4-5e6f-4a7b-8c9d-0e1f2a3b4c5e'),
       -- 额度管理
       ('50000000-0000-0000-0000-000000000001', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a20'),
       ('50000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a21'),
       ('50000000-0000-0000-0000-000000000003', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '2f7a9c10-3b4d-4e5f-8a6b-7c8d9e0f1a22');

-- 7. 系统字典
INSERT IGNORE INTO sys_dict_type (id, dict_name, dict_type, sort_no, status)
VALUES
('0c0b6254-c60d-5386-977e-ef25ea29ffd1', '用户状态', 'USER_STATUS', 10, 1),
('9febfc70-b196-5d77-98c7-c6befc323a4c', '通用状态', 'COMMON_STATUS', 20, 1),
('c0f83783-5824-5073-b5f8-82ca8010eb95', '是否', 'YES_NO', 30, 1),
('6427933d-d27c-5ee7-bbb3-c9675dc60c45', '菜单可见性', 'MENU_VISIBLE', 40, 1),
('339ad794-d75d-51d5-a84f-5f1f7e6fe080', 'AI 模型类型', 'AI_MODEL_TYPE', 70, 1);

INSERT IGNORE INTO sys_dict (id, dict_type, dict_code, dict_label, dict_value, tag_type, sort_no, status)
VALUES
('dict-user-status-1', 'USER_STATUS', '1', '正常', '1', 'success', 10, 1),
('dict-user-status-0', 'USER_STATUS', '0', '禁用', '0', 'danger', 20, 1),
('dict-common-status-1', 'COMMON_STATUS', '1', '正常', '1', 'success', 10, 1),
('dict-common-status-0', 'COMMON_STATUS', '0', '停用', '0', 'danger', 20, 1),
('dict-yes-no-1', 'YES_NO', '1', '是', '1', 'success', 10, 1),
('dict-yes-no-0', 'YES_NO', '0', '否', '0', 'info', 20, 1),
('dict-menu-visible-1', 'MENU_VISIBLE', '1', '显示', '1', 'success', 10, 1),
('dict-menu-visible-0', 'MENU_VISIBLE', '0', '隐藏', '0', 'info', 20, 1),
('dict-ai-model-type-1', 'AI_MODEL_TYPE', '1', '对话', '1', 'info', 10, 1),
('dict-ai-model-type-2', 'AI_MODEL_TYPE', '2', '向量', '2', 'info', 20, 1),
('dict-ai-model-type-3', 'AI_MODEL_TYPE', '3', '重排', '3', 'info', 30, 1),
('dict-ai-model-type-4', 'AI_MODEL_TYPE', '4', '图片', '4', 'info', 40, 1);

-- 8. AI 测试数据
INSERT IGNORE INTO ai_config
(id, user_id, config_code, config_name, provider_code,
 model_type, model_name, base_url,
 api_key_ciphertext, api_key_last4,
 temperature, top_p, max_tokens, timeout_seconds,
 extra_config, remark, is_default, status)
VALUES
('f88bfefd-1aad-5873-8913-f11c9ffb7453', '16651303023971821024', 'TEST_CHAT_001', 'DeepSeek对话配置', 'deepseek', 1, 'deepseek-chat', 'https://api.deepseek.com', 'TEST_ENCRYPTED_KEY_001', '1234', 0.70, 1.000, 4096, 60, '{
          "stream": true
        }', '测试对话配置', 1, 1),
       ('c6e4c48a-da59-5d7c-a243-c34d53f63462', '16651303023971821024', 'TEST_EMBED_001', 'Embedding配置', 'openai', 2, 'text-embedding-3-small', 'https://api.openai.com/v1', 'TEST_ENCRYPTED_KEY_002', '5678', 0.00, 1.000, 2048, 60, '{
          "dimensions": 1536
        }', '测试向量模型', 1, 1),
       ('b1e652e1-3e20-521a-8cb9-c949ed754603', '16651303023971821024', 'TEST_RERANK_001', '重排模型配置', 'siliconflow', 3, 'BAAI/bge-reranker-v2-m3', 'https://api.siliconflow.cn/v1', 'TEST_ENCRYPTED_KEY_003', '9012', 0.00, 1.000, 2048, 60, NULL, '测试重排模型', 1, 1),
       ('2b61dad8-5e28-55dd-9583-4c303eeb94fb', '2985317393036144099', 'TEST_CHAT_002', '通义千问配置', 'dashscope', 1, 'qwen-plus', 'https://dashscope.aliyuncs.com/compatible-mode/v1', 'TEST_ENCRYPTED_KEY_004', '3456', 0.80, 0.900, 4096, 60, '{
          "enable_thinking": false
        }', '测试Qwen配置', 1, 1),
       ('1b4b1810-79e1-5974-ad87-9d761ca2be12', '2985317393036144099', 'TEST_CHAT_003', '备用对话配置', 'deepseek', 1, 'deepseek-reasoner', 'https://api.deepseek.com', 'TEST_ENCRYPTED_KEY_005', '7890', 0.70, 1.000, 8192, 120, NULL, '备用模型', 0, 1),
       ('ed735ca7-6aab-5446-ba37-05f1b62ef399', '2985317393036144099', 'TEST_IMAGE_001', '图片模型配置', 'openai', 4, 'dall-e-3', 'https://api.openai.com/v1', 'TEST_ENCRYPTED_KEY_006', '1122', 0.70, 1.000, 2048, 120, '{
          "quality": "standard"
        }', '测试图片模型', 1, 1);

INSERT IGNORE INTO ai_chat_session
(id, user_id, session_code, title, biz_type, summary,
 last_message_time, status)
VALUES
('2aa87f45-6146-5256-89a1-5ab3a6c22057', '2985317393036144099', 'SESSION_TEST_004', '日常AI聊天', 0, '普通聊天测试会话。', NOW(), 1);

INSERT IGNORE INTO ai_chat_message
(id, session_id, user_id, seq_no, role_type,
 message_type, content, content_json,
 request_id, model_config_id, model_name, status)
VALUES
('702234ae-2f41-592a-b344-70ba38e05ee0', '2aa87f45-6146-5256-89a1-5ab3a6c22057', '2985317393036144099', 1, 1, 1, '你好！', NULL, 'REQ_TEST_005', NULL, NULL, 1),
       ('10c6256b-c631-53d2-b819-c8bd294177c0', '2aa87f45-6146-5256-89a1-5ab3a6c22057', '2985317393036144099', 2, 2, 1, '你好，很高兴为你服务！', NULL, 'REQ_TEST_005', '2b61dad8-5e28-55dd-9583-4c303eeb94fb', 'qwen-plus', 1),
       ('5b2b49a4-3928-5210-ab5d-8659ef9a9837', '2aa87f45-6146-5256-89a1-5ab3a6c22057', '2985317393036144099', 3, 1, 1, '你能帮我做什么？', NULL, 'REQ_TEST_006', NULL, NULL, 1),
       ('fa0d3f9f-cef8-5908-a0ad-2b8e004260f2', '2aa87f45-6146-5256-89a1-5ab3a6c22057', '2985317393036144099', 4, 2, 1, '我可以帮你解答问题、整理信息，也可以协助完成日常任务。', NULL, 'REQ_TEST_006', '2b61dad8-5e28-55dd-9583-4c303eeb94fb', 'qwen-plus', 1);

INSERT IGNORE INTO ai_usage_log
(id, user_id, session_id, message_id, config_id,
 request_id, provider_code, model_name, call_type,
 prompt_tokens, completion_tokens, total_tokens,
 latency_ms, status, error_code, error_message)
VALUES
('b97d16d0-1c62-5911-8e32-d671e52e639b', '2985317393036144099', '2aa87f45-6146-5256-89a1-5ab3a6c22057', '10c6256b-c631-53d2-b819-c8bd294177c0', '2b61dad8-5e28-55dd-9583-4c303eeb94fb', 'REQ_TEST_005', 'dashscope', 'qwen-plus', 1, 50, 80, 130, 600, 1, NULL, NULL),
       ('b30cb4e3-8989-5af2-a6e6-18bad15339bc', '2985317393036144099', '2aa87f45-6146-5256-89a1-5ab3a6c22057', 'fa0d3f9f-cef8-5908-a0ad-2b8e004260f2', '2b61dad8-5e28-55dd-9583-4c303eeb94fb', 'REQ_TEST_006', 'dashscope', 'qwen-plus', 1, 100, 180, 280, 1100, 1, NULL, NULL);

-- 8. AI 工具 + 租户分配 + 角色授权
-- 超管分配工具给租户（sys_tenant_tool）；租户管理员在角色管理里把权限内工具授权给角色（sys_role_tool）
INSERT IGNORE INTO sys_tool (id, code, name, description, tool_type, endpoint, config_json, sort_no, status)
VALUES ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f01', 'weather_query', '天气查询', '查询指定城市的实时天气与未来三天预报', 'builtin', NULL, '{"paramsSchema":{"type":"object","properties":{"city":{"type":"string","description":"城市名称"}},"required":["city"]}}', 10, 1),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f02', 'knowledge_search', '知识库检索', '在企业知识库中检索与问题相关的文档片段', 'http', 'https://api.example.com/kb/search', '{"paramsSchema":{"type":"object","properties":{"keyword":{"type":"string","description":"检索关键词"},"topK":{"type":"integer","description":"返回条数，默认5"}},"required":["keyword"]}}', 20, 1),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f03', 'order_query', '订单查询', '按订单号或客户名查询订单状态与物流信息', 'http', 'https://api.example.com/order/query', '{"paramsSchema":{"type":"object","properties":{"orderNo":{"type":"string","description":"订单号"},"customerName":{"type":"string","description":"客户名称"}}}}', 30, 1);

INSERT IGNORE INTO sys_tenant_tool (id, tenant_id, tool_id)
VALUES ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f11', '00000000-0000-0000-0000-000000000001', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f01'),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f12', '00000000-0000-0000-0000-000000000001', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f02'),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f13', '00000000-0000-0000-0000-000000000001', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f03');

-- 普通用户与租户管理员角色默认授权全部内置工具
INSERT IGNORE INTO sys_role_tool (id, tenant_id, role_id, tool_id)
VALUES ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f21', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f01'),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f22', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f02'),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f23', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f03'),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f31', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f01'),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f32', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f02'),
       ('8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f33', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '8d1a2b3c-4d5e-4f60-9a71-8b2c3d4e5f03');

COMMIT;

-- =====================================================
-- 三、数据验证
-- =====================================================

SELECT 'app_user' AS table_name, COUNT(*) AS total FROM app_user
UNION ALL SELECT 'sys_tenant', COUNT(*) FROM sys_tenant
UNION ALL SELECT 'sys_role', COUNT(*) FROM sys_role
UNION ALL SELECT 'app_menu', COUNT(*) FROM app_menu
UNION ALL SELECT 'sys_dict_type', COUNT(*) FROM sys_dict_type
UNION ALL SELECT 'sys_dict', COUNT(*) FROM sys_dict
UNION ALL SELECT 'ai_config', COUNT(*) FROM ai_config
UNION ALL SELECT 'sys_tool', COUNT(*) FROM sys_tool
UNION ALL SELECT 'sys_tenant_tool', COUNT(*) FROM sys_tenant_tool
UNION ALL SELECT 'sys_role_tool', COUNT(*) FROM sys_role_tool;
