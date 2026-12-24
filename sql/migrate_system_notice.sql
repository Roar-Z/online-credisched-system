-- ============================================================
-- 系统通知扩展：定向收件人 + 通知类型（不改动核心三张表）
-- 用途：管理员 / 教师改课程、改账号信息后自动通知相关人员。
-- 设计：
--   1) notice_meta.notice_type = 'system' 表示系统自动通知，
--      与人工发布的公告（'normal'）分开：不进公告管理列表、不进"我发布的"。
--   2) notice_target 记录每条系统通知的定向收件人（账号级精确推送）。
-- 幂等：可重复执行。
-- ============================================================

-- 1. 定向收件人表
CREATE TABLE IF NOT EXISTS notice_target (
    notice_id BIGINT      NOT NULL,
    username  VARCHAR(50) NOT NULL,
    PRIMARY KEY (notice_id, username),
    KEY idx_notice_target_user (username)
) ENGINE = InnoDB COMMENT = '系统通知定向收件人（账号级精确推送）';

-- 2. notice_meta 增加通知类型列（兼容已执行过旧脚本的库）
SET @sql = (SELECT IF(COUNT(*) = 0,
    'ALTER TABLE notice_meta ADD COLUMN notice_type VARCHAR(10) NOT NULL DEFAULT ''normal'' COMMENT ''normal人工公告 system系统通知'' AFTER pinned',
    'SELECT 1') FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'notice_meta' AND COLUMN_NAME = 'notice_type');
PREPARE stmt_type FROM @sql; EXECUTE stmt_type; DEALLOCATE PREPARE stmt_type;
