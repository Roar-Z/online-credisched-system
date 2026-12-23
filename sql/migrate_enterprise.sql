-- ============================================================
-- 企业级管理后台增强脚本（在 migrate_admin.sql 之后执行）
-- 内容：系统设置、组织架构、公告草稿/置顶/已读、通知模板、选课时间戳
-- 约束：不改动原有业务表 user / course / elective / notice 的结构与字段，
--       新增属性统一落在扩展表 user_org / course_org / elective_time / notice_meta，
--       业务查询通过 LEFT JOIN 关联；脚本可重复执行。
-- ============================================================
USE course_selection;
SET NAMES utf8mb4;

-- 1. 系统设置（单行配置）
CREATE TABLE IF NOT EXISTS system_setting (
    id            INT          NOT NULL,
    elective_open TINYINT      NOT NULL DEFAULT 1 COMMENT '选课开关：1开放 0关闭',
    term_start    DATE         NOT NULL COMMENT '学期开始日期',
    term_end      DATE         NOT NULL COMMENT '学期结束日期',
    min_credits   INT          NOT NULL DEFAULT 8 COMMENT '最低修读学分',
    max_credits   INT          NOT NULL DEFAULT 11 COMMENT '每学期学分上限',
    max_courses   INT          NOT NULL DEFAULT 5 COMMENT '每学期选课门数上限',
    updated_by    VARCHAR(20)  NOT NULL DEFAULT '',
    update_time   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id)
) ENGINE = InnoDB COMMENT = '系统设置表（单行配置）';

INSERT IGNORE INTO system_setting (id, elective_open, term_start, term_end, min_credits, max_credits, max_courses)
VALUES (1, 1, '2026-09-01', '2027-01-31', 8, 11, 5);

-- 2. 组织架构：院系 / 专业 / 班级
CREATE TABLE IF NOT EXISTS org_unit (
    id        BIGINT      NOT NULL AUTO_INCREMENT COMMENT '组织编号',
    name      VARCHAR(40) NOT NULL COMMENT '组织名称',
    type      CHAR(1)     NOT NULL COMMENT '1院系 2专业 3班级',
    parent_id BIGINT      NULL COMMENT '上级组织：专业挂院系，班级挂专业',
    sort      INT         NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    KEY idx_org_parent (parent_id)
) ENGINE = InnoDB COMMENT = '组织架构表（院系 / 专业 / 班级）';

INSERT IGNORE INTO org_unit (id, name, type, parent_id, sort) VALUES
(1, '计算机学院', '1', NULL, 1),
(2, '经济管理学院', '1', NULL, 2),
(3, '软件工程', '2', 1, 1),
(4, '计算机科学与技术', '2', 1, 2),
(5, '信息管理与信息系统', '2', 2, 1),
(6, '软件 2301 班', '3', 3, 1),
(7, '软件 2302 班', '3', 3, 2),
(8, '计科 2301 班', '3', 4, 1),
(9, '信管 2301 班', '3', 5, 1);
-- 3. 扩展表：账号归属组织（不改动 user 表结构）
CREATE TABLE IF NOT EXISTS user_org (
    username VARCHAR(20) NOT NULL,
    org_id   BIGINT      NOT NULL,
    PRIMARY KEY (username, org_id),
    KEY idx_user_org (org_id)
) ENGINE = InnoDB COMMENT = '账号组织归属扩展表（教师可挂多个院系/专业/班级，学生挂单个班级）';

-- 4. 扩展表：课程开课院系（不改动 course 表结构）
CREATE TABLE IF NOT EXISTS course_org (
    course_id CHAR(6) NOT NULL,
    org_id    BIGINT  NOT NULL,
    PRIMARY KEY (course_id),
    KEY idx_course_org (org_id)
) ENGINE = InnoDB COMMENT = '课程开课院系扩展表';

-- 5. 扩展表：选课时间（不改动 elective 表结构）
CREATE TABLE IF NOT EXISTS elective_time (
    username    VARCHAR(20) NOT NULL,
    course_id   CHAR(6)     NOT NULL,
    choose_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '选课时间',
    PRIMARY KEY (username, course_id)
) ENGINE = InnoDB COMMENT = '选课时间扩展表（用于选课趋势统计）';

-- 6. 扩展表：公告草稿 / 置顶 / 可见范围 / 班级通知对象（不改动 notice 表结构）
CREATE TABLE IF NOT EXISTS notice_meta (
    notice_id     BIGINT      NOT NULL,
    status        CHAR(1)     NOT NULL DEFAULT '1' COMMENT '1已发布 0草稿',
    pinned        TINYINT     NOT NULL DEFAULT 0   COMMENT '1置顶 0普通',
    audience      VARCHAR(10) NOT NULL DEFAULT 'all' COMMENT '可见范围：all全体师生 student仅学生 teacher仅教师',
    target_org_id BIGINT      NULL COMMENT '教师发给班级时的班级组织ID，NULL为按 audience 范围',
    expire_at     DATETIME    NULL COMMENT '过期时间，NULL 为长期有效',
    recalled      TINYINT     NOT NULL DEFAULT 0 COMMENT '1已撤回 0未撤回（撤回后接收端不再展示）',
    recalled_at   DATETIME    NULL COMMENT '撤回时间，未撤回为 NULL',
    PRIMARY KEY (notice_id)
) ENGINE = InnoDB COMMENT = '公告状态扩展表（草稿 / 置顶 / 可见范围 / 过期 / 撤回）';

-- 兼容已执行过旧版脚本的数据库：缺少新列时补齐
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE notice_meta ADD COLUMN audience VARCHAR(10) NOT NULL DEFAULT ''all'' COMMENT ''可见范围：all全体师生 student仅学生 teacher仅教师'' AFTER pinned',
    'SELECT 1') FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notice_meta' AND COLUMN_NAME = 'audience');
PREPARE stmt_aud FROM @sql; EXECUTE stmt_aud; DEALLOCATE PREPARE stmt_aud;
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE notice_meta ADD COLUMN target_org_id BIGINT NULL COMMENT ''教师发给班级时的班级组织ID，NULL为按 audience 范围'' AFTER audience',
    'SELECT 1') FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notice_meta' AND COLUMN_NAME = 'target_org_id');
PREPARE stmt_tgt FROM @sql; EXECUTE stmt_tgt; DEALLOCATE PREPARE stmt_tgt;
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE notice_meta ADD COLUMN expire_at DATETIME NULL COMMENT ''过期时间，NULL 为长期有效'' AFTER target_org_id',
    'SELECT 1') FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notice_meta' AND COLUMN_NAME = 'expire_at');
PREPARE stmt_exp FROM @sql; EXECUTE stmt_exp; DEALLOCATE PREPARE stmt_exp;
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE notice_meta ADD COLUMN recalled TINYINT NOT NULL DEFAULT 0 COMMENT ''1已撤回 0未撤回（撤回后接收端不再展示）'' AFTER expire_at',
    'SELECT 1') FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notice_meta' AND COLUMN_NAME = 'recalled');
PREPARE stmt_rec FROM @sql; EXECUTE stmt_rec; DEALLOCATE PREPARE stmt_rec;
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE notice_meta ADD COLUMN recalled_at DATETIME NULL COMMENT ''撤回时间，未撤回为 NULL'' AFTER recalled',
    'SELECT 1') FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notice_meta' AND COLUMN_NAME = 'recalled_at');
PREPARE stmt_recat FROM @sql; EXECUTE stmt_recat; DEALLOCATE PREPARE stmt_recat;

-- 6. 公告已读记录
CREATE TABLE IF NOT EXISTS notice_read (
    notice_id BIGINT      NOT NULL,
    username  VARCHAR(20) NOT NULL,
    read_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (notice_id, username)
) ENGINE = InnoDB COMMENT = '公告已读记录';

-- 6.1 用户删除（隐藏）自己收到的通知（仅对该账号不可见，不删除原通知）
CREATE TABLE IF NOT EXISTS notice_delete (
    notice_id   BIGINT      NOT NULL,
    username    VARCHAR(50) NOT NULL,
    delete_time DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (notice_id, username),
    KEY idx_notice_delete_user (username)
) ENGINE = InnoDB COMMENT = '用户删除（隐藏）收到的通知记录';

-- 7. 通知模板
CREATE TABLE IF NOT EXISTS notice_template (
    id          BIGINT        NOT NULL AUTO_INCREMENT,
    name        VARCHAR(40)   NOT NULL COMMENT '模板名称',
    title       VARCHAR(80)   NOT NULL COMMENT '默认标题',
    content     VARCHAR(1000) NOT NULL COMMENT '默认正文',
    update_time DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_notice_template_name (name)
) ENGINE = InnoDB COMMENT = '通知模板表';

-- 已部署的旧库补唯一索引（存在则跳过），保证并发场景下也不会写入同名模板
SET @idx_exists = (SELECT COUNT(*) FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notice_template'
                     AND INDEX_NAME = 'uk_notice_template_name');
SET @add_idx_sql = IF(@idx_exists = 0,
    'ALTER TABLE notice_template ADD UNIQUE KEY uk_notice_template_name (name)',
    'SELECT 1');
PREPARE stmt_add_idx FROM @add_idx_sql;
EXECUTE stmt_add_idx;
DEALLOCATE PREPARE stmt_add_idx;

INSERT IGNORE INTO notice_template (id, name, title, content) VALUES
(1, '选课开放通知', '关于本学期选课开放的通知', '本学期选课现已开放，请同学们在规定的学分与门数上限内合理选课，注意上课时间冲突。'),
(2, '课程调整通知', '关于课程调整的通知', '因教学安排调整，部分课程的上课时间或地点发生变更，请已选课同学及时查看最新课表。'),
(3, '期末考试通知', '关于期末考试安排的通知', '期末考试安排已发布，请同学们按时参加考试，诚信应考。');
ALTER TABLE notice_template AUTO_INCREMENT = 100;
-- ============================================================
-- 初始化扩展表数据（仅读取原有业务表，写入本次新建的扩展表）
-- ============================================================

-- 教师归属院系（演示数据：t001 → 计算机学院，t002 → 经济管理学院）
INSERT IGNORE INTO user_org (username, org_id)
SELECT username, 1 FROM `user` WHERE username = 't001';
INSERT IGNORE INTO user_org (username, org_id)
SELECT username, 2 FROM `user` WHERE username = 't002';

-- 学生按学号尾号分配到样例班级（6~9 班）
INSERT IGNORE INTO user_org (username, org_id)
SELECT username,
       CASE WHEN RIGHT(username, 2) IN ('01','02') THEN 6
            WHEN RIGHT(username, 2) IN ('03','04') THEN 7
            WHEN RIGHT(username, 2) IN ('05','06') THEN 8
            ELSE 9 END
FROM `user`
WHERE role = '0';

-- 课程按授课教师归属院系
INSERT IGNORE INTO course_org (course_id, org_id)
SELECT course_id,
       CASE WHEN teacher = '王海运' THEN 1 ELSE 2 END
FROM course;

-- 已有选课记录补充选课时间，并分散到最近 7 天便于报表展示趋势
INSERT IGNORE INTO elective_time (username, course_id, choose_time)
SELECT username, course_id,
       DATE_SUB(NOW(), INTERVAL (MOD(CAST(RIGHT(username, 2) AS UNSIGNED), 7)) DAY)
FROM elective;

-- 已有公告默认为已发布、非置顶
INSERT IGNORE INTO notice_meta (notice_id, status, pinned, audience, target_org_id)
SELECT id, '1', 0, 'all', NULL FROM notice;

-- ------------------------------------------------------------
-- 课程每周上课安排：支持自定义次数、每次开始/结束时间与不同教室
-- 旧字段 course.time_1 / time_2 / location 保留为兼容冗余（存前两次的旧编码与首次地点）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS course_schedule (
    course_id   CHAR(6)     NOT NULL COMMENT '课程编号',
    seq         INT         NOT NULL COMMENT '第几次课（从1开始）',
    day_of_week TINYINT     NOT NULL COMMENT '星期：1=周一 ... 5=周五',
    start_time  CHAR(5)     NOT NULL COMMENT '开始时间 HH:mm',
    end_time    CHAR(5)     NOT NULL COMMENT '结束时间 HH:mm',
    location    VARCHAR(50) NOT NULL COMMENT '本次上课地点（不同次可为不同教室）',
    PRIMARY KEY (course_id, seq),
    CONSTRAINT fk_schedule_course FOREIGN KEY (course_id) REFERENCES course(course_id) ON DELETE CASCADE
) ENGINE = InnoDB COMMENT = '课程每周上课安排表';

-- 旧数据迁移：把已有 time_1 / time_2 两位编码转为时间段的起止时间（幂等）
INSERT IGNORE INTO course_schedule (course_id, seq, day_of_week, start_time, end_time, location)
SELECT course_id, 1, CAST(LEFT(time_1, 1) AS UNSIGNED),
       CASE RIGHT(time_1, 1) WHEN '1' THEN '08:05' WHEN '2' THEN '10:15' WHEN '3' THEN '13:35' WHEN '4' THEN '15:45' WHEN '5' THEN '18:30' END,
       CASE RIGHT(time_1, 1) WHEN '1' THEN '09:50' WHEN '2' THEN '12:00' WHEN '3' THEN '15:20' WHEN '4' THEN '17:30' WHEN '5' THEN '20:45' END,
       location
FROM course WHERE time_1 REGEXP '^[1-5][1-5]$';

INSERT IGNORE INTO course_schedule (course_id, seq, day_of_week, start_time, end_time, location)
SELECT course_id, 2, CAST(LEFT(time_2, 1) AS UNSIGNED),
       CASE RIGHT(time_2, 1) WHEN '1' THEN '08:05' WHEN '2' THEN '10:15' WHEN '3' THEN '13:35' WHEN '4' THEN '15:45' WHEN '5' THEN '18:30' END,
       CASE RIGHT(time_2, 1) WHEN '1' THEN '09:50' WHEN '2' THEN '12:00' WHEN '3' THEN '15:20' WHEN '4' THEN '17:30' WHEN '5' THEN '20:45' END,
       location
FROM course WHERE time_2 REGEXP '^[1-5][1-5]$';
