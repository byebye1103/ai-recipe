-- =====================================================
-- V2：菜谱业务（app_receipt / setup / receipt_favorite）
-- 表结构 + 测试数据，从原架构迁移；INSERT IGNORE 可重复执行
-- 测试数据依赖 V1 中的种子用户（admin/zhangsan/lisi）
-- =====================================================

CREATE TABLE if not exists `app_receipt`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `user_id` VARCHAR(20) NOT NULL COMMENT '创建用户ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID',

    `title`             VARCHAR(128)      NOT NULL COMMENT '菜谱名称',
    `description`       VARCHAR(1000)              DEFAULT NULL COMMENT '菜谱描述',
    `cover_url`         VARCHAR(512)               DEFAULT NULL COMMENT '菜谱封面',

    `category`          VARCHAR(64)                DEFAULT NULL COMMENT '菜谱分类',
    `difficulty`        TINYINT UNSIGNED  NOT NULL DEFAULT 1
        COMMENT '难度：1简单，2中等，3困难',
    `servings`          SMALLINT UNSIGNED NOT NULL DEFAULT 1 COMMENT '适用人数',

    `prep_time_minutes` SMALLINT UNSIGNED          DEFAULT NULL COMMENT '准备时间（分钟）',
    `cook_time_minutes` SMALLINT UNSIGNED          DEFAULT NULL COMMENT '烹饪时间（分钟）',

    `ingredients_json`  JSON                       DEFAULT NULL COMMENT '食材信息JSON',
    `tips`              VARCHAR(2000)              DEFAULT NULL COMMENT '烹饪提示',

    `source_type`       TINYINT UNSIGNED  NOT NULL DEFAULT 0
        COMMENT '来源：0用户创建，1AI生成',
    `status`            TINYINT UNSIGNED  NOT NULL DEFAULT 0
        COMMENT '状态：0草稿，1已发布，2已下架',
    `publish_time`      DATETIME                   DEFAULT NULL COMMENT '发布时间',

    `is_deleted`        TINYINT UNSIGNED  NOT NULL DEFAULT 0 COMMENT '是否删除：0否，1是',
    `gmt_create`        DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`      DATETIME          NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),

    KEY `idx_user_status_create`
        (`user_id`, `status`, `gmt_create`),

    KEY `idx_category_status_create`
        (`category`(32), `status`, `gmt_create`),

    KEY `idx_receipt_tenant` (`tenant_id`, `status`, `gmt_create`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='菜谱信息表';


CREATE TABLE if not exists `setup`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `receipt_id` VARCHAR(36) NOT NULL COMMENT '菜谱ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID',
    `pre_id` VARCHAR(36) DEFAULT NULL COMMENT '前置步骤ID',

    `step_no`          INT UNSIGNED     NOT NULL COMMENT '步骤序号',
    `step_title`       VARCHAR(128)              DEFAULT NULL COMMENT '步骤标题',
    `step_content`     TEXT             NOT NULL COMMENT '步骤详细内容',

    `image_url`        VARCHAR(512)              DEFAULT NULL COMMENT '步骤图片地址',
    `duration_seconds` INT UNSIGNED              DEFAULT NULL COMMENT '该步骤预计耗时（秒）',

    `is_deleted`       TINYINT UNSIGNED NOT NULL DEFAULT 0 COMMENT '是否删除：0否，1是',
    `gmt_create`       DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `gmt_modified`     DATETIME         NOT NULL DEFAULT CURRENT_TIMESTAMP
        ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',

    PRIMARY KEY (`id`),

    KEY `idx_receipt_step`
        (`receipt_id`, `is_deleted`, `step_no`),

    KEY `idx_setup_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='菜谱具体步骤表';


CREATE TABLE if not exists `receipt_favorite`
(
    `id` VARCHAR(36) NOT NULL COMMENT '主键ID',
    `user_id` VARCHAR(20) NOT NULL COMMENT '用户ID',
    `tenant_id` VARCHAR(36) NULL COMMENT '所属租户ID',
    `receipt_id` VARCHAR(36) NOT NULL COMMENT '菜谱ID',
    `gmt_create` DATETIME        NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '收藏时间',

    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_user_receipt` (`user_id`, `receipt_id`),
    KEY `idx_receipt_id` (`receipt_id`),
    KEY `idx_favorite_tenant` (`tenant_id`)
) ENGINE = InnoDB
  DEFAULT CHARSET = utf8mb4
  COLLATE = utf8mb4_0900_ai_ci
    COMMENT ='菜谱收藏表';


-- ============ 测试数据 ============

-- 3. 菜谱表 app_receipt
-- =====================================================

INSERT IGNORE INTO app_receipt
(id, user_id, title, description, cover_url, category,
 difficulty, servings, prep_time_minutes, cook_time_minutes,
 ingredients_json, tips, source_type, status, publish_time)
VALUES
('440cb623-2690-5b42-aab4-d187022b17c1', '16651303023971821024', '红烧肉', '经典家常菜，肥而不腻，入口即化。', 'https://example.com/food/hongshaorou.jpg', '家常菜', 2, 3, 15, 60, '[
          {
            "name": "五花肉",
            "amount": "500g"
          },
          {
            "name": "冰糖",
            "amount": "30g"
          },
          {
            "name": "生抽",
            "amount": "2勺"
          },
          {
            "name": "老抽",
            "amount": "1勺"
          },
          {
            "name": "料酒",
            "amount": "2勺"
          }
        ]', '建议使用五花三层肉，小火慢炖。', 0, 1, NOW()),
       ('21ea1824-6ec9-58f3-ba0d-ce0cdc64e9e6', '16651303023971821024', '番茄炒蛋', '简单易做的经典家常菜。', 'https://example.com/food/tomato-egg.jpg', '家常菜', 1, 2, 5, 10, '[
          {
            "name": "番茄",
            "amount": "2个"
          },
          {
            "name": "鸡蛋",
            "amount": "3个"
          },
          {
            "name": "食用油",
            "amount": "适量"
          },
          {
            "name": "白糖",
            "amount": "少许"
          }
        ]', '番茄炒出汁水后再加入鸡蛋。', 0, 1, NOW()),
       ('601d6a5e-a6fe-5bd5-a912-01310e40dd8d', '16651303023971821024', '宫保鸡丁', '酸甜微辣，口感丰富。', 'https://example.com/food/gongbao.jpg', '川菜', 2, 20, 15, 15, '[
          {
            "name": "鸡胸肉",
            "amount": "300g"
          },
          {
            "name": "花生米",
            "amount": "50g"
          },
          {
            "name": "黄瓜",
            "amount": "1根"
          },
          {
            "name": "干辣椒",
            "amount": "适量"
          }
        ]', '鸡肉提前腌制，口感更加嫩滑。', 0, 1, NOW()),
       ('e9af879d-83cb-57a4-8be0-d20147590aef', '2985317393036144099', '蛋炒饭', '利用剩米饭制作的快手美食。', 'https://example.com/food/egg-rice.jpg', '主食', 1, 1, 5, 5, '[
          {
            "name": "米饭",
            "amount": "1碗"
          },
          {
            "name": "鸡蛋",
            "amount": "2个"
          },
          {
            "name": "葱花",
            "amount": "适量"
          },
          {
            "name": "食盐",
            "amount": "少许"
          }
        ]', '使用隔夜米饭更容易炒出颗粒感。', 0, 1, NOW()),
       ('92a05558-6318-5e81-aa6b-89f9ccb77167', '2985317393036144099', '可乐鸡翅', '色泽红亮，味道香甜。', 'https://example.com/food/cola-wings.jpg', '家常菜', 1, 2, 10, 25, '[
          {
            "name": "鸡翅",
            "amount": "500g"
          },
          {
            "name": "可乐",
            "amount": "330ml"
          },
          {
            "name": "生抽",
            "amount": "2勺"
          },
          {
            "name": "姜片",
            "amount": "适量"
          }
        ]', '收汁时注意观察，避免糊锅。', 0, 1, NOW()),
       ('aeca2214-b5bf-5d52-93a9-8107baa34dfb', '16651303023971821024', '鱼香肉丝', '经典川菜，酸甜微辣。', 'https://example.com/food/yuxiang.jpg', '川菜', 3, 3, 20, 15, '[
          {
            "name": "猪里脊",
            "amount": "200g"
          },
          {
            "name": "胡萝卜",
            "amount": "1根"
          },
          {
            "name": "木耳",
            "amount": "适量"
          },
          {
            "name": "青椒",
            "amount": "1个"
          }
        ]', '肉丝需要提前上浆。', 1, 1, NOW()),
       ('3b56841c-862a-51ac-b080-b324e14352a2', '2985317393036144099', '紫菜蛋花汤', '清淡可口，制作简单。', 'https://example.com/food/soup.jpg', '汤类', 1, 2, 3, 5, '[
          {
            "name": "紫菜",
            "amount": "10g"
          },
          {
            "name": "鸡蛋",
            "amount": "1个"
          },
          {
            "name": "虾皮",
            "amount": "少许"
          },
          {
            "name": "香油",
            "amount": "少许"
          }
        ]', '鸡蛋液沿锅边缓慢倒入。', 0, 1, NOW()),
       ('43348efd-8858-5347-8d70-a77fc75cc5c3', '16651303023971821024', '麻婆豆腐', '麻辣鲜香，经典川菜。', 'https://example.com/food/mapo.jpg', '川菜', 3, 2, 10, 15, '[
          {
            "name": "嫩豆腐",
            "amount": "400g"
          },
          {
            "name": "牛肉末",
            "amount": "100g"
          },
          {
            "name": "豆瓣酱",
            "amount": "1勺"
          },
          {
            "name": "花椒",
            "amount": "适量"
          }
        ]', '豆腐焯水可以减少豆腥味。', 1, 0, NULL);

-- =====================================================

-- 4. 菜谱步骤表 setup
-- 每道菜三个步骤
-- =====================================================

INSERT IGNORE INTO `setup`
(id, receipt_id, pre_id, step_no, step_title,
 step_content, image_url, duration_seconds)
VALUES
('c15bbeb1-93dc-5494-99a7-c02e3df0b0b8', '440cb623-2690-5b42-aab4-d187022b17c1', NULL, 1, '准备食材', '五花肉洗净切成大小均匀的方块。', 'https://example.com/step/1.jpg', 300),
       ('4cb4bd77-0e26-536c-8562-fb86183e6f34', '440cb623-2690-5b42-aab4-d187022b17c1', NULL, 2, '焯水炒糖色', '五花肉冷水下锅焯水，锅中放冰糖炒出糖色。', 'https://example.com/step/2.jpg', 600),
       ('70b65982-2faa-5cb7-bb1c-c852af317c35', '440cb623-2690-5b42-aab4-d187022b17c1', NULL, 3, '炖煮收汁', '加入调料和热水，小火炖煮约50分钟，最后大火收汁。', 'https://example.com/step/3.jpg', 3000),
       ('6fd1c899-e971-55b9-9920-688873742176', '21ea1824-6ec9-58f3-ba0d-ce0cdc64e9e6', NULL, 1, '准备食材', '番茄切块，鸡蛋打散。', NULL, 180),
       ('d1bc7283-833d-5ab0-84a4-c77fb895e60e', '21ea1824-6ec9-58f3-ba0d-ce0cdc64e9e6', NULL, 2, '炒鸡蛋', '热锅加油，将鸡蛋炒至凝固后盛出。', NULL, 120),
       ('a46dfafc-685f-553e-a7f5-484bb8a06a0d', '21ea1824-6ec9-58f3-ba0d-ce0cdc64e9e6', NULL, 3, '炒番茄', '番茄炒出汁水，倒入鸡蛋翻炒均匀。', NULL, 300),
       ('03f264d6-47f5-5d4c-ab82-0112e913025a', '601d6a5e-a6fe-5bd5-a912-01310e40dd8d', NULL, 1, '处理鸡肉', '鸡胸肉切丁，加入料酒、生抽和淀粉腌制。', NULL, 300),
       ('3b75844d-d1e9-55f3-b66a-5f74f03ac721', '601d6a5e-a6fe-5bd5-a912-01310e40dd8d', NULL, 2, '炒制配料', '锅中放油，加入干辣椒和花生米炒香。', NULL, 300),
       ('899d7618-9302-57f2-8bd0-cce0803cec3e', '601d6a5e-a6fe-5bd5-a912-01310e40dd8d', NULL, 3, '翻炒出锅', '加入鸡丁和配菜，倒入调好的料汁翻炒。', NULL, 600),
       ('ce49588f-50c5-53be-806e-e2b7b7bca53b', 'e9af879d-83cb-57a4-8be0-d20147590aef', NULL, 1, '准备米饭', '将米饭打散，鸡蛋打入碗中搅拌均匀。', NULL, 120),
       ('5b27235c-13da-5ba7-9997-7b8f74f7a3cd', 'e9af879d-83cb-57a4-8be0-d20147590aef', NULL, 2, '炒鸡蛋', '热锅加入食用油，倒入鸡蛋炒散。', NULL, 120),
       ('e4d63e0b-6fcc-589a-8b23-9416b4e9d41a', 'e9af879d-83cb-57a4-8be0-d20147590aef', NULL, 3, '炒饭', '加入米饭和调味料，大火翻炒均匀。', NULL, 300),
       ('6a4b7bff-854e-55bb-a591-60299a62d890', '92a05558-6318-5e81-aa6b-89f9ccb77167', NULL, 1, '处理鸡翅', '鸡翅洗净，两面划刀。', NULL, 300),
       ('5ff22a37-2106-5ebe-8bdc-3ec698e91d27', '92a05558-6318-5e81-aa6b-89f9ccb77167', NULL, 2, '煎制鸡翅', '锅中放油，将鸡翅煎至两面金黄。', NULL, 300),
       ('42a89ee1-f4ea-5e07-8cf1-42640d71e08a', '92a05558-6318-5e81-aa6b-89f9ccb77167', NULL, 3, '可乐炖煮', '倒入可乐和调料，小火炖煮至熟透并收汁。', NULL, 900),
       ('795bc122-b9d3-541c-adb9-48a14188cbf5', 'aeca2214-b5bf-5d52-93a9-8107baa34dfb', NULL, 1, '处理食材', '猪肉切丝，胡萝卜、青椒切丝，木耳泡发。', NULL, 300),
       ('0ac7c464-9341-5bc3-bb4d-6aad12248641', 'aeca2214-b5bf-5d52-93a9-8107baa34dfb', NULL, 2, '炒肉丝', '肉丝上浆后下锅滑炒至变色。', NULL, 300),
       ('2d465a0d-2b42-5074-9a28-f991f53133b7', 'aeca2214-b5bf-5d52-93a9-8107baa34dfb', NULL, 3, '调味翻炒', '加入配菜和鱼香汁，大火翻炒均匀。', NULL, 600),
       ('92ec42bc-7061-5e1d-ab20-3e5725d3e8cd', '3b56841c-862a-51ac-b080-b324e14352a2', NULL, 1, '准备食材', '紫菜撕碎，鸡蛋打散。', NULL, 120),
       ('c8b7317f-f683-5d13-909a-24138ec68405', '3b56841c-862a-51ac-b080-b324e14352a2', NULL, 2, '烧开汤水', '锅中加入清水，烧开后加入紫菜和虾皮。', NULL, 120),
       ('db42a55d-43fb-5848-8e3a-f8f886263f48', '3b56841c-862a-51ac-b080-b324e14352a2', NULL, 3, '加入蛋液', '缓慢倒入蛋液，加入盐和香油调味。', NULL, 180),
       ('b5f1b194-8755-5a62-8b0b-f4b2d3b37f67', '43348efd-8858-5347-8d70-a77fc75cc5c3', NULL, 1, '处理豆腐', '豆腐切块，放入热水中焯水。', NULL, 180),
       ('c59302c7-b3c2-5756-a079-3d86184447bc', '43348efd-8858-5347-8d70-a77fc75cc5c3', NULL, 2, '炒制肉末', '锅中加入豆瓣酱和牛肉末炒香。', NULL, 300),
       ('7bca6387-ec78-5aee-9ce3-0e9c417b3603', '43348efd-8858-5347-8d70-a77fc75cc5c3', NULL, 3, '烧制豆腐', '加入豆腐和适量清水烧制，最后勾芡。', NULL, 600);

-- =====================================================

-- 9. 菜谱收藏表 receipt_favorite
-- =====================================================

INSERT IGNORE INTO receipt_favorite
    (id, user_id, receipt_id)
VALUES
('60d3ffcc-c942-53b3-8f88-d4b8a66f1c43', '16651303023971821024', '601d6a5e-a6fe-5bd5-a912-01310e40dd8d'),
       ('32f767fc-b0f1-5d05-9911-89070dfa4e7a', '16651303023971821024', '92a05558-6318-5e81-aa6b-89f9ccb77167'),
       ('67fc5a12-e204-5aa2-94d1-819e20b8537a', '16651303023971821024', '3b56841c-862a-51ac-b080-b324e14352a2'),
       ('62b7fde8-322f-5e03-998e-0422919cb0f3', '2985317393036144099', '440cb623-2690-5b42-aab4-d187022b17c1'),
       ('c6252cbe-5b9c-5c03-9628-a1b37415b56a', '2985317393036144099', '21ea1824-6ec9-58f3-ba0d-ce0cdc64e9e6'),
       ('a7b2e9ab-7edd-5a96-ba9c-868df31dcc36', '2985317393036144099', 'aeca2214-b5bf-5d52-93a9-8107baa34dfb');

-- =====================================================

-- 存量业务数据回填默认租户
UPDATE `app_receipt` SET `tenant_id` = '00000000-0000-0000-0000-000000000001' WHERE `tenant_id` IS NULL;
UPDATE `setup` SET `tenant_id` = '00000000-0000-0000-0000-000000000001' WHERE `tenant_id` IS NULL;
UPDATE `receipt_favorite` SET `tenant_id` = '00000000-0000-0000-0000-000000000001' WHERE `tenant_id` IS NULL;

-- ============ 菜单与角色授权 ============
INSERT IGNORE INTO app_menu (id, parent_id, name, path, icon, menu_type, perms, component, route_meta, sort_no, visible, status)
VALUES
('5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1', NULL, '菜谱管理', 'receipt', 'Document', 'M', NULL, 'views/Receipt/index.vue', NULL, 20, 1, 1),
('510c32b0-9b8d-5674-81f5-73b592d39d4c', '5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1', '菜谱步骤', 'setup', 'Tickets', 'M', NULL, 'views/Receipt/Setup/index.vue', NULL, 30, 0, 1),
('fb5c7d5a-eb01-5f47-8156-04d746a05880', '5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1', '新增菜谱', 'new', 'Document', 'C', 'system:receipt:create', 'views/Receipt/Form/index.vue', NULL, 21, 0, 1),
('08eb95d1-2133-5cda-b505-6d0b3ad8a06b', '5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1', '编辑菜谱', ':id/edit', 'Document', 'C', 'system:receipt:edit', 'views/Receipt/Form/index.vue', NULL, 22, 0, 1),
('a1c9e05e-e63d-52e6-b30b-420d1f847752', '5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1', '菜谱详情', ':id/view', 'Document', 'C', NULL, 'views/Receipt/Form/index.vue', '{"readonly":true}', 23, 0, 1),
('48c382d6-7813-5e8e-8f5a-5463a4968a9c', '510c32b0-9b8d-5674-81f5-73b592d39d4c', '新增菜谱步骤', 'new', 'Document', 'C', 'system:receipt:edit', 'views/Receipt/Setup/Form/index.vue', NULL, 31, 0, 1),
('1afdaf82-c93a-591c-9a43-2fd79fa8373e', '510c32b0-9b8d-5674-81f5-73b592d39d4c', '编辑菜谱步骤', ':id/edit', 'Document', 'C', 'system:receipt:edit', 'views/Receipt/Setup/Form/index.vue', NULL, 32, 0, 1),
('6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e5', '5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1', '删除菜谱按钮', 'btn-remove', '', 'F', 'system:receipt:remove', '', NULL, 24, 0, 1);

INSERT IGNORE INTO sys_role_menu (id, tenant_id, role_id, menu_id)
VALUES
('30000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1'),
('30000000-0000-0000-0000-000000000004', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '510c32b0-9b8d-5674-81f5-73b592d39d4c'),
('30000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', 'fb5c7d5a-eb01-5f47-8156-04d746a05880'),
('30000000-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '08eb95d1-2133-5cda-b505-6d0b3ad8a06b'),
('30000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', 'a1c9e05e-e63d-52e6-b30b-420d1f847752'),
('30000000-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '48c382d6-7813-5e8e-8f5a-5463a4968a9c'),
('30000000-0000-0000-0000-000000000009', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '1afdaf82-c93a-591c-9a43-2fd79fa8373e'),
('30000000-0000-0000-0000-00000000000a', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '9d7407b8-da69-5867-ba2e-3b7a44522776'),
('30000000-0000-0000-0000-000000000020', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000002', '6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e5'),
('40000000-0000-0000-0000-000000000002', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '5e98489d-ae8f-54a8-bb76-3bad8ddfc9b1'),
('40000000-0000-0000-0000-000000000005', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '510c32b0-9b8d-5674-81f5-73b592d39d4c'),
('40000000-0000-0000-0000-000000000006', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'fb5c7d5a-eb01-5f47-8156-04d746a05880'),
('40000000-0000-0000-0000-000000000007', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '08eb95d1-2133-5cda-b505-6d0b3ad8a06b'),
('40000000-0000-0000-0000-000000000008', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', 'a1c9e05e-e63d-52e6-b30b-420d1f847752'),
('40000000-0000-0000-0000-000000000009', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '48c382d6-7813-5e8e-8f5a-5463a4968a9c'),
('40000000-0000-0000-0000-00000000000a', '00000000-0000-0000-0000-000000000001', '10000000-0000-0000-0000-000000000003', '6b1d2e3f-4a5b-4c6d-8e7f-90a1b2c3d4e5');
