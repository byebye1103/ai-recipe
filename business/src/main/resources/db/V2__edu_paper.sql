-- =====================================================
-- V2：试卷分析
-- - edu_paper：试卷信息与解析状态
-- - edu_question：按题目入库，一题一行
-- - 菜单「试卷分析」与角色授权（普通用户 / 租户管理员）
-- =====================================================

-- 1. 试卷信息表
CREATE TABLE IF NOT EXISTS `edu_paper`
(
    `id`             VARCHAR(36)  NOT NULL COMMENT '主键ID',
    `tenant_id`      VARCHAR(36)  DEFAULT NULL COMMENT '所属租户ID',
    `title`          VARCHAR(128) NOT NULL COMMENT '试卷名称',
    `file_name`      VARCHAR(255)          DEFAULT NULL COMMENT '上传文件名',
    `source_url`     VARCHAR(512)          DEFAULT NULL COMMENT '原卷图片 token',
    `source_text`    LONGTEXT              DEFAULT NULL COMMENT '原卷文本内容（文本文件）',
    `question_count` INT          NOT NULL DEFAULT 0 COMMENT '题目数量',
    `total_score`    DECIMAL(6, 1)         DEFAULT NULL COMMENT '试卷总分',
    `status`         TINYINT      NOT NULL DEFAULT 0 COMMENT '解析状态：0解析中，1解析完成，2解析失败',
    `error_message`  VARCHAR(500)          DEFAULT NULL COMMENT '解析失败原因',
    `create_user_id` VARCHAR(20)           DEFAULT NULL COMMENT '上传用户ID',
    `is_deleted`     TINYINT      NOT NULL DEFAULT 0 COMMENT '是否删除：0否，1是',
    `gmt_create`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    KEY `idx_edu_paper_tenant` (`tenant_id`, `gmt_create`),
    KEY `idx_edu_paper_status` (`status`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='试卷信息表';

-- 2. 试卷题目表
CREATE TABLE IF NOT EXISTS `edu_question`
(
    `id`             VARCHAR(36)  NOT NULL COMMENT '主键ID',
    `tenant_id`      VARCHAR(36)  DEFAULT NULL COMMENT '所属租户ID',
    `paper_id`       VARCHAR(36)  NOT NULL COMMENT '试卷ID',
    `question_no`    INT          NOT NULL COMMENT '题号',
    `section`        VARCHAR(64)           DEFAULT NULL COMMENT '所属大题，如一、选择题',
    `question_type`  VARCHAR(32)           DEFAULT NULL COMMENT '题型：选择题/填空题/判断题/简答题等',
    `score`          DECIMAL(5, 1)         DEFAULT NULL COMMENT '分值',
    `stem`           TEXT         NOT NULL COMMENT '题干',
    `options_json`   JSON                  DEFAULT NULL COMMENT '选项 JSON：[{"key":"A","text":"..."}]',
    `answer`         VARCHAR(1000)         DEFAULT NULL COMMENT '正确答案',
    `analysis`       TEXT                  DEFAULT NULL COMMENT '解题思路',
    `knowledge_json` JSON                  DEFAULT NULL COMMENT '知识点 JSON：["一次函数"]',
    `difficulty`     VARCHAR(32)           DEFAULT NULL COMMENT '难度：基础/中等/困难',
    `gmt_create`     DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_edu_question_no` (`paper_id`, `question_no`),
    KEY `idx_edu_question_paper` (`paper_id`),
    KEY `idx_edu_question_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='试卷题目表';

-- 3. 菜单：试卷分析（顶级页面）
INSERT IGNORE INTO app_menu (id, parent_id, name, path, icon, menu_type, perms, component, route_meta, sort_no, visible, status)
VALUES ('ed1a0000-0000-4000-8000-000000000001', NULL, '试卷分析', 'exam', 'Reading', 'C',
        'edu:paper:parse', 'views/Edu/ExamPaper/index.vue', NULL, 45, 1, 1);

-- 4. 角色授权：普通用户与租户管理员可见
INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES ('30000000-0000-0000-0000-000000000011', '00000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000002', 'ed1a0000-0000-4000-8000-000000000001'),
       ('40000000-0000-0000-0000-000000000019', '00000000-0000-0000-0000-000000000001',
        '10000000-0000-0000-0000-000000000003', 'ed1a0000-0000-4000-8000-000000000001');
