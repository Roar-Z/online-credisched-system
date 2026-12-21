-- ============================================================
--  在线选课系统 数据库初始化脚本
--  严格对应《实训指导书》项目一 3.2 数据库基本结构 三张表
--  MySQL 8.x  |  字符集 utf8mb4
-- ============================================================

DROP DATABASE IF EXISTS course_selection;
CREATE DATABASE course_selection
    DEFAULT CHARACTER SET utf8mb4
    DEFAULT COLLATE utf8mb4_general_ci;

USE course_selection;

-- ------------------------------------------------------------
-- 表1  用户表 user
-- 文档字段：username / password / realname / role
-- role：char(1)  0 = 学生，1 = 教师，2 = 管理员（与教师端共用后台，按权限校验区分）
-- ------------------------------------------------------------
CREATE TABLE `user` (
    username VARCHAR(20)  NOT NULL COMMENT '用户登录用户名（主键）',
    password VARCHAR(20)  NOT NULL COMMENT '用户登录密码',
    realname VARCHAR(20)  NOT NULL COMMENT '用户真实姓名',
    role     CHAR(1)      NOT NULL COMMENT '用户角色：0学生 1教师 2管理员',
    PRIMARY KEY (username),
    CONSTRAINT chk_user_role CHECK (role IN ('0', '1', '2'))
) ENGINE = InnoDB COMMENT = '用户表';

-- ------------------------------------------------------------
-- 表3  课程信息表 course
-- 文档字段：course_id / course_name / teacher / point /
--           time_1 / time_2 / location / limited
-- time_1、time_2：char(2) 两位编码
--   十位 1~5 = 星期一~星期五
--   个位 1~5 = 五个时段：
--     1 → 08:05~09:50   2 → 10:15~12:00   3 → 13:35~15:20
--     4 → 15:45~17:30   5 → 18:30~20:45
--   例：'23' = 星期二第 3 时段（13:35~15:20）
-- ------------------------------------------------------------
CREATE TABLE course (
    course_id  CHAR(6)      NOT NULL COMMENT '课程编号（主键）',
    course_name VARCHAR(40) NOT NULL COMMENT '课程名称',
    teacher    VARCHAR(40)  NOT NULL COMMENT '授课教师姓名',
    point      INT          NOT NULL COMMENT '学分',
    time_1     CHAR(2)      NOT NULL COMMENT '第一次上课时间编码',
    time_2     CHAR(2)      NOT NULL COMMENT '第二次上课时间编码',
    location   VARCHAR(40)  NOT NULL COMMENT '上课地点',
    limited    INT          NOT NULL COMMENT '限选人数',
    PRIMARY KEY (course_id),
    CONSTRAINT chk_point    CHECK (point > 0),
    CONSTRAINT chk_limited  CHECK (limited > 0)
) ENGINE = InnoDB COMMENT = '课程信息表';

-- ------------------------------------------------------------
-- 表2  选课表 elective  （username + course_id 联合主键）
-- ------------------------------------------------------------
CREATE TABLE elective (
    username  VARCHAR(20) NOT NULL COMMENT '选课学生用户名',
    course_id CHAR(6)     NOT NULL COMMENT '对应课程编号',
    PRIMARY KEY (username, course_id),
    CONSTRAINT fk_elective_user   FOREIGN KEY (username)  REFERENCES `user`(username),
    CONSTRAINT fk_elective_course FOREIGN KEY (course_id) REFERENCES course(course_id)
) ENGINE = InnoDB COMMENT = '选课表';

-- ------------------------------------------------------------
-- 增强表4  操作日志表 operation_log
-- 指导书核心三表保持不变；本表用于"系统可追溯性与安全性"加分点。
-- 记录教师的新增课程 / 名额调整 / 删除课程等敏感操作：谁、何时、做了什么。
-- ------------------------------------------------------------
CREATE TABLE operation_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志编号',
    username     VARCHAR(20)  NOT NULL COMMENT '操作人用户名',
    realname     VARCHAR(20)  NOT NULL COMMENT '操作人姓名快照（避免改名后历史失真）',
    action       VARCHAR(32)  NOT NULL COMMENT '操作类型：ADD_COURSE / UPDATE_LIMIT / DELETE_COURSE',
    target       VARCHAR(40)  DEFAULT '' COMMENT '操作对象，通常为课程编号',
    detail       VARCHAR(255) DEFAULT '' COMMENT '操作详情：谁在何时做了什么',
    ip           VARCHAR(50)  DEFAULT '' COMMENT '来源 IP',
    operate_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_log_time (operate_time),
    KEY idx_log_action (action)
) ENGINE = InnoDB COMMENT = '操作日志表（增强功能，可追溯性）';

-- ------------------------------------------------------------
-- 增强表5  通知公告表 notice
-- 管理员发布教务通知，教师与学生登录后在「通知公告」页查看。
-- ------------------------------------------------------------
CREATE TABLE notice (
    id                 BIGINT        NOT NULL AUTO_INCREMENT COMMENT '公告编号',
    title              VARCHAR(80)   NOT NULL COMMENT '公告标题',
    content            VARCHAR(1000) NOT NULL COMMENT '公告正文',
    publisher_username VARCHAR(20)   NOT NULL COMMENT '发布人账号',
    publisher          VARCHAR(20)   NOT NULL COMMENT '发布人姓名快照',
    create_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '发布时间',
    update_time        DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '最后修改时间',
    PRIMARY KEY (id),
    KEY idx_notice_time (create_time)
) ENGINE = InnoDB COMMENT = '通知公告表（管理员发布，师生查看）';

-- ============================================================
-- 测试数据（一套完整、自洽的选课场景）
-- Faculty:
--   t001 王海运  t002 李文静
-- Students: 12 人（学号 20250101~20250112）
-- Courses: 8 门
--   CS0003 限额 1 且已选满  -> 演示"满员按钮禁用"
--   CS0007 限额 6 已选 4    -> 演示"快满预警"（剩余 2、已选过半）
--   CS0008 无人选           -> 演示"零人选预警"
-- Elective: 28 条，同一学生的课程时间两两不冲突（编码无重复）
-- CreditWarning: 选过王海运课程且总学分 < 8 的学生共 8 人，供学分预警页展示
-- ============================================================

-- 管理员账号（role = 2）：与教师端共用课程管理后台，按权限校验区分可操作范围
INSERT INTO `user` VALUES ('admin', 'admin123456', '教务管理员', '2');

-- 教师账号（role = 1）
INSERT INTO `user` VALUES ('t001', 'Gk123456', '王海运', '1');
INSERT INTO `user` VALUES ('t002', '123456', '李文静', '1');

-- 学生账号（role = 0）
INSERT INTO `user` VALUES
('20250101', 'Gk123456', '张明', '0'),
('20250102', '123456', '刘晓', '0'),
('20250103', '123456', '陈晨', '0'),
('20250104', '123456', '王强', '0'),
('20250105', '123456', '李娜', '0'),
('20250106', '123456', '赵磊', '0'),
('20250107', '123456', '孙静', '0'),
('20250108', '123456', '周涛', '0'),
('20250109', '123456', '吴芳', '0'),
('20250110', '123456', '郑浩', '0'),
('20250111', '123456', '冯敏', '0'),
('20250112', '123456', '邓超', '0');

-- 课程：time_1 / time_2 两位编码，十位周几 1~5，个位时段 1~5
--   CS0001 周一1/周四4   CS0002 周二1/周五5   CS0003 周一3/周二5
--   CS0004 周三2/周五4   CS0005 周四1/周一5   CS0006 周五2/周二3
--   CS0007 周三3/周五1   CS0008 周二4/周四2
INSERT INTO course VALUES
('CS0001', 'Java Web 应用开发', '王海运', 3, '11', '34', '教三-401', 30),
('CS0002', '数据库原理',       '李文静', 3, '21', '45', '教三-402', 30),
('CS0003', '人工智能导论',     '王海运', 2, '13', '25', '教四-201', 1),   -- 满员
('CS0004', '计算机网络',       '李文静', 3, '32', '54', '教四-202', 25),
('CS0005', '软件工程',         '王海运', 2, '41', '15', '教三-403', 20),
('CS0006', '数据结构',         '李文静', 4, '52', '23', '教三-404', 30),
('CS0007', '操作系统',         '王海运', 3, '35', '51', '教四-301', 6),   -- 快满
('CS0008', '编译原理',         '李文静', 4, '24', '42', '教四-302', 30);  -- 零人选

-- 选课记录（28 条）；同一学生所选课程的时间编码两两不冲突
INSERT INTO elective (username, course_id) VALUES
('20250101','CS0003'),('20250101','CS0001'),                                          -- 张明 5 分 / 预警
('20250102','CS0002'),('20250102','CS0004'),                                          -- 刘晓 6 分 / 非预警
('20250103','CS0005'),('20250103','CS0002'),                                          -- 陈晨 5 分 / 预警
('20250104','CS0001'),('20250104','CS0002'),                                          -- 王强 6 分 / 预警
('20250105','CS0001'),('20250105','CS0004'),('20250105','CS0006'),('20250105','CS0007'),-- 李娜 13 分 / 非预警
('20250106','CS0005'),('20250106','CS0004'),                                          -- 赵磊 5 分 / 预警
('20250107','CS0005'),                                                                -- 孙静 2 分 / 预警
('20250108','CS0001'),('20250108','CS0006'),                                          -- 周涛 7 分 / 预警
('20250109','CS0002'),('20250109','CS0006'),('20250109','CS0007'),                    -- 吴芳 10 分 / 非预警
('20250110','CS0001'),('20250110','CS0002'),('20250110','CS0004'),('20250110','CS0007'),-- 郑浩 12 分 / 非预警
('20250111','CS0005'),('20250111','CS0002'),                                          -- 冯敏 5 分 / 预警
('20250112','CS0006'),('20250112','CS0007');                                          -- 邓超 7 分 / 预警

-- 演示日志：三类敏感操作均覆盖；时间用 NOW() 相对生成，保证"今日操作"始终有数据
INSERT INTO operation_log (username, realname, action, target, detail, ip, operate_time) VALUES
('t001', '王海运', 'ADD_COURSE',    'CS0007', '新增课程《操作系统》，限选 6 人', '127.0.0.1', NOW()),
('t001', '王海运', 'UPDATE_LIMIT',  'CS0007', '将《操作系统》限选人数由 8 调整为 6', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 1 HOUR)),
('t002', '李文静', 'ADD_COURSE',    'CS0008', '新增课程《编译原理》，限选 30 人', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 2 HOUR)),
('t002', '李文静', 'UPDATE_LIMIT',  'CS0002', '将《数据库原理》限选人数由 25 调整为 30', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 3 HOUR)),
('t001', '王海运', 'DELETE_COURSE', 'CS0099', '删除课程《旧版计算机网络》', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 4 HOUR)),
('t001', '王海运', 'UPDATE_LIMIT',  'CS0005', '将《软件工程》限选人数由 15 调整为 20', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 5 HOUR)),
('t001', '王海运', 'ADD_COURSE',    'CS0005', '新增课程《软件工程》，限选 15 人', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 6 HOUR)),
('t002', '李文静', 'UPDATE_LIMIT',  'CS0004', '将《计算机网络》限选人数由 20 调整为 25', '127.0.0.1', DATE_SUB(NOW(), INTERVAL 26 HOUR));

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
