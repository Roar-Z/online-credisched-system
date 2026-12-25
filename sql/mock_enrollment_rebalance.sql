-- 课程人数重平衡：容量随机化 + 少量选课微调（差1人满/快满/中等/冷门/零人梯度）
-- 由 rebalance_plan.py 生成；执行前请确认已在事务内并可回滚。
SET NAMES utf8mb4;
START TRANSACTION;

-- 1) 选课微调（删前均已校验：删后学分>=8、门数>=1）
DELETE FROM elective WHERE username='20230102040' AND course_id='CS0001';
DELETE FROM elective_time WHERE username='20230102040' AND course_id='CS0001';
DELETE FROM elective WHERE username='20230102045' AND course_id='CS0012';
DELETE FROM elective_time WHERE username='20230102045' AND course_id='CS0012';
DELETE FROM elective WHERE username='20230102032' AND course_id='CS0012';
DELETE FROM elective_time WHERE username='20230102032' AND course_id='CS0012';
DELETE FROM elective WHERE username='20230201049' AND course_id='CS0015';
DELETE FROM elective_time WHERE username='20230201049' AND course_id='CS0015';

-- 2) 容量随机化
UPDATE course SET limited=30 WHERE course_id='CS0001';
UPDATE course SET limited=28 WHERE course_id='CS0002';
UPDATE course SET limited=22 WHERE course_id='CS0003';
UPDATE course SET limited=30 WHERE course_id='CS0004';
UPDATE course SET limited=20 WHERE course_id='CS0005';
UPDATE course SET limited=29 WHERE course_id='CS0006';
UPDATE course SET limited=23 WHERE course_id='CS0007';
UPDATE course SET limited=26 WHERE course_id='CS0008';
UPDATE course SET limited=25 WHERE course_id='CS0009';
UPDATE course SET limited=27 WHERE course_id='CS0010';
UPDATE course SET limited=27 WHERE course_id='CS0011';
UPDATE course SET limited=37 WHERE course_id='CS0012';
UPDATE course SET limited=27 WHERE course_id='CS0013';
UPDATE course SET limited=22 WHERE course_id='CS0014';
UPDATE course SET limited=33 WHERE course_id='CS0015';
UPDATE course SET limited=30 WHERE course_id='CS0016';
UPDATE course SET limited=25 WHERE course_id='CS0017';
UPDATE course SET limited=30 WHERE course_id='CS0018';
UPDATE course SET limited=28 WHERE course_id='CS0019';
UPDATE course SET limited=19 WHERE course_id='CS0020';
UPDATE course SET limited=26 WHERE course_id='CS0021';
UPDATE course SET limited=26 WHERE course_id='CS0022';
UPDATE course SET limited=22 WHERE course_id='CS0023';
UPDATE course SET limited=30 WHERE course_id='CS0024';
UPDATE course SET limited=25 WHERE course_id='CS0025';
UPDATE course SET limited=28 WHERE course_id='CS0026';
UPDATE course SET limited=24 WHERE course_id='CS0027';
UPDATE course SET limited=25 WHERE course_id='CS0028';
UPDATE course SET limited=28 WHERE course_id='CS0029';
UPDATE course SET limited=40 WHERE course_id='CS0030';
UPDATE course SET limited=23 WHERE course_id='CS0031';
UPDATE course SET limited=17 WHERE course_id='CS0032';
UPDATE course SET limited=27 WHERE course_id='CS0033';
UPDATE course SET limited=30 WHERE course_id='CS0034';
UPDATE course SET limited=16 WHERE course_id='CS0035';
UPDATE course SET limited=23 WHERE course_id='CS0036';
UPDATE course SET limited=24 WHERE course_id='CS0037';
UPDATE course SET limited=24 WHERE course_id='CS0038';
UPDATE course SET limited=19 WHERE course_id='CS0039';
UPDATE course SET limited=24 WHERE course_id='CS0040';

COMMIT;
