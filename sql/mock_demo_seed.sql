-- 测试账号演示数据补充 + 20250101 改名 s001（追加，最后执行）
-- 由 demo_seed.py 生成；改名因外键 NO ACTION 采用「建新账号->迁移子表->删旧账号」方式，事务内完成。
SET NAMES utf8mb4;
START TRANSACTION;

-- 1) 给三个 8 位学号测试账号各补少量选课（不超 11 学分/5 门、无时间冲突）
INSERT INTO elective(username,course_id) VALUES ('20250101','CS0039');
INSERT INTO elective_time(username,course_id,choose_time) VALUES ('20250101','CS0039',NOW());
INSERT INTO elective(username,course_id) VALUES ('20250102','CS0015');
INSERT INTO elective_time(username,course_id,choose_time) VALUES ('20250102','CS0015',NOW());
INSERT INTO elective(username,course_id) VALUES ('20250103','CS0015');
INSERT INTO elective_time(username,course_id,choose_time) VALUES ('20250103','CS0015',NOW());

-- 2) 给 t001(王海运) 与 admin 各开 1 门演示课 + 2 条排课（教三-501，时段不与现有课冲突）
INSERT INTO course(course_id,course_name,teacher,point,time_1,time_2,location,limited) VALUES ('CS0041','Java Web框架开发','王海运',3,'12','14','教三-501',30);
INSERT INTO course_org(course_id,org_id) VALUES ('CS0041',1);
INSERT INTO course_schedule(course_id,seq,day_of_week,start_time,end_time,location) VALUES ('CS0041',1,1,'10:15','12:00','教三-501');
INSERT INTO course_schedule(course_id,seq,day_of_week,start_time,end_time,location) VALUES ('CS0041',2,1,'15:45','17:30','教三-501');

INSERT INTO course(course_id,course_name,teacher,point,time_1,time_2,location,limited) VALUES ('CS0042','信息资源管理','教务管理员',2,'11','13','教三-501',30);
INSERT INTO course_org(course_id,org_id) VALUES ('CS0042',1);
INSERT INTO course_schedule(course_id,seq,day_of_week,start_time,end_time,location) VALUES ('CS0042',1,1,'08:05','09:50','教三-501');
INSERT INTO course_schedule(course_id,seq,day_of_week,start_time,end_time,location) VALUES ('CS0042',2,1,'13:35','15:20','教三-501');

-- 3) 改名 20250101 -> s001（密码 Gk123456 不变；先建新账号、迁移子表、再删旧账号）
INSERT INTO user(username,password,realname,role) SELECT 's001',password,realname,role FROM user WHERE username='20250101';
UPDATE elective SET username='s001' WHERE username='20250101';
UPDATE elective_time SET username='s001' WHERE username='20250101';
UPDATE notice_read SET username='s001' WHERE username='20250101';
UPDATE user_org SET username='s001' WHERE username='20250101';
UPDATE operation_log SET username='s001' WHERE username='20250101';
DELETE FROM user WHERE username='20250101';

COMMIT;
