/*
 ==========================================================================================
  刷题考试系统（yudao-module-exam）数据库脚本
 ------------------------------------------------------------------------------------------
  适用环境：MySQL 8.x，库名 ruoyi-vue-pro（与 yudao 主库一致）
  设计原则：
    1. 表前缀统一 exam_，与 yudao 现有业务模块（system_ / infra_ / oa_ / mall_ ...）保持一致；
    2. 所有业务表均带 tenant_id，接入 yudao 多租户体系（TenantBaseDO）；
    3. 所有业务表均带 creator / create_time / updater / update_time / deleted 审计字段（BaseDO）；
    4. 状态字段统一沿用 yudao 语义：0 开启、1 关闭；
    5. 字典统一 exam_ 前缀，写入 system_dict_type / system_dict_data；
    6. 管理端菜单写入 system_menu，ID 段 25500 ~ 25599（现有最大 ID 为 25499）；
    7. 本脚本可重复执行：建表前 DROP TABLE IF EXISTS，字典/菜单插入前先按范围删除。
 ------------------------------------------------------------------------------------------
  表清单（12 张）：
    exam_category            考试大类（软考 / 高考 / 考研 ...，用于横向扩展）
    exam_subject             考试科目（软件设计师、系统架构设计师 ...）
    exam_knowledge_point     知识点（树形，按科目挂载）
    exam_question            题目（含案例材料题容器与案例小问）
    exam_question_option     题目选项（选择题）
    exam_question_point      主观题得分点（关键词自动评分规则）
    exam_paper               试卷（真题 / 模拟卷 / 章节练习 ...）
    exam_paper_question      试卷题目（组卷结果 + 单题分值）
    exam_record              考试 / 练习记录（一次作答的会话头）
    exam_answer              答题明细（客观题自动判分 + 主观题自动评分/人工复核）
    exam_wrong_question      错题本
    exam_question_favorite   题目收藏
 ------------------------------------------------------------------------------------------
  核心关系：
    exam_category 1 ── n exam_subject 1 ── n exam_knowledge_point（parent_id 自关联成树）
    exam_subject  1 ── n exam_question（parent_id 自关联：type=5 案例材料 → type=6 案例小问）
    exam_question 1 ── n exam_question_option
    exam_question 1 ── n exam_question_point（主观题得分点）
    exam_subject  1 ── n exam_paper 1 ── n exam_paper_question n ── 1 exam_question
    exam_paper    1 ── n exam_record 1 ── n exam_answer n ── 1 exam_question
    exam_record.type = 1 考试（关联 paper_id） / 2 练习（paper_id 为空，用 practice_mode + knowledge_point_ids 描述范围）
    exam_wrong_question / exam_question_favorite 按 user_id + question_id 记录，服务于错题重做与收藏练习
 ------------------------------------------------------------------------------------------
  评分设计：
    1. 客观题（单选 / 多选 / 判断 / 填空）：交卷时由服务端比对 exam_question.answer，直接写
       exam_answer.is_correct、auto_score、score，review_status = 0（无需阅卷）；
    2. 主观题（案例小问 / 论文）：按 exam_question_point 的得分点关键词命中情况累加 auto_score，
       并写 exam_answer.hit_points（命中明细 JSON），review_status = 10（待阅卷）；
    3. 阅卷：老师在阅卷中心调整 score 并置 review_status = 20（已阅卷），
       记录 review_user_id / review_time / review_remark；
    4. 汇总：exam_record.total_score = objective_score + subjective_score，
       与 pass_score 比较后写 passed。
 ------------------------------------------------------------------------------------------
  执行方式：mysql -uroot -p ruoyi-vue-pro < exam.sql
           或在 Navicat / DataGrip 中整体执行本文件。
 ==========================================================================================
*/

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ==========================================================================================
-- 一、表结构
-- ==========================================================================================

-- ----------------------------
-- 1. 考试大类：软考 / 高考 / 考研 / 中考 ...
--    新增考试类型只需在此表加一行，无需改表结构，便于后续横向扩展
-- ----------------------------
DROP TABLE IF EXISTS `exam_category`;
CREATE TABLE `exam_category`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '考试大类编号',
  `name` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '大类名称，如：软件水平考试（软考）',
  `code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '大类编码，如：ruankao、gaokao、kaoyan',
  `icon` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '大类图标',
  `description` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '大类描述',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0 开启 1 关闭）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_code`(`code` ASC) USING BTREE,
  INDEX `idx_status_sort`(`status` ASC, `sort` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '考试大类表';

-- ----------------------------
-- 2. 考试科目：软件设计师、系统架构设计师 ...
-- ----------------------------
DROP TABLE IF EXISTS `exam_subject`;
CREATE TABLE `exam_subject`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '科目编号',
  `category_id` bigint NOT NULL COMMENT '考试大类编号，关联 exam_category.id',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '科目名称，如：软件设计师',
  `code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '科目编码，如：ruankao-se',
  `grade` tinyint NOT NULL DEFAULT 0 COMMENT '科目级别（字典 exam_subject_grade：1 初级 2 中级 3 高级；0 不区分）',
  `cover_url` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '科目封面图',
  `description` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '科目简介（考试形式、题型、分值说明等）',
  `question_count` int NOT NULL DEFAULT 0 COMMENT '题目数量（冗余统计，题目变更时刷新）',
  `paper_count` int NOT NULL DEFAULT 0 COMMENT '试卷数量（冗余统计，试卷变更时刷新）',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0 开启 1 关闭）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_category_id`(`category_id` ASC) USING BTREE,
  INDEX `idx_code`(`code` ASC) USING BTREE,
  INDEX `idx_status_sort`(`status` ASC, `sort` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '考试科目表';

-- ----------------------------
-- 3. 知识点：按科目挂载的树形结构（章 → 节 → 考点）
--    path 存储祖先链路（如 1001,1011），便于快速查询子树与面包屑
-- ----------------------------
DROP TABLE IF EXISTS `exam_knowledge_point`;
CREATE TABLE `exam_knowledge_point`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '知识点编号',
  `subject_id` bigint NOT NULL COMMENT '科目编号，关联 exam_subject.id',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父知识点编号，0 表示一级知识点',
  `name` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '知识点名称',
  `code` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '知识点编码',
  `depth` tinyint NOT NULL DEFAULT 1 COMMENT '层级深度（从 1 开始）',
  `path` varchar(512) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '祖先链路，逗号分隔的编号，如：1001,1011',
  `description` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '知识点说明 / 考纲要求',
  `question_count` int NOT NULL DEFAULT 0 COMMENT '题目数量（冗余统计）',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0 开启 1 关闭）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_subject_id`(`subject_id` ASC) USING BTREE,
  INDEX `idx_parent_id`(`parent_id` ASC) USING BTREE,
  INDEX `idx_subject_status_sort`(`subject_id` ASC, `status` ASC, `sort` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '知识点表（树形）';

-- ----------------------------
-- 4. 题目
--    type=5 为案例材料（容器题，content 存案例背景材料），其子问 type=6 通过 parent_id 关联；
--    案例材料题自身 score 记为各小问分值之和，便于试卷总分校验。
--    answer 约定：单选 "A"、多选 "ABD"（按字母升序）、判断 "T"/"F"、填空多空用 "||" 分隔。
-- ----------------------------
DROP TABLE IF EXISTS `exam_question`;
CREATE TABLE `exam_question`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '题目编号',
  `subject_id` bigint NOT NULL COMMENT '科目编号，关联 exam_subject.id',
  `knowledge_point_id` bigint NOT NULL DEFAULT 0 COMMENT '主知识点编号，关联 exam_knowledge_point.id',
  `parent_id` bigint NOT NULL DEFAULT 0 COMMENT '父题目编号，0 表示独立题目；案例小问指向案例材料题',
  `type` tinyint NOT NULL COMMENT '题目类型（字典 exam_question_type：1 单选 2 多选 3 判断 4 填空 5 案例材料 6 案例小问 7 论文）',
  `difficulty` tinyint NOT NULL DEFAULT 2 COMMENT '难度（字典 exam_difficulty：1 容易 2 中等 3 困难）',
  `content` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '题干（富文本 HTML）；案例材料题存背景材料',
  `answer` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '标准答案；客观题存选项字母/判断值/填空答案，主观题存参考答案要点',
  `analysis` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '答案解析（富文本 HTML）',
  `score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '建议分值（组卷时可覆盖；案例材料题为其小问分值之和）',
  `source` tinyint NOT NULL DEFAULT 4 COMMENT '题目来源（字典 exam_question_source：1 历年真题 2 模拟试题 3 教材习题 4 自编题目）',
  `source_year` int NULL DEFAULT NULL COMMENT '真题年份，如 2025',
  `source_paper` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '真题出处，如：2025 年上半年 上午卷',
  `tags` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '标签，逗号分隔，如：软考中级,高频考点',
  `auto_score_enable` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否启用关键词自动评分（主观题）',
  `answer_count` int NOT NULL DEFAULT 0 COMMENT '累计作答次数（冗余统计）',
  `correct_count` int NOT NULL DEFAULT 0 COMMENT '累计答对次数（客观题，冗余统计）',
  `correct_rate` decimal(5,2) NOT NULL DEFAULT 0.00 COMMENT '正确率（百分比，冗余统计）',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0 开启 1 关闭）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_subject_knowledge`(`subject_id` ASC, `knowledge_point_id` ASC) USING BTREE,
  INDEX `idx_parent_id`(`parent_id` ASC) USING BTREE,
  INDEX `idx_type_difficulty`(`type` ASC, `difficulty` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '题目表';

-- ----------------------------
-- 5. 题目选项（仅选择题使用；is_correct 便于构建答案，与 exam_question.answer 保持一致）
-- ----------------------------
DROP TABLE IF EXISTS `exam_question_option`;
CREATE TABLE `exam_question_option`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '选项编号',
  `question_id` bigint NOT NULL COMMENT '题目编号，关联 exam_question.id',
  `option_key` varchar(8) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '选项标识，如：A、B、C、D',
  `content` text CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '选项内容（富文本 HTML）',
  `is_correct` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否为正确选项',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `analysis` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '选项级解析（说明该选项为何对/错）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_question_id_sort`(`question_id` ASC, `sort` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '题目选项表';

-- ----------------------------
-- 6. 主观题得分点（关键词自动评分规则）
--    一个案例小问可配置多个得分点，每个得分点绑定关键词与分值；
--    keyword_mode：1 任一关键词命中即得分，2 全部关键词命中才得分，3 按正则匹配。
-- ----------------------------
DROP TABLE IF EXISTS `exam_question_point`;
CREATE TABLE `exam_question_point`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '得分点编号',
  `question_id` bigint NOT NULL COMMENT '题目编号，关联 exam_question.id（案例小问 / 论文题）',
  `content` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '得分点描述，如：指出应采用 B/S 架构',
  `keywords` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '关键词，多个用英文逗号分隔，如：B/S,浏览器/服务器,B/S架构',
  `keyword_mode` tinyint NOT NULL DEFAULT 1 COMMENT '关键词匹配方式（字典 exam_keyword_mode：1 任一命中 2 全部命中 3 正则匹配）',
  `score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '该得分点分值',
  `must_hit` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否必须命中（未命中则该得分点不计分，用于关键结论项）',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_question_id_sort`(`question_id` ASC, `sort` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '主观题得分点表（关键词自动评分）';

-- ----------------------------
-- 7. 试卷
--    composition_mode=1 手动组卷（题目直接来自 exam_paper_question）；
--    composition_mode=2 规则组卷（rules 存 JSON 规则，生成时落库到 exam_paper_question）。
-- ----------------------------
DROP TABLE IF EXISTS `exam_paper`;
CREATE TABLE `exam_paper`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '试卷编号',
  `category_id` bigint NOT NULL DEFAULT 0 COMMENT '考试大类编号，关联 exam_category.id（冗余，便于筛选）',
  `subject_id` bigint NOT NULL COMMENT '科目编号，关联 exam_subject.id',
  `name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL COMMENT '试卷名称',
  `type` tinyint NOT NULL DEFAULT 2 COMMENT '试卷类型（字典 exam_paper_type：1 历年真题 2 模拟试卷 3 章节练习 4 专项训练 5 每日一练）',
  `year` int NULL DEFAULT NULL COMMENT '真题年份，如 2025',
  `duration` int NOT NULL DEFAULT 0 COMMENT '考试时长（分钟），0 表示不限时',
  `full_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '试卷总分',
  `pass_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '及格分',
  `question_count` int NOT NULL DEFAULT 0 COMMENT '题目数量',
  `difficulty` tinyint NOT NULL DEFAULT 2 COMMENT '试卷难度（字典 exam_difficulty）',
  `composition_mode` tinyint NOT NULL DEFAULT 1 COMMENT '组卷方式（字典 exam_composition_mode：1 手动组卷 2 规则组卷）',
  `rules` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '规则组卷配置（JSON，如按知识点抽题比例、题型配比）',
  `shuffle_question` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否题目乱序',
  `shuffle_option` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否选项乱序',
  `show_answer_mode` tinyint NOT NULL DEFAULT 1 COMMENT '答案展示时机（字典 exam_show_answer_mode：1 交卷后立即 2 考试结束后 3 不展示）',
  `publish_time` datetime NULL DEFAULT NULL COMMENT '发布时间',
  `exam_count` int NOT NULL DEFAULT 0 COMMENT '参考次数（冗余统计）',
  `description` varchar(1000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '试卷说明',
  `sort` int NOT NULL DEFAULT 0 COMMENT '显示顺序',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '状态（0 开启 1 关闭）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_subject_type`(`subject_id` ASC, `type` ASC) USING BTREE,
  INDEX `idx_category_id`(`category_id` ASC) USING BTREE,
  INDEX `idx_status_sort`(`status` ASC, `sort` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '试卷表';

-- ----------------------------
-- 8. 试卷题目（组卷结果）
--    score 为该题在本卷中的分值，可覆盖 exam_question.score；
--    section 用于区分大题（如：单项选择题、案例分析题）。
-- ----------------------------
DROP TABLE IF EXISTS `exam_paper_question`;
CREATE TABLE `exam_paper_question`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '试卷题目编号',
  `paper_id` bigint NOT NULL COMMENT '试卷编号，关联 exam_paper.id',
  `question_id` bigint NOT NULL COMMENT '题目编号，关联 exam_question.id',
  `score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '该题在本卷中的分值',
  `section` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '大题 / 部分名称，如：单项选择题',
  `sort` int NOT NULL DEFAULT 0 COMMENT '题目顺序',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_paper_id_sort`(`paper_id` ASC, `sort` ASC) USING BTREE,
  INDEX `idx_question_id`(`question_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '试卷题目表';

-- ----------------------------
-- 9. 考试 / 练习记录（一次作答的会话头）
--    type=1 考试：paper_id 必填，deadline_time 为交卷截止时间；
--    type=2 练习：paper_id 为空，practice_mode + knowledge_point_ids 描述练习范围。
--    分值口径：total_score = objective_score + subjective_score（主观题人工复核后）。
-- ----------------------------
DROP TABLE IF EXISTS `exam_record`;
CREATE TABLE `exam_record`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '记录编号',
  `type` tinyint NOT NULL DEFAULT 1 COMMENT '记录类型（字典 exam_record_type：1 考试 2 练习）',
  `subject_id` bigint NOT NULL COMMENT '科目编号，关联 exam_subject.id',
  `paper_id` bigint NULL DEFAULT NULL COMMENT '试卷编号，关联 exam_paper.id（练习时为空）',
  `paper_name` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '试卷名称快照',
  `practice_mode` tinyint NULL DEFAULT NULL COMMENT '练习模式（字典 exam_practice_mode：1 章节练习 2 随机练习 3 真题练习 4 错题重做 5 收藏练习）',
  `knowledge_point_ids` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '练习范围知识点编号，逗号分隔',
  `user_id` bigint NOT NULL COMMENT '考生用户编号，关联 system_users.id',
  `user_nickname` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '考生昵称快照（后台列表展示用）',
  `status` tinyint NOT NULL DEFAULT 0 COMMENT '记录状态（字典 exam_record_status：0 作答中 10 待阅卷 20 已完成 30 已过期）',
  `begin_time` datetime NULL DEFAULT NULL COMMENT '开始作答时间',
  `submit_time` datetime NULL DEFAULT NULL COMMENT '交卷时间',
  `deadline_time` datetime NULL DEFAULT NULL COMMENT '截止时间（考试限时用）',
  `duration` bigint NOT NULL DEFAULT 0 COMMENT '作答用时（秒）',
  `question_count` int NOT NULL DEFAULT 0 COMMENT '题目数量',
  `answer_count` int NOT NULL DEFAULT 0 COMMENT '已作答题数',
  `correct_count` int NOT NULL DEFAULT 0 COMMENT '答对题数（客观题）',
  `wrong_count` int NOT NULL DEFAULT 0 COMMENT '答错题数（客观题）',
  `objective_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '客观题得分',
  `subjective_auto_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '主观题自动评分合计',
  `subjective_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '主观题最终得分（人工复核后）',
  `total_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '总得分（客观题 + 主观题最终得分）',
  `full_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '总分',
  `pass_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '及格分',
  `passed` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否通过',
  `review_status` tinyint NOT NULL DEFAULT 0 COMMENT '阅卷状态（字典 exam_review_status：0 无需阅卷 10 待阅卷 20 已阅卷）',
  `review_user_id` bigint NULL DEFAULT NULL COMMENT '阅卷人用户编号',
  `review_time` datetime NULL DEFAULT NULL COMMENT '阅卷完成时间',
  `ip` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '作答 IP',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_subject`(`user_id` ASC, `subject_id` ASC) USING BTREE,
  INDEX `idx_paper_id`(`paper_id` ASC) USING BTREE,
  INDEX `idx_status`(`status` ASC) USING BTREE,
  INDEX `idx_review_status`(`review_status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '考试 / 练习记录表';

-- ----------------------------
-- 10. 答题明细
--     question_content / question_answer 为题干与标准答案快照，保证考后复盘不受题库变更影响；
--     hit_points 存自动评分命中的得分点明细（JSON 数组），供阅卷老师参考。
-- ----------------------------
DROP TABLE IF EXISTS `exam_answer`;
CREATE TABLE `exam_answer`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '答题编号',
  `record_id` bigint NOT NULL COMMENT '记录编号，关联 exam_record.id',
  `type` tinyint NOT NULL DEFAULT 1 COMMENT '记录类型（冗余，字典 exam_record_type：1 考试 2 练习）',
  `subject_id` bigint NOT NULL COMMENT '科目编号，关联 exam_subject.id',
  `paper_question_id` bigint NULL DEFAULT NULL COMMENT '试卷题目编号，关联 exam_paper_question.id（练习时为空）',
  `question_id` bigint NOT NULL COMMENT '题目编号，关联 exam_question.id',
  `parent_question_id` bigint NOT NULL DEFAULT 0 COMMENT '所属案例材料题编号，0 表示无',
  `question_type` tinyint NOT NULL COMMENT '题型快照（字典 exam_question_type）',
  `question_content` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '题干快照',
  `question_answer` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '标准答案快照',
  `user_answer` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '考生作答内容；选择题存选项字母，主观题存文本',
  `is_correct` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否正确（客观题；主观题恒为 0，以得分为准）',
  `full_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '本题满分',
  `auto_score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '自动评分得分（客观题比对 / 主观题关键词命中）',
  `score` decimal(6,2) NOT NULL DEFAULT 0.00 COMMENT '最终得分（人工复核后写入）',
  `hit_points` varchar(2000) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '命中的得分点明细（JSON）',
  `review_status` tinyint NOT NULL DEFAULT 0 COMMENT '阅卷状态（字典 exam_review_status：0 无需阅卷 10 待阅卷 20 已阅卷）',
  `review_user_id` bigint NULL DEFAULT NULL COMMENT '阅卷人用户编号',
  `review_time` datetime NULL DEFAULT NULL COMMENT '阅卷时间',
  `review_remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '阅卷评语',
  `marked` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否标记（考生标记待定）',
  `sort` int NOT NULL DEFAULT 0 COMMENT '题目顺序',
  `answer_time` datetime NULL DEFAULT NULL COMMENT '作答时间',
  `duration` bigint NOT NULL DEFAULT 0 COMMENT '本题作答用时（秒）',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_record_id_sort`(`record_id` ASC, `sort` ASC) USING BTREE,
  INDEX `idx_question_id`(`question_id` ASC) USING BTREE,
  INDEX `idx_review_status`(`review_status` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '答题明细表';

-- ----------------------------
-- 11. 错题本（按 用户 + 题目 维度聚合，答错累加、答对累加并支持手动标记已掌握）
-- ----------------------------
DROP TABLE IF EXISTS `exam_wrong_question`;
CREATE TABLE `exam_wrong_question`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '错题编号',
  `user_id` bigint NOT NULL COMMENT '用户编号，关联 system_users.id',
  `subject_id` bigint NOT NULL COMMENT '科目编号，关联 exam_subject.id',
  `knowledge_point_id` bigint NOT NULL DEFAULT 0 COMMENT '知识点编号（冗余，便于按知识点复习）',
  `question_id` bigint NOT NULL COMMENT '题目编号，关联 exam_question.id',
  `wrong_count` int NOT NULL DEFAULT 1 COMMENT '答错次数',
  `correct_count` int NOT NULL DEFAULT 0 COMMENT '答对次数（纠错次数）',
  `last_wrong_time` datetime NULL DEFAULT NULL COMMENT '最近答错时间',
  `last_answer` mediumtext CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL COMMENT '最近一次错误答案',
  `mastered` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否已掌握',
  `remark` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_subject_mastered`(`user_id` ASC, `subject_id` ASC, `mastered` ASC) USING BTREE,
  INDEX `idx_question_id`(`question_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '错题本表';

-- ----------------------------
-- 12. 题目收藏（按 用户 + 题目 维度，支持收藏练习）
-- ----------------------------
DROP TABLE IF EXISTS `exam_question_favorite`;
CREATE TABLE `exam_question_favorite`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '收藏编号',
  `user_id` bigint NOT NULL COMMENT '用户编号，关联 system_users.id',
  `subject_id` bigint NOT NULL COMMENT '科目编号，关联 exam_subject.id',
  `question_id` bigint NOT NULL COMMENT '题目编号，关联 exam_question.id',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  INDEX `idx_user_subject`(`user_id` ASC, `subject_id` ASC) USING BTREE,
  INDEX `idx_question_id`(`question_id` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '题目收藏表';

-- ----------------------------
-- 13. 积分配置（全局单行，id 固定为 1；不存在时服务端按默认值兜底并尝试初始化）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `exam_point_config`  (
  `id` bigint NOT NULL COMMENT '配置编号，固定为 1',
  `enabled` bit(1) NOT NULL DEFAULT b'1' COMMENT '是否开启积分体系',
  `daily_login_points` int NOT NULL DEFAULT 5 COMMENT '每日登录积分',
  `streak_cycle_days` int NOT NULL DEFAULT 7 COMMENT '连续签到奖励周期（天）',
  `streak7_bonus_points` int NOT NULL DEFAULT 20 COMMENT '连签满一个周期额外奖励积分',
  `practice_question_points` int NOT NULL DEFAULT 2 COMMENT '练习时每作答一题获得的积分',
  `practice_correct_points` int NOT NULL DEFAULT 3 COMMENT '练习时每答对一题额外获得的积分',
  `exam_submit_points` int NOT NULL DEFAULT 10 COMMENT '考试交卷参与积分',
  `exam_pass_bonus_points` int NOT NULL DEFAULT 30 COMMENT '考试达到及格分额外奖励积分',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '考试积分配置表';

-- 默认积分配置（幂等：已存在 id=1 时不覆盖管理端修改）
INSERT INTO `exam_point_config` (`id`, `enabled`, `daily_login_points`, `streak_cycle_days`, `streak7_bonus_points`, `practice_question_points`, `practice_correct_points`, `exam_submit_points`, `exam_pass_bonus_points`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`)
VALUES (1, b'1', 5, 7, 20, 2, 3, 10, 30, 'admin', '2026-12-30 12:00:00', 'admin', '2026-12-30 12:00:00', b'0', 1)
ON DUPLICATE KEY UPDATE `id` = VALUES(`id`);

-- ----------------------------
-- 14. 学员档案（邮箱验证码登录用户的扩展信息：简介、总积分、连签）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `exam_learner_profile`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '档案编号',
  `user_id` bigint NOT NULL COMMENT '学员用户编号，关联 system_users.id',
  `introduction` varchar(500) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '个人简介',
  `total_points` int NOT NULL DEFAULT 0 COMMENT '累计总积分',
  `continuous_days` int NOT NULL DEFAULT 0 COMMENT '连续签到天数',
  `last_login_date` date NULL DEFAULT NULL COMMENT '最近一次登录日期',
  `last_reward_date` date NULL DEFAULT NULL COMMENT '最近一次发放每日登录积分的日期',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_last_reward_date`(`last_reward_date` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '考试学员档案表';

-- ----------------------------
-- 15. 积分流水（每一笔积分变动；uk_user_biz_type 保证同一业务幂等发放）
-- ----------------------------
CREATE TABLE IF NOT EXISTS `exam_point_record`  (
  `id` bigint NOT NULL AUTO_INCREMENT COMMENT '流水编号',
  `user_id` bigint NOT NULL COMMENT '学员用户编号，关联 system_users.id',
  `change_points` int NOT NULL DEFAULT 0 COMMENT '积分变动值（正数为获得，负数为扣减）',
  `balance_after` int NOT NULL DEFAULT 0 COMMENT '变动后积分余额',
  `type` varchar(32) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '积分类型（daily_login 每日登录 / streak_bonus 连签奖励 / practice 练习 / exam 考试 / exam_pass 考试通过 / admin_adjust 管理调整）',
  `biz_id` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '业务编号（如 daily:2026-12-30、practice:1001、exam:1002、pass:1002）',
  `title` varchar(128) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NOT NULL DEFAULT '' COMMENT '流水标题',
  `remark` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT NULL COMMENT '备注',
  `creator` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '创建者',
  `create_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `updater` varchar(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci NULL DEFAULT '' COMMENT '更新者',
  `update_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  `deleted` bit(1) NOT NULL DEFAULT b'0' COMMENT '是否删除',
  `tenant_id` bigint NOT NULL DEFAULT 0 COMMENT '租户编号',
  PRIMARY KEY (`id`) USING BTREE,
  UNIQUE INDEX `uk_user_biz_type`(`user_id` ASC, `type` ASC, `biz_id` ASC, `tenant_id` ASC) USING BTREE,
  INDEX `idx_user_id`(`user_id` ASC) USING BTREE,
  INDEX `idx_type_create_time`(`type` ASC, `create_time` ASC) USING BTREE
) ENGINE = InnoDB CHARACTER SET = utf8mb4 COLLATE = utf8mb4_unicode_ci COMMENT = '考试积分流水表';

-- ==========================================================================================
-- 二、字典数据（system_dict_type / system_dict_data）
--     幂等处理：先按字典类型精确删除，再插入
-- ==========================================================================================

DELETE FROM `system_dict_data` WHERE `dict_type` IN (
  'exam_question_type', 'exam_difficulty', 'exam_question_source', 'exam_paper_type',
  'exam_composition_mode', 'exam_subject_grade', 'exam_record_type', 'exam_record_status',
  'exam_practice_mode', 'exam_review_status', 'exam_show_answer_mode', 'exam_keyword_mode'
);
DELETE FROM `system_dict_type` WHERE `type` IN (
  'exam_question_type', 'exam_difficulty', 'exam_question_source', 'exam_paper_type',
  'exam_composition_mode', 'exam_subject_grade', 'exam_record_type', 'exam_record_status',
  'exam_practice_mode', 'exam_review_status', 'exam_show_answer_mode', 'exam_keyword_mode'
);

-- ----------------------------
-- 字典类型
-- ----------------------------
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试题目类型', 'exam_question_type', 0, '刷题考试 - 题目类型', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试题目难度', 'exam_difficulty', 0, '刷题考试 - 题目 / 试卷难度', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试题目来源', 'exam_question_source', 0, '刷题考试 - 题目来源', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试试卷类型', 'exam_paper_type', 0, '刷题考试 - 试卷类型', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试组卷方式', 'exam_composition_mode', 0, '刷题考试 - 组卷方式', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试科目级别', 'exam_subject_grade', 0, '刷题考试 - 科目级别（初级 / 中级 / 高级）', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试记录类型', 'exam_record_type', 0, '刷题考试 - 记录类型（考试 / 练习）', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试记录状态', 'exam_record_status', 0, '刷题考试 - 作答记录状态', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('练习模式', 'exam_practice_mode', 0, '刷题考试 - 练习模式', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('阅卷状态', 'exam_review_status', 0, '刷题考试 - 主观题阅卷状态', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('考试答案展示时机', 'exam_show_answer_mode', 0, '刷题考试 - 交卷后答案展示时机', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);
INSERT INTO `system_dict_type` (`name`, `type`, `status`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `deleted_time`) VALUES ('得分点匹配方式', 'exam_keyword_mode', 0, '刷题考试 - 主观题关键词评分匹配方式', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0', NULL);

-- ----------------------------
-- 字典数据：exam_question_type 题目类型
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '单选题', '1', 'exam_question_type', 0, 'primary', '', '四个选项中只有一个正确答案', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '多选题', '2', 'exam_question_type', 0, 'warning', '', '两个及以上正确答案，少选 / 错选均不得分', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '判断题', '3', 'exam_question_type', 0, 'info', '', '答案取值为 T（正确）/ F（错误）', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (4, '填空题', '4', 'exam_question_type', 0, 'info', '', '多个空使用 || 分隔，如：栈||队列', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (5, '案例材料', '5', 'exam_question_type', 0, 'info', '', '案例分析题的背景材料（容器题，分值等于各小问之和）', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (6, '案例小问', '6', 'exam_question_type', 0, 'danger', '', '案例分析题的具体小问，主观作答，支持关键词自动评分', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (7, '论文题', '7', 'exam_question_type', 0, 'danger', '', '软考高级论文题，主观作答，以人工阅卷为主', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_difficulty 难度
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '容易', '1', 'exam_difficulty', 0, 'success', '', '基础概念题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '中等', '2', 'exam_difficulty', 0, 'warning', '', '需要理解与简单计算', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '困难', '3', 'exam_difficulty', 0, 'danger', '', '综合应用与易错题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_question_source 题目来源
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '历年真题', '1', 'exam_question_source', 0, 'primary', '', '来自历年考试真题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '模拟试题', '2', 'exam_question_source', 0, 'success', '', '按考纲编写的模拟题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '教材习题', '3', 'exam_question_source', 0, 'info', '', '官方教材配套习题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (4, '自编题目', '4', 'exam_question_source', 0, 'warning', '', '后台自行录入的题目', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_paper_type 试卷类型
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '历年真题', '1', 'exam_paper_type', 0, 'primary', '', '按年份还原的真题卷', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '模拟试卷', '2', 'exam_paper_type', 0, 'success', '', '按考纲与真题风格组卷的模拟卷', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '章节练习', '3', 'exam_paper_type', 0, 'info', '', '按知识点章节组织的练习卷', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (4, '专项训练', '4', 'exam_paper_type', 0, 'warning', '', '按题型或薄弱点组织的专项卷', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (5, '每日一练', '5', 'exam_paper_type', 0, 'info', '', '每日自动推送的小练习', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_composition_mode 组卷方式
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '手动组卷', '1', 'exam_composition_mode', 0, 'primary', '', '在试卷中逐题挑选并设置分值', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '规则组卷', '2', 'exam_composition_mode', 0, 'success', '', '按知识点 / 题型 / 难度比例自动抽题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_subject_grade 科目级别
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '初级', '1', 'exam_subject_grade', 0, 'info', '', '如：程序员、网络管理员', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '中级', '2', 'exam_subject_grade', 0, 'warning', '', '如：软件设计师、系统集成项目管理工程师', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '高级', '3', 'exam_subject_grade', 0, 'danger', '', '如：系统架构设计师、信息系统项目管理师', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_record_type 记录类型
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '考试', '1', 'exam_record_type', 0, 'primary', '', '基于试卷的模拟考试 / 真题演练', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '练习', '2', 'exam_record_type', 0, 'success', '', '不生成试卷的直接刷题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_record_status 记录状态
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '作答中', '0', 'exam_record_status', 0, 'warning', '', '尚未交卷', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '待阅卷', '10', 'exam_record_status', 0, 'info', '', '已交卷，存在待人工复核的主观题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '已完成', '20', 'exam_record_status', 0, 'success', '', '已出分（含已阅卷）', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (4, '已过期', '30', 'exam_record_status', 0, 'danger', '', '超过截止时间未交卷', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_practice_mode 练习模式
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '章节练习', '1', 'exam_practice_mode', 0, 'primary', '', '按知识点章节顺序刷题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '随机练习', '2', 'exam_practice_mode', 0, 'success', '', '按科目 / 难度随机抽题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '真题练习', '3', 'exam_practice_mode', 0, 'info', '', '按真题年份刷题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (4, '错题重做', '4', 'exam_practice_mode', 0, 'warning', '', '从错题本抽取未掌握题目', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (5, '收藏练习', '5', 'exam_practice_mode', 0, 'danger', '', '从题目收藏中抽题', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_review_status 阅卷状态
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '无需阅卷', '0', 'exam_review_status', 0, 'info', '', '客观题自动判分', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '待阅卷', '10', 'exam_review_status', 0, 'warning', '', '主观题已完成自动评分，等待人工复核', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '已阅卷', '20', 'exam_review_status', 0, 'success', '', '人工复核完成', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_show_answer_mode 答案展示时机
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '交卷后立即显示', '1', 'exam_show_answer_mode', 0, 'success', '', '交卷即可查看答案与解析', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '考试结束后显示', '2', 'exam_show_answer_mode', 0, 'info', '', '统一考试场景，考试结束后才可查看', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '不显示答案', '3', 'exam_show_answer_mode', 0, 'danger', '', '仅出分，不展示答案与解析', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ----------------------------
-- 字典数据：exam_keyword_mode 得分点匹配方式
-- ----------------------------
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (1, '任一关键词命中', '1', 'exam_keyword_mode', 0, 'primary', '', '答案中出现任意一个关键词即得分', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (2, '全部关键词命中', '2', 'exam_keyword_mode', 0, 'warning', '', '答案中必须同时出现所有关键词才得分', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_dict_data` (`sort`, `label`, `value`, `dict_type`, `status`, `color_type`, `css_class`, `remark`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (3, '正则匹配', '3', 'exam_keyword_mode', 0, 'danger', '', '按正则表达式匹配答案', '1', '2026-12-30 00:00:00', '1', '2026-12-30 00:00:00', b'0');

-- ==========================================================================================
-- 三、管理端菜单（system_menu）
--     ID 段 25500 ~ 25599，避免与现有菜单冲突（现有最大 ID 为 25499）
--     说明：
--       1. admin 超级管理员默认拥有全部菜单，无需额外授权；
--       2. 普通租户如需使用，请在「系统管理 - 角色管理」中勾选，
--          或将下列菜单 ID 追加到 system_tenant_package.menu_ids 中；
--       3. 学员端（做题 / 考试 / 错题本）建议使用独立前台或 uni-app 实现，不占用管理端菜单。
-- ==========================================================================================

DELETE FROM `system_role_menu` WHERE `menu_id` BETWEEN 25500 AND 25699;
DELETE FROM `system_menu` WHERE `id` BETWEEN 25500 AND 25699;

-- 品牌化：默认租户名称由「芋道源码」改为「灵犀刷题」（与管理端 .env 的 VITE_APP_DEFAULT_LOGIN_TENANT 保持一致；按主键更新，可重复执行）
UPDATE `system_tenant` SET `name` = '灵犀刷题' WHERE `id` = 1 AND `deleted` = b'0';

-- 一级目录
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25500, '考试中心', '', 1, 60, 0, '/exam', 'ep:edit-pen', NULL, NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 页面菜单
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25501, '考试大类', 'exam:category:query', 2, 1, 25500, 'category', 'ep:collection-tag', 'exam/category/index', 'ExamCategory', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25502, '考试科目', 'exam:subject:query', 2, 2, 25500, 'subject', 'ep:notebook', 'exam/subject/index', 'ExamSubject', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25503, '知识点管理', 'exam:knowledge-point:query', 2, 3, 25500, 'knowledge-point', 'ep:connection', 'exam/knowledge-point/index', 'ExamKnowledgePoint', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25504, '题目管理', 'exam:question:query', 2, 4, 25500, 'question', 'ep:document', 'exam/question/index', 'ExamQuestion', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25505, '试卷管理', 'exam:paper:query', 2, 5, 25500, 'paper', 'ep:tickets', 'exam/paper/index', 'ExamPaper', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25506, '考试记录', 'exam:record:query', 2, 6, 25500, 'record', 'ep:list', 'exam/record/index', 'ExamRecord', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25507, '阅卷中心', 'exam:review:query', 2, 7, 25500, 'review', 'ep:edit', 'exam/review/index', 'ExamReview', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 按钮权限：考试大类
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25511, '考试大类查询', 'exam:category:query', 3, 1, 25501, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25512, '考试大类新增', 'exam:category:create', 3, 2, 25501, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25513, '考试大类修改', 'exam:category:update', 3, 3, 25501, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25514, '考试大类删除', 'exam:category:delete', 3, 4, 25501, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 按钮权限：考试科目
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25521, '考试科目查询', 'exam:subject:query', 3, 1, 25502, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25522, '考试科目新增', 'exam:subject:create', 3, 2, 25502, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25523, '考试科目修改', 'exam:subject:update', 3, 3, 25502, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25524, '考试科目删除', 'exam:subject:delete', 3, 4, 25502, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 按钮权限：知识点管理
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25531, '知识点查询', 'exam:knowledge-point:query', 3, 1, 25503, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25532, '知识点新增', 'exam:knowledge-point:create', 3, 2, 25503, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25533, '知识点修改', 'exam:knowledge-point:update', 3, 3, 25503, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25534, '知识点删除', 'exam:knowledge-point:delete', 3, 4, 25503, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 按钮权限：题目管理
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25541, '题目查询', 'exam:question:query', 3, 1, 25504, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25542, '题目新增', 'exam:question:create', 3, 2, 25504, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25543, '题目修改', 'exam:question:update', 3, 3, 25504, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25544, '题目删除', 'exam:question:delete', 3, 4, 25504, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25545, '题目导入', 'exam:question:import', 3, 5, 25504, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 按钮权限：试卷管理
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25551, '试卷查询', 'exam:paper:query', 3, 1, 25505, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25552, '试卷新增', 'exam:paper:create', 3, 2, 25505, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25553, '试卷修改', 'exam:paper:update', 3, 3, 25505, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25554, '试卷删除', 'exam:paper:delete', 3, 4, 25505, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25555, '试卷发布', 'exam:paper:publish', 3, 5, 25505, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 按钮权限：考试记录
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25561, '考试记录查询', 'exam:record:query', 3, 1, 25506, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25562, '考试记录删除', 'exam:record:delete', 3, 2, 25506, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25563, '考试记录导出', 'exam:record:export', 3, 3, 25506, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 按钮权限：阅卷中心
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25571, '阅卷查询', 'exam:review:query', 3, 1, 25507, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25572, '提交评分', 'exam:review:submit', 3, 2, 25507, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25573, '重新自动评分', 'exam:review:auto', 3, 3, 25507, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 我的错题本 / 我的收藏（学员视角页面，登录用户即可访问；后端未加按钮级权限）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25508, '我的错题本', '', 2, 8, 25500, 'wrong-question', 'ep:warning-filled', 'exam/wrongQuestion/index', 'ExamWrongQuestion', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25509, '我的收藏', '', 2, 9, 25500, 'favorite', 'ep:star-filled', 'exam/favorite/index', 'ExamFavorite', 0, b'1', b'1', b'1', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0');

-- 积分体系：积分配置 / 积分流水（sort 取 10、11，排在既有 9 个考试菜单之后）
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25600, '积分配置', 'exam:point-config:query', 2, 10, 25500, 'point-config', 'ep:coin', 'exam/point/config/index', 'ExamPointConfig', 0, b'1', b'1', b'1', 'admin', '2026-12-30 12:00:00', 'admin', '2026-12-30 12:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25601, '积分流水', 'exam:point-record:query', 2, 11, 25500, 'point-record', 'ep:gold-medal', 'exam/point/record/index', 'ExamPointRecord', 0, b'1', b'1', b'1', 'admin', '2026-12-30 12:00:00', 'admin', '2026-12-30 12:00:00', b'0');

-- 按钮权限：积分配置
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25610, '积分配置查询', 'exam:point-config:query', 3, 1, 25600, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 12:00:00', 'admin', '2026-12-30 12:00:00', b'0');
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25611, '积分配置修改', 'exam:point-config:update', 3, 2, 25600, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 12:00:00', 'admin', '2026-12-30 12:00:00', b'0');

-- 按钮权限：积分流水
INSERT INTO `system_menu` (`id`, `name`, `permission`, `type`, `sort`, `parent_id`, `path`, `icon`, `component`, `component_name`, `status`, `visible`, `keep_alive`, `always_show`, `creator`, `create_time`, `updater`, `update_time`, `deleted`) VALUES (25620, '积分流水查询', 'exam:point-record:query', 3, 1, 25601, '', '', '', NULL, 0, b'1', b'1', b'1', 'admin', '2026-12-30 12:00:00', 'admin', '2026-12-30 12:00:00', b'0');

-- ==========================================================================================
-- 四、示例数据（软考：软件设计师、系统架构设计师）
--     说明：
--       1. 科目与知识点为真实考纲结构，可直接在此基础上继续录入题目；
--       2. 题目为少量示例（单选 / 多选 / 案例材料 + 案例小问），带选项与解析，
--          案例小问已配置关键词得分点，可用于验证「自动关键词评分 + 人工复核」流程；
--       3. 试卷为演示用试卷，题量与分值不代表真实考试标准，后续可自行增删。
-- ==========================================================================================

-- ----------------------------
-- 4.1 考试大类（高考 / 考研先建为关闭状态，后续启用即可）
-- ----------------------------
INSERT INTO `exam_category` (`id`, `name`, `code`, `icon`, `description`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, '软件水平考试（软考）', 'ruankao', 'ep:monitor', '计算机技术与软件专业技术资格（水平）考试，覆盖初级、中级、高级各专业科目。', 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_category` (`id`, `name`, `code`, `icon`, `description`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2, '全国硕士研究生招生考试', 'kaoyan', 'ep:reading', '预留扩展：考研政治、英语、数学及各类专业课题库，当前未启用。', 2, 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_category` (`id`, `name`, `code`, `icon`, `description`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (3, '普通高等学校招生全国统一考试', 'gaokao', 'ep:school', '预留扩展：高考语文、数学、英语及选考科目题库，当前未启用。', 3, 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.2 考试科目
-- ----------------------------
INSERT INTO `exam_subject` (`id`, `category_id`, `name`, `code`, `grade`, `cover_url`, `description`, `question_count`, `paper_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 1, '软件设计师', 'ruankao-se', 2, NULL, '软考中级资格。考试科目：基础知识（上午，75 道单选题，满分 75 分）、应用技术（下午，案例分析，满分 75 分）。两科均达到 45 分及以上为合格。', 7, 1, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_subject` (`id`, `category_id`, `name`, `code`, `grade`, `cover_url`, `description`, `question_count`, `paper_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2, 1, '系统架构设计师', 'ruankao-sa', 3, NULL, '软考高级资格。考试科目：综合知识（上午，75 道单选题，满分 75 分）、案例分析（下午，满分 75 分）、论文（满分 75 分）。三科均达到 45 分及以上为合格。', 5, 1, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.3 知识点：软件设计师
--     编号段 1001 ~ 1099，一级知识点 parent_id = 0
-- ----------------------------
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1001, 1, 0, '计算机组成与体系结构', 'se-co', 1, '1001', '数据的表示、运算器与控制器、存储系统、流水线等硬件基础知识。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1011, 1, 1001, '数据表示', 'se-co-data', 2, '1001,1011', '原码、反码、补码、移码，浮点数表示与精度。', 1, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1012, 1, 1001, '计算机体系结构', 'se-co-arch', 2, '1001,1012', 'CISC 与 RISC、指令流水线、并行处理。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1013, 1, 1001, '存储系统', 'se-co-store', 2, '1001,1013', 'Cache、主存、辅存层次结构，命中率与平均访问时间。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1002, 1, 0, '操作系统', 'se-os', 1, '1002', '进程与线程、存储管理、文件管理、设备管理。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1021, 1, 1002, '进程管理', 'se-os-process', 2, '1002,1021', '进程状态转换、同步与互斥、PV 操作、死锁。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1022, 1, 1002, '存储管理', 'se-os-memory', 2, '1002,1022', '分页、分段、段页式、页面置换算法、虚拟存储。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1023, 1, 1002, '文件管理', 'se-os-file', 2, '1002,1023', '文件目录、索引结构、空闲空间管理。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1024, 1, 1002, '设备管理', 'se-os-device', 2, '1002,1024', 'I/O 控制方式、缓冲技术、SPOOLing 系统。', 0, 4, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1003, 1, 0, '数据结构与算法', 'se-ds', 1, '1003', '线性表、树、图、排序与查找算法及复杂度分析。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1031, 1, 1003, '线性表', 'se-ds-list', 2, '1003,1031', '顺序表、链表、栈与队列的应用。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1032, 1, 1003, '树与二叉树', 'se-ds-tree', 2, '1003,1032', '二叉树性质、遍历、哈夫曼树、二叉排序树与平衡树。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1033, 1, 1003, '图', 'se-ds-graph', 2, '1003,1033', '图的存储、遍历、最小生成树、最短路径、拓扑排序。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1034, 1, 1003, '排序算法', 'se-ds-sort', 2, '1003,1034', '插入、交换、选择、归并、基数排序的时间复杂度与稳定性。', 1, 4, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1035, 1, 1003, '查找算法', 'se-ds-search', 2, '1003,1035', '顺序查找、折半查找、散列表查找与冲突处理。', 0, 5, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1004, 1, 0, '数据库系统', 'se-db', 1, '1004', '关系模型、SQL、事务与并发控制、数据库设计。', 0, 4, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1041, 1, 1004, '关系模型与规范化', 'se-db-nf', 2, '1004,1041', '关系代数、函数依赖、1NF ~ BCNF 判定与模式分解。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1042, 1, 1004, 'SQL 语言', 'se-db-sql', 2, '1004,1042', 'DDL、DML、DCL、视图、索引、存储过程与触发器。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1043, 1, 1004, '事务与并发控制', 'se-db-tx', 2, '1004,1043', 'ACID、并发异常、封锁协议、隔离级别。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1005, 1, 0, '软件工程', 'se-se', 1, '1005', '过程模型、需求工程、系统设计、测试与维护、项目管理。', 0, 5, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1051, 1, 1005, '软件过程模型', 'se-se-process', 2, '1005,1051', '瀑布、原型、增量、螺旋、敏捷与统一过程。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1052, 1, 1005, '需求工程', 'se-se-require', 2, '1005,1052', '需求获取、需求分析、需求规格说明与需求变更管理。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1053, 1, 1005, '软件测试', 'se-se-test', 2, '1005,1053', '测试方法、测试阶段、白盒与黑盒测试、回归测试。', 1, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1054, 1, 1005, '软件维护', 'se-se-maintain', 2, '1005,1054', '改正性、适应性、完善性、预防性维护。', 0, 4, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1006, 1, 0, '面向对象技术', 'se-oo', 1, '1006', '面向对象概念、UML 建模、设计模式。', 0, 6, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1061, 1, 1006, 'UML', 'se-oo-uml', 2, '1006,1061', '用例图、类图、序列图、状态图、活动图的语义与关系。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1062, 1, 1006, '设计模式', 'se-oo-pattern', 2, '1006,1062', '创建型、结构型、行为型模式及其适用场景。', 4, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1007, 1, 0, '程序设计语言', 'se-pl', 1, '1007', '语言基础、编译与解释、文法与自动机。', 0, 7, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1071, 1, 1007, '编译原理', 'se-pl-compile', 2, '1007,1071', '词法分析、语法分析、语义分析、代码优化。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1008, 1, 0, '网络与信息安全', 'se-net', 1, '1008', 'OSI 与 TCP/IP 模型、协议、网络安全与加密技术。', 0, 8, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1081, 1, 1008, '网络体系结构', 'se-net-arch', 2, '1008,1081', '分层模型、常用协议、IP 地址与子网划分。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1082, 1, 1008, '信息安全', 'se-net-security', 2, '1008,1082', '对称与非对称加密、数字签名、防火墙、常见攻击与防护。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1009, 1, 0, '标准化与知识产权', 'se-std', 1, '1009', '标准化组织、标准类型、著作权与专利权保护。', 0, 9, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1010, 1, 0, '专业英语', 'se-en', 1, '1010', '计算机领域英文阅读与专业术语理解。', 0, 10, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.4 知识点：系统架构设计师
--     编号段 2001 ~ 2099
-- ----------------------------
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2001, 2, 0, '系统架构设计基础', 'sa-base', 1, '2001', '架构定义、架构风格、架构评估与架构描述语言。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2011, 2, 2001, '架构风格', 'sa-base-style', 2, '2001,2011', '分层、管道-过滤器、事件驱动、微内核、面向服务等风格及适用场景。', 1, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2012, 2, 2001, '架构评估', 'sa-base-eval', 2, '2001,2012', 'ATAM、SAAM 评估方法，敏感点、权衡点、风险与非风险。', 1, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2013, 2, 2001, '架构描述语言', 'sa-base-adl', 2, '2001,2013', 'ADL 的组成要素与常见架构描述方法。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2002, 2, 0, '系统质量属性', 'sa-quality', 1, '2002', '性能、可用性、安全性、可修改性等质量属性的度量与设计策略。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2021, 2, 2002, '性能', 'sa-quality-perf', 2, '2002,2021', '响应时间、吞吐量、并发与资源利用率。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2022, 2, 2002, '可用性', 'sa-quality-avail', 2, '2002,2022', '故障检测、恢复、冗余、心跳与集群。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2023, 2, 2002, '安全性', 'sa-quality-sec', 2, '2002,2023', '认证、授权、加密、审计与抗攻击设计。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2024, 2, 2002, '可修改性', 'sa-quality-mod', 2, '2002,2024', '模块化、信息隐藏、接口抽象与可扩展设计。', 0, 4, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2003, 2, 0, '系统建模与设计', 'sa-model', 1, '2003', '面向对象建模、结构化分析与设计方法。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2031, 2, 2003, '面向对象建模', 'sa-model-oo', 2, '2003,2031', '用例模型、分析模型、设计模型与 UML 图。', 0, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2032, 2, 2003, '结构化设计', 'sa-model-sa', 2, '2003,2032', '数据流图、模块结构图、耦合与内聚。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2004, 2, 0, '分布式系统架构', 'sa-dist', 1, '2004', '微服务、中间件、云原生与分布式数据一致性。', 0, 4, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2041, 2, 2004, '微服务架构', 'sa-dist-ms', 2, '2004,2041', '服务拆分、注册发现、网关、配置中心、服务治理与数据一致性。', 3, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2042, 2, 2004, '中间件', 'sa-dist-mw', 2, '2004,2042', '消息中间件、缓存、负载均衡、分布式事务中间件。', 0, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2043, 2, 2004, '云原生', 'sa-dist-cloud', 2, '2004,2043', '容器、编排、服务网格与不可变基础设施。', 0, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2005, 2, 0, '系统可靠性设计', 'sa-reliability', 1, '2005', '可靠性指标、冗余设计、容错与故障恢复。', 0, 5, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2006, 2, 0, '系统安全设计', 'sa-security', 1, '2006', '安全体系、等保要求、身份认证与数据安全。', 0, 6, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2007, 2, 0, '项目管理与架构演进', 'sa-pm', 1, '2007', '进度与成本管理、技术债务、架构演进与治理。', 0, 7, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_knowledge_point` (`id`, `subject_id`, `parent_id`, `name`, `code`, `depth`, `path`, `description`, `question_count`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2008, 2, 0, '论文写作', 'sa-essay', 1, '2008', '论文选题、摘要、正文结构与项目实践素材组织。', 0, 8, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.5 题目：软件设计师
--     Q1 单选（数据表示）、Q2 单选（排序算法）、Q3 单选（设计模式）、
--     Q4 多选（软件测试）、Q5 案例材料（含 Q5-1、Q5-2 两个小问）
-- ----------------------------
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 1, 1011, 0, 1, 2, '<p>采用 8 位补码表示带符号整数时，十进制数 -128 的补码表示是（　）。</p>', 'A', '<p>8 位补码的表示范围是 -128 ~ +127。其中 -128 的补码为 1000 0000，-1 的补码为 1111 1111，0 的补码为 0000 0000。需要注意 -128 没有对应的原码和反码表示，这是补码比原码多表示一个负数的典型考点。</p>', 1.00, 1, 2024, '2024 年上半年 上午卷（示例改编）', '软考中级,数据表示,高频考点', b'0', 0, 0, 0.00, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2, 1, 1034, 0, 1, 2, '<p>下列排序算法中，既是稳定排序、又在最坏情况下时间复杂度为 O(n log n) 的是（　）。</p>', 'C', '<p>归并排序是稳定排序，最好、最坏、平均时间复杂度均为 O(n log n)，但需要 O(n) 的辅助空间。快速排序与堆排序不稳定，最坏情况为 O(n²)；希尔排序不稳定，时间复杂度依赖增量序列。</p>', 1.00, 2, NULL, NULL, '软考中级,排序算法', b'0', 0, 0, 0.00, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (3, 1, 1062, 0, 1, 2, '<p>某系统需要在运行时动态地为一个对象添加额外职责，且不希望因使用继承而导致子类数量急剧膨胀，此时最适宜采用的设计模式是（　）。</p>', 'A', '<p>装饰器模式（Decorator）通过组合而非继承，在运行时动态地为对象添加职责，可有效避免子类膨胀。适配器模式解决接口不兼容问题；观察者模式用于一对多的依赖通知；工厂方法模式用于对象创建。</p>', 1.00, 2, NULL, NULL, '软考中级,设计模式', b'0', 0, 0, 0.00, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (4, 1, 1053, 0, 2, 2, '<p>关于软件测试，下列说法正确的有（　）。</p>', 'ABD', '<p>A 正确：语句覆盖、判定覆盖、条件覆盖等均属于白盒测试的覆盖准则。B 正确：等价类划分、边界值分析、因果图均属于黑盒测试方法。C 错误：单元测试一般由开发人员在编码阶段完成，系统测试才由独立测试团队执行。D 正确：回归测试的目的是确认修改未引入新的缺陷、原有功能仍然正常。</p>', 2.00, 2, NULL, NULL, '软考中级,软件测试', b'0', 0, 0, 0.00, 4, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (5, 1, 1062, 0, 5, 3, '<p>【说明】</p><p>某高校拟建设一套图书管理系统，主要需求如下：</p><p>（1）读者可通过浏览器或手机随时查询馆藏、预约图书、查看本人借阅记录；</p><p>（2）馆员需要完成图书入库、编目、借还处理与超期罚金计算；</p><p>（3）系统需与学校统一身份认证平台对接，并按角色分配功能权限；</p><p>（4）系统上线后需支持功能扩展，例如新增电子资源管理、读者荐购等模块，且升级时不影响正在使用的读者。</p><p>【问题】请结合上述需求回答下列问题。</p>', NULL, '<p>本题为案例分析题，重点考查架构风格选择与可修改性设计。评分时按得分点关键词自动给出参考分，最终以人工复核为准。</p>', 12.00, 2, NULL, NULL, '软考中级,案例分析,设计模式', b'0', 0, 0, 0.00, 5, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (6, 1, 1062, 5, 6, 2, '<p>问题 1：从读者使用方式的角度，指出该系统更适合采用 B/S 还是 C/S 架构，并说明理由。（6 分）</p>', '<p>应采用 B/S 架构。理由：读者通过浏览器或手机即可访问，客户端零安装、免维护；系统升级只需更新服务端，读者无需重新部署客户端；跨平台访问方便，符合随时查询馆藏与预约图书的需求。</p>', '<p>评分要点：先明确给出 B/S 架构（3 分），再从免安装、易升级、跨平台、维护成本低等角度说明理由（3 分）。</p>', 6.00, 2, NULL, NULL, '软考中级,案例分析,架构风格', b'1', 0, 0, 0.00, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (7, 1, 1062, 5, 6, 3, '<p>问题 2：针对需求（4）提出的可扩展性要求，说明该系统设计时可以采取的两项措施。（6 分）</p>', '<p>（1）采用分层架构，将表示层、业务逻辑层、数据访问层分离，新增模块时只扩展对应层次；（2）面向接口编程，对认证、权限、日志等通用能力进行抽象，降低模块之间耦合；（3）将业务规则参数化、配置化，新增电子资源管理等模块时通过配置或插件方式接入。</p>', '<p>评分要点：每答出一项措施得 3 分，需体现分层、模块化、接口抽象、松耦合、配置化等可修改性设计思想。</p>', 6.00, 2, NULL, NULL, '软考中级,案例分析,可修改性', b'1', 0, 0, 0.00, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.6 题目：系统架构设计师
--     Q8 单选（架构评估）、Q9 单选（架构风格）、Q10 案例材料（含 Q10-1、Q10-2 两个小问）
-- ----------------------------
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (8, 2, 2012, 0, 1, 2, '<p>在 ATAM（体系结构权衡分析方法）中，评估活动的核心关注点是（　）。</p>', 'B', '<p>ATAM 通过场景驱动的方式分析体系结构对多个质量属性（性能、可用性、安全性、可修改性等）的满足程度，并识别质量属性之间的权衡点（Trade-off）与敏感点（Sensitivity Point），因此核心关注点是质量属性及其权衡。</p>', 1.00, 1, 2023, '2023 年下半年 综合知识（示例改编）', '软考高级,架构评估,ATAM', b'0', 0, 0, 0.00, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (9, 2, 2011, 0, 1, 2, '<p>管道-过滤器（Pipe and Filter）架构风格的主要优点是（　）。</p>', 'B', '<p>管道-过滤器风格将处理过程分解为一系列相互独立的过滤器，通过管道传递数据，因此过滤器可独立开发、复用与替换，并可并行或流水线执行。其缺点是不适合交互式应用，且难以维护全局状态。</p>', 1.00, 2, NULL, NULL, '软考高级,架构风格', b'0', 0, 0, 0.00, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (10, 2, 2041, 0, 5, 3, '<p>【说明】</p><p>某电商平台原有单体系统在促销期间频繁出现响应超时与数据库连接耗尽问题。公司决定将系统重构为微服务架构，按商品、订单、库存、支付、用户等业务域拆分服务，每个服务独立部署并拥有独立数据库；服务之间通过 REST 与消息队列通信；同时引入服务注册发现、配置中心和链路追踪组件。</p><p>【问题】请结合上述说明回答下列问题。</p>', NULL, '<p>本题考查微服务架构下的质量属性权衡与分布式数据一致性方案，评分按得分点关键词给出参考分，最终以人工复核为准。</p>', 15.00, 2, NULL, NULL, '软考高级,微服务,案例分析', b'0', 0, 0, 0.00, 3, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (11, 2, 2041, 10, 6, 3, '<p>问题 1：说明该系统采用微服务架构后需要重点关注的两项质量属性，并分别简述原因。（8 分）</p>', '<p>性能与可用性。性能方面：服务拆分后调用链变长，需要关注响应时间、吞吐量与单服务瓶颈，可通过缓存、异步化与限流保障。可用性方面：服务实例增多后局部故障概率上升，需要通过服务熔断、降级、限流与多实例部署保证整体可用。</p>', '<p>评分要点：每项质量属性 4 分，需写出属性名称（性能、可用性、可修改性、安全性等均可）并结合微服务特点说明原因。</p>', 8.00, 2, NULL, NULL, '软考高级,微服务,质量属性', b'1', 0, 0, 0.00, 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question` (`id`, `subject_id`, `knowledge_point_id`, `parent_id`, `type`, `difficulty`, `content`, `answer`, `analysis`, `score`, `source`, `source_year`, `source_paper`, `tags`, `auto_score_enable`, `answer_count`, `correct_count`, `correct_rate`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (12, 2, 2041, 10, 6, 3, '<p>问题 2：订单服务与库存服务拆分后各拥有独立数据库，请给出两种保证二者数据最终一致性的方案，并简要说明其原理。（7 分）</p>', '<p>（1）基于消息队列的最终一致性：订单服务在本地事务中写入订单并发送扣减库存消息，库存服务消费消息后扣减库存，失败则重试，配合本地消息表保证消息不丢失；（2）基于 Saga 或 TCC 的补偿事务：将跨服务操作拆分为多个本地事务，任一步失败则按相反顺序执行补偿操作（如释放库存、取消订单），从而实现最终一致。</p>', '<p>评分要点：方案一（消息队列 / 可靠消息最终一致）4 分，方案二（TCC / Saga / 补偿事务 / 本地消息表）3 分，均需说明基本原理。</p>', 7.00, 2, NULL, NULL, '软考高级,微服务,分布式事务', b'1', 0, 0, 0.00, 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.7 题目选项
-- ----------------------------
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 1, 'A', '<p>1000 0000</p>', b'1', 1, '正确。-128 的补码为 1000 0000。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2, 1, 'B', '<p>1111 1111</p>', b'0', 2, '错误。1111 1111 是 -1 的补码。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (3, 1, 'C', '<p>0000 0000</p>', b'0', 3, '错误。0000 0000 是 0 的补码。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (4, 1, 'D', '<p>1000 0001</p>', b'0', 4, '错误。1000 0001 是 -127 的补码。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (5, 2, 'A', '<p>快速排序</p>', b'0', 1, '错误。不稳定，最坏情况时间复杂度为 O(n²)。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (6, 2, 'B', '<p>希尔排序</p>', b'0', 2, '错误。不稳定，时间复杂度依赖增量序列。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (7, 2, 'C', '<p>归并排序</p>', b'1', 3, '正确。稳定排序，最坏时间复杂度 O(n log n)。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (8, 2, 'D', '<p>堆排序</p>', b'0', 4, '错误。不稳定，最坏时间复杂度 O(n log n) 但稳定不成立。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (9, 3, 'A', '<p>装饰器模式</p>', b'1', 1, '正确。通过组合在运行时动态添加职责，避免子类膨胀。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (10, 3, 'B', '<p>适配器模式</p>', b'0', 2, '错误。适配器用于转换接口，使原本不兼容的类可以协同工作。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (11, 3, 'C', '<p>观察者模式</p>', b'0', 3, '错误。观察者用于对象间一对多的依赖通知。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (12, 3, 'D', '<p>工厂方法模式</p>', b'0', 4, '错误。工厂方法用于对象创建，不解决职责动态扩展问题。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (13, 4, 'A', '<p>语句覆盖属于白盒测试的覆盖准则</p>', b'1', 1, '正确。语句覆盖、判定覆盖、条件覆盖均属白盒测试覆盖准则。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (14, 4, 'B', '<p>边界值分析法属于黑盒测试方法</p>', b'1', 2, '正确。边界值分析、等价类划分均属黑盒测试方法。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (15, 4, 'C', '<p>单元测试通常由独立测试团队在系统集成完成后进行</p>', b'0', 3, '错误。单元测试一般由开发人员在编码阶段完成。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (16, 4, 'D', '<p>回归测试用于验证修改后原有功能未被破坏</p>', b'1', 4, '正确。回归测试用于确认修改未引入新缺陷。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (17, 8, 'A', '<p>源代码的编码规范</p>', b'0', 1, '错误。编码规范属于实现细节，不是架构评估关注点。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (18, 8, 'B', '<p>系统的质量属性及其相互之间的权衡点</p>', b'1', 2, '正确。ATAM 的核心是质量属性分析与权衡点识别。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (19, 8, 'C', '<p>项目进度与人力成本</p>', b'0', 3, '错误。进度与成本属于项目管理范畴。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (20, 8, 'D', '<p>开发团队的技能水平</p>', b'0', 4, '错误。团队技能属于组织因素，不是评估核心。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (21, 9, 'A', '<p>支持复杂的交互式用户界面</p>', b'0', 1, '错误。管道-过滤器不适合交互式应用。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (22, 9, 'B', '<p>过滤器之间可以独立复用，并易于并行执行</p>', b'1', 2, '正确。过滤器独立、可复用、可流水线并行。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (23, 9, 'C', '<p>能够保证全局数据状态的一致性</p>', b'0', 3, '错误。该风格难以维护全局状态。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_option` (`id`, `question_id`, `option_key`, `content`, `is_correct`, `sort`, `analysis`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (24, 9, 'D', '<p>天然支持分布式事务处理</p>', b'0', 4, '错误。分布式事务需由专门机制保障，与该风格无直接关系。', 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.8 主观题得分点（关键词自动评分规则）
--     对应案例小问：6、7（软件设计师），11、12（系统架构设计师）
-- ----------------------------
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 6, '明确给出应采用 B/S 架构', 'B/S,B/S架构,浏览器/服务器,浏览器服务器', 1, 3.00, b'1', 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2, 6, '说明 B/S 架构的理由：免安装、易升级、跨平台', '免安装,无需安装,易于升级,升级方便,跨平台,维护成本低,零安装', 1, 3.00, b'0', 2, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (3, 7, '措施一：分层 / 模块化设计', '分层,模块化,高内聚,低耦合,解耦,模块划分', 1, 3.00, b'0', 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (4, 7, '措施二：接口抽象 / 设计模式 / 配置化扩展', '接口,抽象,设计模式,配置化,参数化,插件,松耦合,依赖倒置', 1, 3.00, b'0', 2, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (5, 11, '质量属性一：性能及其原因', '性能,响应时间,吞吐量,并发,瓶颈,缓存,异步', 1, 4.00, b'0', 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (6, 11, '质量属性二：可用性及其原因', '可用性,可靠性,容错,熔断,降级,限流,冗余,多实例,故障', 1, 4.00, b'0', 2, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (7, 12, '方案一：消息队列 / 可靠消息最终一致性', '消息队列,MQ,最终一致性,异步,本地消息表,重试', 1, 4.00, b'0', 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_question_point` (`id`, `question_id`, `content`, `keywords`, `keyword_mode`, `score`, `must_hit`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (8, 12, '方案二：TCC / Saga / 补偿事务', 'TCC,Saga,补偿,分布式事务,两阶段,回滚', 1, 3.00, b'0', 2, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.9 试卷
--     演示用试卷：题目与分值仅用于验证组卷、作答、评分流程
-- ----------------------------
INSERT INTO `exam_paper` (`id`, `category_id`, `subject_id`, `name`, `type`, `year`, `duration`, `full_score`, `pass_score`, `question_count`, `difficulty`, `composition_mode`, `rules`, `shuffle_question`, `shuffle_option`, `show_answer_mode`, `publish_time`, `exam_count`, `description`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 1, 1, '[示例] 软件设计师 2026 年上半年模拟试卷（一）', 2, 2026, 150, 17.00, 10.00, 5, 2, 1, NULL, b'0', b'0', 1, '2026-12-30 00:00:00', 0, '示例试卷：仅包含 3 道单选题、1 道多选题与 1 道案例分析题，用于验证组卷、作答与评分流程，题量与分值不代表真实考试标准。', 1, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper` (`id`, `category_id`, `subject_id`, `name`, `type`, `year`, `duration`, `full_score`, `pass_score`, `question_count`, `difficulty`, `composition_mode`, `rules`, `shuffle_question`, `shuffle_option`, `show_answer_mode`, `publish_time`, `exam_count`, `description`, `sort`, `status`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2, 1, 2, '[示例] 系统架构设计师 2026 年上半年模拟试卷（一）', 2, 2026, 150, 17.00, 10.00, 3, 3, 1, NULL, b'0', b'0', 1, '2026-12-30 00:00:00', 0, '示例试卷：仅包含 2 道单选题与 1 道案例分析题，用于验证组卷、作答与评分流程，题量与分值不代表真实考试标准。', 2, 0, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

-- ----------------------------
-- 4.10 试卷题目
-- ----------------------------
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (1, 1, 1, 1.00, '单项选择题', 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (2, 1, 2, 1.00, '单项选择题', 2, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (3, 1, 3, 1.00, '单项选择题', 3, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (4, 1, 4, 2.00, '多项选择题', 4, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (5, 1, 5, 12.00, '案例分析题', 5, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (6, 2, 8, 1.00, '单项选择题', 1, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (7, 2, 9, 1.00, '单项选择题', 2, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);
INSERT INTO `exam_paper_question` (`id`, `paper_id`, `question_id`, `score`, `section`, `sort`, `creator`, `create_time`, `updater`, `update_time`, `deleted`, `tenant_id`) VALUES (8, 2, 10, 15.00, '案例分析题', 3, 'admin', '2026-12-30 00:00:00', 'admin', '2026-12-30 00:00:00', b'0', 1);

SET FOREIGN_KEY_CHECKS = 1;

-- ==========================================================================================
-- 五、执行后自查（可直接复制执行）
-- ==========================================================================================
-- 1. 表数量（应返回 12）
-- SELECT COUNT(*) FROM information_schema.tables
--  WHERE table_schema = DATABASE() AND table_name LIKE 'exam\_%';
--
-- 2. 菜单是否挂载正确（应返回 36 行：1 目录 + 7 页面 + 28 按钮）
-- SELECT COUNT(*) FROM system_menu WHERE id BETWEEN 25500 AND 25599;
--
-- 3. 字典是否写入（应返回 12 个类型）
-- SELECT COUNT(DISTINCT dict_type) FROM system_dict_data WHERE dict_type LIKE 'exam\_%';
--
-- 4. 试卷总分与题目分值合计是否一致（两行均应为 0）
-- SELECT p.id, p.name, p.full_score, SUM(pq.score) AS sum_score
--   FROM exam_paper p JOIN exam_paper_question pq ON pq.paper_id = p.id
--  GROUP BY p.id, p.name, p.full_score
-- HAVING p.full_score <> sum_score;
--
-- 5. 案例材料题分值是否等于其小问分值之和（应为空）
-- SELECT q.id, q.score, SUM(c.score) AS child_score
--   FROM exam_question q JOIN exam_question c ON c.parent_id = q.id
--  WHERE q.type = 5
--  GROUP BY q.id, q.score
-- HAVING q.score <> child_score;
-- ==========================================================================================


