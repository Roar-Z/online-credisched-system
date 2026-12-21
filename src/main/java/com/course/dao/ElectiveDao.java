package com.course.dao;

import com.course.entity.Course;
import com.course.entity.CourseSchedule;
import com.course.util.Constants;
import com.course.util.DBUtil;
import com.course.util.TimeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 选课数据访问层
 */
public class ElectiveDao {

    /** 最近一次数据库异常信息，供 Servlet 输出具体失败原因（诊断用） */
    private volatile String lastError;
    public String getLastError() { return lastError; }

    /**
     * 学生选课（核心业务）
     * <p>
     * 使用事务 + SELECT ... FOR UPDATE 行级锁保证并发安全：
     * 同一时刻多个学生抢最后名额时，不会超选。
     *
     * @return 选课结果：SUCCESS / FULL / DUPLICATE / CONFLICT / CREDIT_LIMIT / COURSE_LIMIT /
     *         CLOSED / NOT_FOUND / FAIL（数据库异常）
     */
    public String selectCourse(String username, String courseId) {
        // 系统设置：选课开关 / 学期起止时间由管理员配置（system_setting 表）
        com.course.dao.SettingDao settingDao = new com.course.dao.SettingDao();
        String blockReason = settingDao.getSelectBlockReason();
        if (blockReason != null) {
            lastError = blockReason;
            return "CLOSED";
        }
        com.course.entity.SystemSetting setting = settingDao.get();

        Connection conn = null;
        lastError = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);   // 开启事务

            // 1. 锁定课程行，读取限选人数与本课程学分
            String lockSql = "SELECT limited, point, time_1, time_2 FROM course WHERE course_id = ? FOR UPDATE";
            int limited = -1;
            int newPoint = 0;
            String newT1 = null, newT2 = null;
            try (PreparedStatement ps = conn.prepareStatement(lockSql)) {
                ps.setString(1, courseId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        limited = rs.getInt("limited");
                        newPoint = rs.getInt("point");
                        newT1 = rs.getString("time_1");
                        newT2 = rs.getString("time_2");
                    }
                }
            }
            if (limited < 0) {
                conn.rollback();
                return "NOT_FOUND";   // 课程不存在
            }

            // 2. 统计已选人数，判断是否满员
            String countSql = "SELECT COUNT(*) FROM elective WHERE course_id = ?";
            int selected;
            try (PreparedStatement ps = conn.prepareStatement(countSql)) {
                ps.setString(1, courseId);
                try (ResultSet rs = ps.executeQuery()) {
                    selected = rs.next() ? rs.getInt(1) : 0;
                }
            }
            if (selected >= limited) {
                conn.rollback();
                return "FULL";
            }

            // 3. 检查是否已选该课程（联合主键防重）
            String dupSql = "SELECT COUNT(*) FROM elective WHERE username = ? AND course_id = ?";
            try (PreparedStatement ps = conn.prepareStatement(dupSql)) {
                ps.setString(1, username);
                ps.setString(2, courseId);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next() && rs.getInt(1) > 0) {
                        conn.rollback();
                        return "DUPLICATE";
                    }
                }
            }

            // 4. 检查时间冲突（与已选课程的全部上课安排按同一天时间重叠判断）
            List<CourseSchedule> newSchedules = loadSchedules(conn, courseId, newT1, newT2, null);
            String myCoursesSql = "SELECT course_id FROM elective WHERE username = ?";
            try (PreparedStatement ps = conn.prepareStatement(myCoursesSql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        String otherCourseId = rs.getString("course_id");
                        List<CourseSchedule> otherSchedules = loadSchedules(conn, otherCourseId, null, null, null);
                        if (TimeUtil.isConflict(newSchedules, otherSchedules)) {
                            conn.rollback();
                            return "CONFLICT";
                        }
                    }
                }
            }

            // 5. 学分 / 门数上限校验：放在同一事务内与其他校验一起回滚，避免并发超修
            //    一条 SQL 同时统计已修总学分与已选门数，不额外增加数据库往返
            String creditSql =
                "SELECT IFNULL(SUM(c.point), 0) AS credits, COUNT(*) AS cnt " +
                "FROM elective e JOIN course c ON e.course_id = c.course_id WHERE e.username = ?";
            int currentCredits = 0;
            int currentCount = 0;
            try (PreparedStatement ps = conn.prepareStatement(creditSql)) {
                ps.setString(1, username);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        currentCredits = rs.getInt("credits");
                        currentCount = rs.getInt("cnt");
                    }
                }
            }
            // 按实际超限原因拦截，一次只会命中一条；提示文案由 Servlet 统一给出。
            if (currentCount + 1 > setting.getMaxCourses()) {
                conn.rollback();
                return "COURSE_LIMIT";
            }
            if (currentCredits + newPoint > setting.getMaxCredits()) {
                conn.rollback();
                return "CREDIT_LIMIT";
            }

            // 6. 插入选课记录
            String insertSql = "INSERT INTO elective (username, course_id) VALUES (?, ?)";
            try (PreparedStatement ps = conn.prepareStatement(insertSql)) {
                ps.setString(1, username);
                ps.setString(2, courseId);
                ps.executeUpdate();
            }
            // 扩展表记录选课时间，用于报表趋势（不改动 elective 原表结构）
            try (PreparedStatement ps = conn.prepareStatement(
                    "INSERT INTO elective_time (username, course_id, choose_time) VALUES (?, ?, NOW()) " +
                    "ON DUPLICATE KEY UPDATE choose_time = NOW()")) {
                ps.setString(1, username);
                ps.setString(2, courseId);
                ps.executeUpdate();
            }

            conn.commit();   // 提交事务
            return "SUCCESS";
        } catch (SQLException e) {
            e.printStackTrace();
            lastError = e.getMessage();
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ignored) {
            }
            return "FAIL";
        } finally {
            DBUtil.close(conn);
        }
    }

    /**
     * 查询学生已选课程及总学分所需的数据（课程信息 + 学分）
     * 文档：viewCourse 页面列出已选课程及总学分
     */
    public List<Course> findMyCourses(String username) {
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       (SELECT COUNT(*) FROM elective e2 WHERE e2.course_id = c.course_id) AS selected_count " +
            "FROM elective e JOIN course c ON e.course_id = c.course_id " +
            "WHERE e.username = ? ORDER BY c.course_id";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Course> list = new ArrayList<>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            while (rs.next()) {
                Course c = new Course();
                c.setCourseId(rs.getString("course_id"));
                c.setCourseName(rs.getString("course_name"));
                c.setTeacher(rs.getString("teacher"));
                c.setPoint(rs.getInt("point"));
                c.setTime1(rs.getString("time_1"));
                c.setTime2(rs.getString("time_2"));
                c.setLocation(rs.getString("location"));
                c.setLimited(rs.getInt("limited"));
                c.setSelectedCount(rs.getInt("selected_count"));
                c.setSchedules(loadSchedules(conn, c.getCourseId(), c.getTime1(), c.getTime2(), c.getLocation()));
                list.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 计算学生已选总学分 */
    public int sumCredits(String username) {
        String sql =
            "SELECT IFNULL(SUM(c.point), 0) FROM elective e " +
            "JOIN course c ON e.course_id = c.course_id WHERE e.username = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /**
     * 数据看板增强：查询某门课的选课学生名单（学号 + 姓名），供教师导出 CSV。
     * 通过 elective 关联 user 表拿到真实姓名，按学号排序。
     *
     * @return 每行 [0]=学号 username, [1]=姓名 realname
     */
    public List<Object[]> findRosterByCourse(String courseId) {
        List<Object[]> list = new ArrayList<>();
        String sql =
            "SELECT u.username, u.realname FROM elective e " +
            "JOIN `user` u ON e.username = u.username " +
            "WHERE e.course_id = ? ORDER BY u.username";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseId);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{rs.getString("username"), rs.getString("realname")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 学分预警：查询选过某位教师课程、但总学分未达培养要求的学生。
     * <p>
     * 范围限定：学生至少选过该教师的一门课（EXISTS 子查询），才算"该教师相关学生"；
     * 学分口径：统计该学生全部选课的总学分（不只是该教师的课），因为培养要求是全局的。
     * 每行 [0]=学号, [1]=姓名, [2]=总学分, [3]=已选门数, [4]=选了该教师几门课。
     *
     * @param teacher   教师真实姓名（匹配 course.teacher）
     * @param minCredit 培养要求最低学分
     */
    public List<Object[]> findCreditWarnings(String teacher, int minCredit) {
        List<Object[]> list = new ArrayList<>();
        // 总学分/门数用独立子查询聚合，避免 user_org 多组织 JOIN 放大；
        // 组织列用 MAX(CASE...) 聚合，兼容 MySQL ONLY_FULL_GROUP_BY 严格模式
        String sql =
            "SELECT u.username, u.realname, " +
            "       (SELECT IFNULL(SUM(c.point), 0) FROM elective e JOIN course c ON e.course_id = c.course_id " +
            "        WHERE e.username = u.username) AS total_point, " +
            "       (SELECT COUNT(DISTINCT e.course_id) FROM elective e WHERE e.username = u.username) AS course_cnt, " +
            "       (SELECT COUNT(*) FROM elective em JOIN course cm ON em.course_id = cm.course_id " +
            "        WHERE em.username = u.username AND cm.teacher = ?) AS mine_cnt, " +
            "       MAX(CASE o1.type WHEN '1' THEN o1.name WHEN '2' THEN IFNULL(o2.name, '') " +
            "            WHEN '3' THEN CASE WHEN IFNULL(o2.type, '') = '1' THEN o2.name " +
            "                              WHEN o3.id IS NOT NULL THEN o3.name ELSE IFNULL(o2.name, '') END " +
            "            ELSE '' END) AS college, " +
            "       MAX(CASE o1.type WHEN '3' THEN o1.name ELSE '' END) AS clazz, " +
            "       (SELECT GROUP_CONCAT(DISTINCT c3.teacher ORDER BY c3.teacher SEPARATOR '、') " +
            "        FROM elective e3 JOIN course c3 ON e3.course_id = c3.course_id " +
            "        WHERE e3.username = u.username) AS teachers " +
            "FROM `user` u " +
            "LEFT JOIN user_org uo ON uo.username = u.username " +
            "LEFT JOIN org_unit o1 ON o1.id = uo.org_id " +
            "LEFT JOIN org_unit o2 ON o2.id = o1.parent_id " +
            "LEFT JOIN org_unit o3 ON o3.id = o2.parent_id " +
            "WHERE u.role = 0 " +
            "  AND EXISTS ( " +
            "      SELECT 1 FROM elective e2 JOIN course c2 ON e2.course_id = c2.course_id " +
            "      WHERE e2.username = u.username AND c2.teacher = ? " +
            "  ) " +
            "GROUP BY u.username, u.realname " +
            "HAVING total_point < ? " +
            "ORDER BY total_point ASC, u.username";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacher);
            ps.setString(2, teacher);
            ps.setInt(3, minCredit);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getString("username"),
                        rs.getString("realname"),
                        rs.getInt("total_point"),
                        rs.getInt("course_cnt"),
                        rs.getInt("mine_cnt"),
                        rs.getString("college"),
                        rs.getString("clazz"),
                        rs.getString("teachers")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 统计选过某位教师课程的学生总数（学分预警页概览用）。
     */
    public int countStudentsOfTeacher(String teacher) {
        String sql =
            "SELECT COUNT(DISTINCT e.username) FROM elective e " +
            "JOIN course c ON e.course_id = c.course_id WHERE c.teacher = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacher);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /**
     * 管理员视角：全部选课学生中总学分低于培养要求的名单（不限定某位教师）。
     * 每行 [0]=学号, [1]=姓名, [2]=总学分, [3]=已选门数。
     */
    public List<Object[]> findAllCreditWarnings(int minCredit) {
        List<Object[]> list = new ArrayList<>();
        // 总学分/门数用独立子查询聚合，避免 user_org 多组织 JOIN 放大；
        // 组织列用 MAX(CASE...) 聚合，兼容 MySQL ONLY_FULL_GROUP_BY 严格模式
        String sql =
            "SELECT u.username, u.realname, " +
            "       (SELECT IFNULL(SUM(c.point), 0) FROM elective e JOIN course c ON e.course_id = c.course_id " +
            "        WHERE e.username = u.username) AS total_point, " +
            "       (SELECT COUNT(DISTINCT e.course_id) FROM elective e WHERE e.username = u.username) AS course_cnt, " +
            "       0 AS mine_cnt, " +
            "       MAX(CASE o1.type WHEN '1' THEN o1.name WHEN '2' THEN IFNULL(o2.name, '') " +
            "            WHEN '3' THEN CASE WHEN IFNULL(o2.type, '') = '1' THEN o2.name " +
            "                              WHEN o3.id IS NOT NULL THEN o3.name ELSE IFNULL(o2.name, '') END " +
            "            ELSE '' END) AS college, " +
            "       MAX(CASE o1.type WHEN '3' THEN o1.name ELSE '' END) AS clazz, " +
            "       (SELECT GROUP_CONCAT(DISTINCT c3.teacher ORDER BY c3.teacher SEPARATOR '、') " +
            "        FROM elective e3 JOIN course c3 ON e3.course_id = c3.course_id " +
            "        WHERE e3.username = u.username) AS teachers " +
            "FROM `user` u " +
            "LEFT JOIN user_org uo ON uo.username = u.username " +
            "LEFT JOIN org_unit o1 ON o1.id = uo.org_id " +
            "LEFT JOIN org_unit o2 ON o2.id = o1.parent_id " +
            "LEFT JOIN org_unit o3 ON o3.id = o2.parent_id " +
            "WHERE u.role = 0 " +
            "  AND EXISTS (SELECT 1 FROM elective ex WHERE ex.username = u.username) " +
            "GROUP BY u.username, u.realname " +
            "HAVING total_point < ? " +
            "ORDER BY total_point ASC, u.username";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, minCredit);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{
                        rs.getString("username"),
                        rs.getString("realname"),
                        rs.getInt("total_point"),
                        rs.getInt("course_cnt"),
                        rs.getInt("mine_cnt"),
                        rs.getString("college"),
                        rs.getString("clazz"),
                        rs.getString("teachers")
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 全部参与选课的学生人数（管理员学分预警页概览用） */
    public int countStudentsWithElective() {
        String sql =
            "SELECT COUNT(DISTINCT e.username) FROM elective e " +
            "JOIN `user` u ON e.username = u.username WHERE u.role = 0";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /**
     * 管理员全局选课汇总导出：全部学生的全部选课记录，按课程编号、学号排序。
     * 每行 [0]=学号, [1]=姓名, [2]=课程编号, [3]=课程名称, [4]=授课教师, [5]=学分, [6]=第一次时间, [7]=第二次时间, [8]=上课地点。
     */
    public List<Object[]> findAllSelectionsForExport() {
        List<Object[]> list = new ArrayList<>();
        String sql =
            "SELECT e.username, u.realname, c.course_id, c.course_name, c.teacher, " +
            "       c.point, c.time_1, c.time_2, c.location " +
            "FROM elective e " +
            "JOIN `user` u ON e.username = u.username " +
            "JOIN course c ON e.course_id = c.course_id " +
            "ORDER BY c.course_id, e.username";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                String cid = rs.getString("course_id");
                List<CourseSchedule> schedules = loadSchedules(conn, cid,
                        rs.getString("time_1"), rs.getString("time_2"), rs.getString("location"));
                String timeText = TimeUtil.formatSchedules(schedules);
                String locText = com.course.util.ScheduleUtil.locationSummary(schedules);
                list.add(new Object[]{
                        rs.getString("username"),
                        rs.getString("realname"),
                        cid,
                        rs.getString("course_name"),
                        rs.getString("teacher"),
                        rs.getInt("point"),
                        timeText,
                        "",
                        locText.isEmpty() ? rs.getString("location") : locText
                });
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 退选课程（增强功能，便于学生调整选课）；选课通道关闭或不在起止时间内时不允许退选 */
    public boolean dropCourse(String username, String courseId) {
        String blockReason = new com.course.dao.SettingDao().getSelectBlockReason();
        if (blockReason != null) {
            lastError = blockReason;
            return false;
        }
        lastError = null;
        Connection conn = null;
        PreparedStatement psElective = null;
        PreparedStatement psTime = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            psElective = conn.prepareStatement("DELETE FROM elective WHERE username = ? AND course_id = ?");
            psElective.setString(1, username);
            psElective.setString(2, courseId);
            int rows = psElective.executeUpdate();
            if (rows == 0) {
                conn.rollback();
                lastError = "你尚未选择该课程";
                return false;
            }
            // 同步清理扩展表的选课时间记录（表可能不存在时忽略）
            try {
                psTime = conn.prepareStatement("DELETE FROM elective_time WHERE username = ? AND course_id = ?");
                psTime.setString(1, username);
                psTime.setString(2, courseId);
                psTime.executeUpdate();
            } catch (SQLException ignored) {
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            return false;
        } finally {
            DBUtil.close(psElective);
            DBUtil.close(psTime, conn);
        }
    }
    /**
     * 读取某门课的全部上课安排（使用传入连接，供同一事务/结果集内复用）。
     * 若 course_schedule 无记录，则按旧 time_1 / time_2 + location 兜底生成。
     * 当旧字段未传入时自动从 course 表读取，保证不丢失安排。
     */
    private List<CourseSchedule> loadSchedules(Connection conn, String courseId,
                                               String legacyT1, String legacyT2, String legacyLoc) {
        List<CourseSchedule> list = new ArrayList<CourseSchedule>();
        if (courseId == null || courseId.trim().isEmpty()) {
            return list;
        }
        try {
            PreparedStatement ps = conn.prepareStatement(
                "SELECT seq, day_of_week, start_time, end_time, location " +
                "FROM course_schedule WHERE course_id = ? ORDER BY seq");
            ps.setString(1, courseId);
            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new CourseSchedule(rs.getInt("seq"), rs.getInt("day_of_week"),
                        rs.getString("start_time"), rs.getString("end_time"), rs.getString("location")));
            }
            DBUtil.close(rs);
            DBUtil.close(ps);
        } catch (SQLException e) {
            e.printStackTrace();
        }
        if (list.isEmpty()) {
            String t1 = legacyT1, t2 = legacyT2, loc = legacyLoc;
            if (t1 == null && t2 == null) {
                try {
                    PreparedStatement ps = conn.prepareStatement(
                        "SELECT time_1, time_2, location FROM course WHERE course_id = ?");
                    ps.setString(1, courseId);
                    ResultSet rs = ps.executeQuery();
                    if (rs.next()) {
                        t1 = rs.getString("time_1");
                        t2 = rs.getString("time_2");
                        loc = rs.getString("location");
                    }
                    DBUtil.close(rs);
                    DBUtil.close(ps);
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
            CourseSchedule s1 = TimeUtil.scheduleFromCode(t1, loc, 1);
            if (s1 != null) {
                list.add(s1);
            }
            CourseSchedule s2 = TimeUtil.scheduleFromCode(t2, loc, list.size() + 1);
            if (s2 != null) {
                list.add(s2);
            }
        }
        return list;
    }

}
