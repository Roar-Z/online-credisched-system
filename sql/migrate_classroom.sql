-- ============================================================
-- 教室字典表：统一教室名称口径，配合 RoomUtil 规范化匹配
-- 幂等脚本，可重复执行；核心三表（user/course/elective）不变
-- ============================================================

CREATE TABLE IF NOT EXISTS classroom (
    name       VARCHAR(50) NOT NULL COMMENT '教室标准名称，如 教三-401',
    building   VARCHAR(50)          DEFAULT NULL COMMENT '所在教学楼',
    capacity   INT                  DEFAULT NULL COMMENT '容纳人数',
    PRIMARY KEY (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci COMMENT = '教室字典表';

-- 收录当前排课中已出现的教室（已存在的行不覆盖）
INSERT IGNORE INTO classroom (name)
SELECT DISTINCT location FROM course_schedule
WHERE location IS NOT NULL AND TRIM(location) <> '';

-- 补全教学楼：按教室名前缀推导（教三 → 第三教学楼）
UPDATE classroom SET building = CONCAT(SUBSTRING_INDEX(name, '-', 1), '楼')
WHERE building IS NULL AND name LIKE '%-%';
