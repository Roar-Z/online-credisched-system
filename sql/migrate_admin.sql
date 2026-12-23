-- ============================================================
-- 增量升级脚本：增加管理员角色（role = 2）
-- 适用场景：库已按旧版 init.sql 建好，不重建数据，只补管理员能力
-- 执行方式：选中 course_selection 库后整体执行一次
-- ============================================================

USE course_selection;
SET NAMES utf8mb4;

-- 1. 放宽角色约束：0 学生 / 1 教师 / 2 管理员
ALTER TABLE `user` MODIFY COLUMN role CHAR(1) NOT NULL COMMENT '用户角色：0学生 1教师 2管理员';
ALTER TABLE `user` DROP CHECK chk_user_role;
ALTER TABLE `user` ADD CONSTRAINT chk_user_role CHECK (role IN ('0', '1', '2'));

-- 2. 管理员初始化放在脚本末尾第 4 步（需等通知/日志等表建好后再迁移历史账号引用）

-- 3. 补齐增强表：操作日志表（旧库可能缺失）与通知公告表
CREATE TABLE IF NOT EXISTS operation_log (
    id           BIGINT       NOT NULL AUTO_INCREMENT COMMENT '日志编号',
    username     VARCHAR(20)  NOT NULL COMMENT '操作人用户名',
    realname     VARCHAR(20)  NOT NULL COMMENT '操作人姓名快照（避免改名后历史失真）',
    action       VARCHAR(32)  NOT NULL COMMENT '操作类型',
    target       VARCHAR(40)  DEFAULT '' COMMENT '操作对象，通常为课程编号',
    detail       VARCHAR(255) DEFAULT '' COMMENT '操作详情',
    ip           VARCHAR(50)  DEFAULT '' COMMENT '来源 IP',
    operate_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '操作时间',
    PRIMARY KEY (id),
    KEY idx_log_time (operate_time),
    KEY idx_log_action (action)
) ENGINE = InnoDB COMMENT = '操作日志表（增强功能，可追溯性）';

CREATE TABLE IF NOT EXISTS notice (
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

-- 4. 统一管理员账号为 admin / admin123456
--    历史版本曾用 jw_gk_admin：若 admin 已存在则迁移其引用后删除旧账号；否则直接改名。
SET @has_admin = (SELECT COUNT(*) FROM `user` WHERE username = 'admin');
UPDATE notice SET publisher_username = 'admin' WHERE publisher_username = 'jw_gk_admin';
UPDATE elective SET username = 'admin' WHERE username = 'jw_gk_admin' AND @has_admin > 0;
UPDATE `user` SET username = 'admin' WHERE username = 'jw_gk_admin' AND @has_admin = 0;
DELETE FROM `user` WHERE username = 'jw_gk_admin' AND @has_admin > 0;
INSERT IGNORE INTO `user` VALUES ('admin', 'admin123456', '教务管理员', '2');
UPDATE `user` SET password = 'admin123456', realname = '教务管理员' WHERE username = 'admin' AND role = '2';
