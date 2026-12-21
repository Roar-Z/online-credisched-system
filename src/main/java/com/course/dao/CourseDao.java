package com.course.dao;

import com.course.entity.Course;
import com.course.entity.CourseSchedule;
import com.course.util.DBUtil;
import com.course.util.RoomUtil;
import com.course.util.TimeUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 课程数据访问层
 */
public class CourseDao {

    /**
     * 查询学生选课页所需的【全部】课程，并带出每门课的已选人数与"我是否已选"。
     * <p>
     * 主流选课系统的做法是列出本学期全部开放课程，已选课程依然留在列表中，
     * 由页面标记"已选"并把操作换成退选，而不是把已选课程从列表里过滤掉。
     * 因此这里用两次 LEFT JOIN：
     * e —— 统计每门课的已选人数（判断满员）；
     * m —— 判断当前学生是否已选该课程。
     */
    public List<Course> findAllForStudent(String username) {
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(e.cnt, 0) AS selected_count, " +
            "       IF(m.course_id IS NULL, 0, 1) AS chosen " +
            "FROM course c " +
            "LEFT JOIN ( " +
            "    SELECT course_id, COUNT(*) AS cnt FROM elective GROUP BY course_id " +
            ") e ON c.course_id = e.course_id " +
            "LEFT JOIN elective m " +
            "       ON m.course_id = c.course_id AND m.username = ? " +
            "ORDER BY c.course_id";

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
                Course c = mapRowWithCount(rs);
                c.setChosen(rs.getInt("chosen") > 0);
                list.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 服务端分页查询：关键词 / 星期 / 选课状态在 SQL 层过滤，只返回当前页数据。
     * 对应真实后台做法——数据库 LIMIT 分页，浏览器不一次性加载全部课程。
     *
     * @param kw    课程名 / 编号 / 教师 关键词
     * @param week  星期 1~5，匹配 time_1 或 time_2 的十位（周几）
     * @param state chosen=已选 / open=未选 / 空=全部
     */
    public List<Course> findPageForStudent(String username, String kw, String week,
                                           String state, int offset, int size) {
        List<Object> params = new ArrayList<Object>();
        params.add(username);   // 对应 LEFT JOIN elective m ... m.username = ?
        String where = buildStudentWhere(kw, week, state, params);

        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(e.cnt, 0) AS selected_count, " +
            "       IF(m.course_id IS NULL, 0, 1) AS chosen " +
            "FROM course c " +
            "LEFT JOIN ( " +
            "    SELECT course_id, COUNT(*) AS cnt FROM elective GROUP BY course_id " +
            ") e ON c.course_id = e.course_id " +
            "LEFT JOIN elective m ON m.course_id = c.course_id AND m.username = ? " +
            where +
            "ORDER BY c.course_id LIMIT ?, ?";
        params.add(offset);
        params.add(size);

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Course> list = new ArrayList<>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                Course c = mapRowWithCount(rs);
                c.setChosen(rs.getInt("chosen") > 0);
                list.add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 统计满足当前筛选条件的课程总数，供分页计算总页数 */
    public int countForStudent(String username, String kw, String week, String state) {
        List<Object> params = new ArrayList<Object>();
        params.add(username);
        String where = buildStudentWhere(kw, week, state, params);
        String sql =
            "SELECT COUNT(*) FROM course c " +
            "LEFT JOIN elective m ON m.course_id = c.course_id AND m.username = ? " +
            where;

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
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

    /** 拼装选课列表的筛选 WHERE，参数按出现顺序写入 params，全部用占位符防注入 */
    private String buildStudentWhere(String kw, String week, String state, List<Object> params) {
        StringBuilder sb = new StringBuilder(" WHERE 1=1 ");
        if (kw != null && !kw.trim().isEmpty()) {
            String like = "%" + kw.trim() + "%";
            sb.append(" AND (c.course_id LIKE ? OR c.course_name LIKE ? OR c.teacher LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (week != null && !week.trim().isEmpty()) {
            sb.append(" AND EXISTS (SELECT 1 FROM course_schedule cs WHERE cs.course_id = c.course_id AND cs.day_of_week = ?) ");
            params.add(week.trim());
        }
        if ("chosen".equals(state)) {
            sb.append(" AND m.course_id IS NOT NULL ");
        } else if ("open".equals(state)) {
            sb.append(" AND m.course_id IS NULL ");
        }
        return sb.toString();
    }

    /**
     * 查询所有课程及每门课选课人数 —— 教师 courseList 页面使用
     * 文档：教师可以查看所有课程的信息和对应的选课人数
     */
    public List<Course> findAllWithCount() {
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(e.cnt, 0) AS selected_count " +
            "FROM course c " +
            "LEFT JOIN ( " +
            "    SELECT course_id, COUNT(*) AS cnt FROM elective GROUP BY course_id " +
            ") e ON c.course_id = e.course_id " +
            "ORDER BY c.course_id";

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Course> list = new ArrayList<>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRowWithCount(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 查询某位教师本人承担的课程及每门课选课人数 —— "教学概览"使用。
     * 与全局 findAllWithCount 的区别：按 teacher 过滤，只统计当前登录教师自己的数据。
     */
    public List<Course> findByTeacherWithCount(String teacher) {
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(e.cnt, 0) AS selected_count " +
            "FROM course c " +
            "LEFT JOIN ( " +
            "    SELECT course_id, COUNT(*) cnt FROM elective GROUP BY course_id " +
            ") e ON c.course_id = e.course_id " +
            "WHERE c.teacher = ? " +
            "ORDER BY c.course_id";

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Course> list = new ArrayList<>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacher);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRowWithCount(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 统计某教师承担的课程总数（分页用） */
    public int countByTeacher(String teacher) {
        String sql = "SELECT COUNT(*) FROM course WHERE teacher = ?";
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

    /** 分页查询某教师承担的课程（含已选人数），offset 从 0 开始 */
    public List<Course> findByTeacherWithCount(String teacher, int offset, int limit) {
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(e.cnt, 0) AS selected_count " +
            "FROM course c " +
            "LEFT JOIN ( " +
            "    SELECT course_id, COUNT(*) cnt FROM elective GROUP BY course_id " +
            ") e ON c.course_id = e.course_id " +
            "WHERE c.teacher = ? " +
            "ORDER BY c.course_id " +
            "LIMIT ?, ?";

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<Course> list = new ArrayList<>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacher);
            ps.setInt(2, Math.max(0, offset));
            ps.setInt(3, Math.max(1, limit));
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRowWithCount(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 汇总某教师承担课程的总学分与总选课人次，返回 {credits, selections}（统计口径与列表一致） */
    public int[] sumCreditsAndSelections(String teacher) {
        String sql =
            "SELECT IFNULL(SUM(c.point), 0) AS credits, " +
            "       IFNULL(SUM(IFNULL(e.cnt, 0)), 0) AS selections " +
            "FROM course c " +
            "LEFT JOIN ( " +
            "    SELECT course_id, COUNT(*) cnt FROM elective GROUP BY course_id " +
            ") e ON c.course_id = e.course_id " +
            "WHERE c.teacher = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacher);
            rs = ps.executeQuery();
            if (rs.next()) {
                return new int[]{rs.getInt("credits"), rs.getInt("selections")};
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return new int[]{0, 0};
    }

    /** 统计某门课当前已选人数（选课满员判断用） */
    /** 已选某门课程的学生账号（用于课程变更时精确通知，排除学号为空） */
    public java.util.List<String> findEnrolledUsernames(String courseId) {
        java.util.List<String> list = new java.util.ArrayList<String>();
        String sql = "SELECT e.username FROM elective e WHERE e.course_id = ? ORDER BY e.username";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseId);
            rs = ps.executeQuery();
            while (rs.next()) {
                String u = rs.getString("username");
                if (u != null && !u.trim().isEmpty()) {
                    list.add(u.trim());
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    public int countSelected(String courseId) {
        String sql = "SELECT COUNT(*) FROM elective WHERE course_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseId);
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
     * 冲突检测结果：冲突课程 + 本课程冲突的那次安排 + 对方课程冲突的那次安排。
     */
    public static class ScheduleConflict {
        private final Course course;
        private final CourseSchedule mine;
        private final CourseSchedule theirs;

        public ScheduleConflict(Course course, CourseSchedule mine, CourseSchedule theirs) {
            this.course = course;
            this.mine = mine;
            this.theirs = theirs;
        }

        public Course getCourse() {
            return course;
        }

        public CourseSchedule getMine() {
            return mine;
        }

        public CourseSchedule getTheirs() {
            return theirs;
        }

        /** 对方课程冲突的那次安排描述，例如 "周一 08:05-09:50（教三-401）" */
        public String getTheirsText() {
            if (theirs == null) {
                return "";
            }
            String loc = theirs.getLocation();
            return theirs.getText() + (loc == null || loc.trim().isEmpty() ? "" : "（" + loc.trim() + "）");
        }
    }

    /**
     * 教师排课冲突：同一教师的其他课程与新安排存在同一天时间重叠即冲突。
     * 编辑课程时传入 excludeCourseId 排除自身。
     */
    public ScheduleConflict findTeacherConflict(String teacher, List<CourseSchedule> target, String excludeCourseId) {
        if (teacher == null || teacher.trim().isEmpty() || target == null || target.isEmpty()) {
            return null;
        }
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, 0 AS selected_count " +
            "FROM course c WHERE c.teacher = ? " +
            (excludeCourseId != null && !excludeCourseId.isEmpty() ? " AND c.course_id <> ? " : "") +
            "ORDER BY c.course_id";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacher.trim());
            if (excludeCourseId != null && !excludeCourseId.isEmpty()) {
                ps.setString(2, excludeCourseId);
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                Course other = mapRowWithCount(rs);
                for (CourseSchedule mine : target) {
                    for (CourseSchedule theirs : other.getSchedules()) {
                        if (TimeUtil.isOverlap(mine, theirs)) {
                            return new ScheduleConflict(other, mine, theirs);
                        }
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return null;
    }

    /**
     * 教室占用冲突：同一教室的其他课程安排与新安排存在同一天时间重叠即冲突。
     * 每次上课地点可不同，因此按 course_schedule.location 匹配（不依赖 course.location 冗余列）。
     * 教室名走 RoomUtil 规范化比较，"教三-401" 与 "教三401"、"教三 401" 视为同一间教室，
     * 避免自由录入的差异写法导致占用冲突漏判。
     */
    public ScheduleConflict findRoomConflict(List<CourseSchedule> target, String excludeCourseId) {
        if (target == null || target.isEmpty()) {
            return null;
        }
        // 把所有教室排课取出，在 Java 层按规范化名称 + 时间重叠比对。
        // 教室总量有限（字典表量级），一次查询即可，避免逐地点拼 SQL 与别名误写。
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, 0 AS selected_count, " +
            "       cs.seq AS cs_seq, cs.day_of_week AS cs_day, cs.start_time AS cs_start, " +
            "       cs.end_time AS cs_end, cs.location AS cs_location " +
            "FROM course_schedule cs JOIN course c ON c.course_id = cs.course_id " +
            (excludeCourseId != null && !excludeCourseId.isEmpty() ? "WHERE cs.course_id <> ? " : "") +
            "ORDER BY cs.course_id, cs.seq";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (excludeCourseId != null && !excludeCourseId.isEmpty()) {
                ps.setString(1, excludeCourseId);
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                String theirRoom = rs.getString("cs_location");
                CourseSchedule theirs = new CourseSchedule(
                        rs.getInt("cs_seq"), rs.getInt("cs_day"),
                        rs.getString("cs_start"), rs.getString("cs_end"), theirRoom);
                for (CourseSchedule mine : target) {
                    if (!RoomUtil.sameRoom(mine.getLocation(), theirRoom)) {
                        continue;
                    }
                    if (TimeUtil.isOverlap(mine, theirs)) {
                        Course other = mapRowWithCount(rs);
                        return new ScheduleConflict(other, mine, theirs);
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return null;
    }

    /**
     * 教室候选列表（供前端 datalist 提示）：优先取教室字典表，回退到排课表中已出现的地点。
     * 未执行 migrate_classroom.sql 时字典表不存在，此处捕获异常后回退，不影响页面加载。
     */
    public List<String> findAllRooms() {
        List<String> rooms = new ArrayList<String>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        String[] sqls = {
                "SELECT name AS room FROM classroom ORDER BY name",
                "SELECT DISTINCT location AS room FROM course_schedule WHERE location IS NOT NULL AND TRIM(location) <> '' ORDER BY room"
        };
        for (String sql : sqls) {
            try {
                conn = DBUtil.getConnection();
                ps = conn.prepareStatement(sql);
                rs = ps.executeQuery();
                while (rs.next()) {
                    String room = rs.getString("room");
                    if (room != null && !room.trim().isEmpty() && !rooms.contains(room.trim())) {
                        rooms.add(room.trim());
                    }
                }
                break; // 取到数据（或字典表为空）即用，不再回退
            } catch (SQLException e) {
                rooms.clear();
                // 字典表不存在时回退到排课表
            } finally {
                DBUtil.close(rs, ps, conn);
                rs = null;
                ps = null;
                conn = null;
            }
        }
        return rooms;
    }

    /**
     * 改课时间后的"事后冲突回查"：找出已选本课程的学生中，
     * 若按新上课安排是否与本人其他已选课程时间撞课。
     * 用于编辑课程时，在保存前兜底检查——只查教师/教室冲突不足以保护学生课表。
     *
     * @param courseId 正在编辑的课程编号
     * @param newSchedules 修改后的上课安排
     * @return 撞课描述（含学生与冲突课程），无冲突返回 null
     */
    public String findStudentConflictAfterEdit(String courseId, List<CourseSchedule> newSchedules) {
        if (courseId == null || courseId.trim().isEmpty() || newSchedules == null || newSchedules.isEmpty()) {
            return null;
        }
        // 已选本课程的学生 → 这些学生的其他选课 → 其他课程的全部排课
        String sql =
            "SELECT e.username, u.realname, c.course_id, c.course_name, " +
            "       cs.day_of_week, cs.start_time, cs.end_time " +
            "FROM elective e " +
            "JOIN elective e2 ON e2.username = e.username AND e2.course_id <> ? " +
            "JOIN course c ON c.course_id = e2.course_id " +
            "JOIN course_schedule cs ON cs.course_id = e2.course_id " +
            "LEFT JOIN user u ON u.username = e.username " +
            "WHERE e.course_id = ? " +
            "ORDER BY e.username, c.course_id, cs.seq";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseId);
            ps.setString(2, courseId);
            rs = ps.executeQuery();
            while (rs.next()) {
                CourseSchedule other = new CourseSchedule(1, rs.getInt("day_of_week"),
                        rs.getString("start_time"), rs.getString("end_time"), "");
                for (CourseSchedule mine : newSchedules) {
                    if (TimeUtil.isOverlap(mine, other)) {
                        String who = rs.getString("realname");
                        if (who == null || who.trim().isEmpty()) {
                            who = rs.getString("username");
                        }
                        return "学生 " + who + "（" + rs.getString("username") + "）已选的《"
                                + rs.getString("course_name") + "》在 " + other.getText()
                                + " 与调整后的上课时间冲突";
                    }
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return null;
    }

    /** 根据编号查询单个课程 */
    public Course findById(String courseId) {
        String sql =
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(e.cnt, 0) AS selected_count " +
            "FROM course c LEFT JOIN ( " +
            "    SELECT course_id, COUNT(*) AS cnt FROM elective GROUP BY course_id " +
            ") e ON c.course_id = e.course_id " +
            "WHERE c.course_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return mapRowWithCount(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return null;
    }

    /**
     * 添加课程 —— 事务：写 course（兼容冗余列）+ course_schedule（多次上课安排）+ course_org
     */
    public boolean addCourse(Course c) {
        String sql = "INSERT INTO course " +
                     "(course_id, course_name, teacher, point, time_1, time_2, location, limited) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
        String orgSql = "INSERT INTO course_org (course_id, org_id) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE org_id = VALUES(org_id)";
        Connection conn = null;
        PreparedStatement ps = null;
        PreparedStatement psOrg = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setString(1, c.getCourseId());
            ps.setString(2, c.getCourseName());
            ps.setString(3, c.getTeacher());
            ps.setInt(4, c.getPoint());
            ps.setString(5, legacyTime1(c));
            ps.setString(6, legacyTime2(c));
            ps.setString(7, legacyLocation(c));
            ps.setInt(8, c.getLimited());
            int rows = ps.executeUpdate();
            if (rows > 0) {
                saveSchedules(conn, c.getCourseId(), c.getSchedules());
                if (c.getOrgId() > 0) {
                    psOrg = conn.prepareStatement(orgSql);
                    psOrg.setString(1, c.getCourseId());
                    psOrg.setLong(2, c.getOrgId());
                    psOrg.executeUpdate();
                }
            }
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ignored) {
            }
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps);
            DBUtil.close(psOrg, conn);
        }
    }

    /**
     * 编辑课程（事务）：课程编号变更时同步更新 elective 与 course_schedule 中的课程编号，
     * 并重写多次上课安排；其余字段全部可改。
     */
    public boolean updateCourse(Course c, String oldCourseId) {
        Connection conn = null;
        PreparedStatement psElective = null;
        PreparedStatement psCourse = null;
        PreparedStatement psDelSched = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            if (!oldCourseId.equals(c.getCourseId())) {
                psElective = conn.prepareStatement("UPDATE elective SET course_id = ? WHERE course_id = ?");
                psElective.setString(1, c.getCourseId());
                psElective.setString(2, oldCourseId);
                psElective.executeUpdate();
                // 先清掉旧编号下的上课安排，避免主键更新时被外键约束挡住
                psDelSched = conn.prepareStatement("DELETE FROM course_schedule WHERE course_id = ?");
                psDelSched.setString(1, oldCourseId);
                psDelSched.executeUpdate();
            }

            psCourse = conn.prepareStatement(
                "UPDATE course SET course_id = ?, course_name = ?, teacher = ?, point = ?, " +
                "       time_1 = ?, time_2 = ?, location = ?, limited = ? " +
                "WHERE course_id = ?");
            psCourse.setString(1, c.getCourseId());
            psCourse.setString(2, c.getCourseName());
            psCourse.setString(3, c.getTeacher());
            psCourse.setInt(4, c.getPoint());
            psCourse.setString(5, legacyTime1(c));
            psCourse.setString(6, legacyTime2(c));
            psCourse.setString(7, legacyLocation(c));
            psCourse.setInt(8, c.getLimited());
            psCourse.setString(9, oldCourseId);
            int rows = psCourse.executeUpdate();

            if (rows > 0) {
                // 重写上课安排（编号未变时也要先删后插；编号变更时上面已删除，这里再删一次幂等）
                saveSchedules(conn, c.getCourseId(), c.getSchedules());
                if (c.getOrgId() > 0) {
                    PreparedStatement psOrg = conn.prepareStatement(
                        "INSERT INTO course_org (course_id, org_id) VALUES (?, ?) " +
                        "ON DUPLICATE KEY UPDATE org_id = VALUES(org_id)");
                    psOrg.setString(1, c.getCourseId());
                    psOrg.setLong(2, c.getOrgId());
                    psOrg.executeUpdate();
                    DBUtil.close(psOrg);
                }
            }

            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(psElective);
            DBUtil.close(psDelSched);
            DBUtil.close(psCourse, conn);
        }
    }

    /** 保存一门课的全部上课安排（先删后插，在同一事务内执行） */
    private void saveSchedules(Connection conn, String courseId, List<CourseSchedule> schedules)
            throws SQLException {
        PreparedStatement del = conn.prepareStatement("DELETE FROM course_schedule WHERE course_id = ?");
        try {
            del.setString(1, courseId);
            del.executeUpdate();
        } finally {
            DBUtil.close(del);
        }
        if (schedules == null || schedules.isEmpty()) {
            return;
        }
        PreparedStatement ins = conn.prepareStatement(
            "INSERT INTO course_schedule (course_id, seq, day_of_week, start_time, end_time, location) " +
            "VALUES (?, ?, ?, ?, ?, ?)");
        try {
            for (int i = 0; i < schedules.size(); i++) {
                CourseSchedule sc = schedules.get(i);
                ins.setString(1, courseId);
                ins.setInt(2, i + 1);
                ins.setInt(3, sc.getDayOfWeek());
                ins.setString(4, sc.getStartTime());
                ins.setString(5, sc.getEndTime());
                ins.setString(6, sc.getLocation());
                ins.addBatch();
            }
            ins.executeBatch();
        } finally {
            DBUtil.close(ins);
        }
    }

    /** 旧冗余列 time_1：取第一次上课安排换算出的旧编码（无安排时沿用原值） */
    private String legacyTime1(Course c) {
        if (c.getSchedules() != null && !c.getSchedules().isEmpty()) {
            CourseSchedule s0 = c.getSchedules().get(0);
            return TimeUtil.legacyCode(s0.getDayOfWeek(), s0.getStartTime());
        }
        return c.getTime1() == null ? "11" : c.getTime1();
    }

    /** 旧冗余列 time_2：取第二次上课安排（只有一次课时重复第一次，保证非空约束） */
    private String legacyTime2(Course c) {
        if (c.getSchedules() != null && !c.getSchedules().isEmpty()) {
            CourseSchedule s = c.getSchedules().size() > 1 ? c.getSchedules().get(1) : c.getSchedules().get(0);
            return TimeUtil.legacyCode(s.getDayOfWeek(), s.getStartTime());
        }
        return c.getTime2() == null ? "11" : c.getTime2();
    }

    /** 旧冗余列 location：取第一次上课地点 */
    private String legacyLocation(Course c) {
        if (c.getSchedules() != null && !c.getSchedules().isEmpty()) {
            return c.getSchedules().get(0).getLocation();
        }
        return c.getLocation() == null ? "" : c.getLocation();
    }

    /** 调整限选人数 —— 教师端敏感操作，调用方负责写操作日志 */
    public boolean updateLimit(String courseId, int limited) {
        String sql = "UPDATE course SET limited = ? WHERE course_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, limited);
            ps.setString(2, courseId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 删除课程及其选课记录（事务）—— 教师端敏感操作，调用方负责写操作日志。
     * elective 外键引用 course，必须先删子表再删主表，否则会外键冲突；
     * 扩展表 course_org（开课院系）与 elective_time（选课时间）没有外键约束，
     * 必须在同一事务内一并清理，避免残留指向已删除课程的脏数据。
     */
    public boolean deleteCourseCascade(String courseId) {
        Connection conn = null;
        PreparedStatement delElective = null;
        PreparedStatement delTime = null;
        PreparedStatement delOrg = null;
        PreparedStatement delCourse = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            delElective = conn.prepareStatement("DELETE FROM elective WHERE course_id = ?");
            delElective.setString(1, courseId);
            delElective.executeUpdate();

            // 扩展表可能未建（旧库），清理失败不影响主流程
            try {
                delTime = conn.prepareStatement("DELETE FROM elective_time WHERE course_id = ?");
                delTime.setString(1, courseId);
                delTime.executeUpdate();
            } catch (SQLException ignored) {
            }
            try {
                delOrg = conn.prepareStatement("DELETE FROM course_org WHERE course_id = ?");
                delOrg.setString(1, courseId);
                delOrg.executeUpdate();
            } catch (SQLException ignored) {
            }

            delCourse = conn.prepareStatement("DELETE FROM course WHERE course_id = ?");
            delCourse.setString(1, courseId);
            int rows = delCourse.executeUpdate();

            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(delElective);
            DBUtil.close(delTime);
            DBUtil.close(delOrg);
            DBUtil.close(delCourse, conn);
        }
    }

    /**
     * 课程概览统计：课程总数、累计选课人次、开放中课程数、已满课程数。
     * 来自真实数据表 course / elective，供登录后的课程管理页或后续数据看板使用；
     * 登录页不调用，也不会在登录前暴露业务数据。
     */
    public Map<String, Integer> getPortalStats() {
        Map<String, Integer> m = new HashMap<>();
        m.put("courses", 0);
        m.put("selections", 0);
        m.put("open", 0);
        m.put("full", 0);

        String sql =
            "SELECT " +
            "  (SELECT COUNT(*) FROM course) AS courses, " +
            "  (SELECT COUNT(*) FROM elective) AS selections, " +
            "  (SELECT COUNT(*) FROM course c LEFT JOIN " +
            "     (SELECT course_id, COUNT(*) cnt FROM elective GROUP BY course_id) e " +
            "     ON c.course_id = e.course_id " +
            "   WHERE IFNULL(e.cnt, 0) < c.limited) AS open_courses, " +
            "  (SELECT COUNT(*) FROM course c LEFT JOIN " +
            "     (SELECT course_id, COUNT(*) cnt FROM elective GROUP BY course_id) e " +
            "     ON c.course_id = e.course_id " +
            "   WHERE IFNULL(e.cnt, 0) >= c.limited) AS full_courses";

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            if (rs.next()) {
                m.put("courses", rs.getInt("courses"));
                m.put("selections", rs.getInt("selections"));
                m.put("open", rs.getInt("open_courses"));
                m.put("full", rs.getInt("full_courses"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return m;
    }

    /**
     * 数据看板：按学分分组统计课程数（学分分布）。
     * 纯 SQL 聚合，不引入任何第三方库。
     */
    public List<Integer[]> getCreditDistribution() {
        List<Integer[]> list = new ArrayList<>();
        String sql = "SELECT point, COUNT(*) AS cnt FROM course GROUP BY point ORDER BY point";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Integer[]{rs.getInt("point"), rs.getInt("cnt")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 数据看板：按教师分组统计承担课程数与选课学生数（教师工作量）。
     */
    public List<Object[]> getTeacherWorkload() {
        List<Object[]> list = new ArrayList<>();
        String sql =
            "SELECT c.teacher AS teacher, COUNT(*) AS courses, " +
            "       (SELECT COUNT(DISTINCT e.username) FROM elective e " +
            "        JOIN course c2 ON e.course_id = c2.course_id " +
            "        WHERE c2.teacher = c.teacher) AS students " +
            "FROM course c " +
            "GROUP BY c.teacher ORDER BY students DESC, c.teacher";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{rs.getString("teacher"),
                                      rs.getInt("courses"),
                                      rs.getInt("students")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /**
     * 课程管理列表（分页 + 关键词 + 组织筛选 + 排序）：SQL 层过滤，白名单排序防注入。
     * sort：id / name / selected / limit；dir：asc / desc
     */
    public List<Course> findPageForStaff(String kw, List<Long> orgIds, String sort, String dir,
                                         int offset, int size) {
        return findPageForStaff(kw, orgIds, null, sort, dir, offset, size);
    }

    /**
     * 课程管理列表：在关键词 / 组织筛选基础上，可按授课教师过滤（本人课程）。
     * teacher 为 null 或空时不过滤。
     */
    public List<Course> findPageForStaff(String kw, List<Long> orgIds, String teacher, String sort, String dir,
                                         int offset, int size) {
        StringBuilder sql = new StringBuilder(
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(co.org_id, 0) AS org_id, IFNULL(o.name, '') AS org_name, " +
            "       IFNULL(e.cnt, 0) AS selected_count " +
            "FROM course c " +
            "LEFT JOIN (SELECT course_id, COUNT(*) AS cnt FROM elective GROUP BY course_id) e " +
            "       ON c.course_id = e.course_id " +
            "LEFT JOIN course_org co ON c.course_id = co.course_id " +
            "LEFT JOIN org_unit o ON co.org_id = o.id " +
            "WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        appendCourseFilters(sql, params, kw, orgIds, teacher);
        String orderCol;
        if ("name".equals(sort)) {
            orderCol = "c.course_name";
        } else if ("selected".equals(sort)) {
            orderCol = "IFNULL(e.cnt, 0)";
        } else if ("limit".equals(sort)) {
            orderCol = "c.limited";
        } else {
            orderCol = "c.course_id";
        }
        String orderDir = "desc".equalsIgnoreCase(dir) ? "DESC" : "ASC";
        sql.append(" ORDER BY ").append(orderCol).append(' ').append(orderDir)
           .append(", c.course_id ASC LIMIT ?, ?");
        params.add(offset);
        params.add(size);

        List<Course> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRowWithOrg(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    public int countForStaff(String kw, List<Long> orgIds) {
        return countForStaff(kw, orgIds, null);
    }

    public int countForStaff(String kw, List<Long> orgIds, String teacher) {
        StringBuilder sql = new StringBuilder(
            "SELECT COUNT(*) FROM course c " +
            "LEFT JOIN course_org co ON c.course_id = co.course_id WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        appendCourseFilters(sql, params, kw, orgIds, teacher);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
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

    private void appendCourseFilters(StringBuilder sql, List<Object> params,
                                     String kw, List<Long> orgIds, String teacher) {
        if (kw != null && !kw.trim().isEmpty()) {
            String like = "%" + kw.trim() + "%";
            sql.append(" AND (c.course_id LIKE ? OR c.course_name LIKE ? OR c.teacher LIKE ?) ");
            params.add(like);
            params.add(like);
            params.add(like);
        }
        if (teacher != null && !teacher.trim().isEmpty()) {
            sql.append(" AND c.teacher = ? ");
            params.add(teacher.trim());
        }
        if (orgIds != null && !orgIds.isEmpty()) {
            sql.append(" AND co.org_id IN (");
            for (int i = 0; i < orgIds.size(); i++) {
                if (i > 0) {
                    sql.append(',');
                }
                sql.append('?');
                params.add(orgIds.get(i));
            }
            sql.append(')');
        }
    }

    /** 统计报表：按院系统计课程数、选课人次、覆盖学生数（课程归属专业，按专业所属院系归并；扩展表 course_org 关联） */
    public List<Object[]> getOrgReport(List<Long> orgIds, String teacher) {
        List<Object[]> list = new ArrayList<>();
        StringBuilder sql = new StringBuilder(
            "SELECT COALESCE(p.name, o.name, '未分配院系') AS org_name, " +
            "       COUNT(DISTINCT c.course_id) AS courses, " +
            "       COUNT(el.username) AS selections, " +
            "       COUNT(DISTINCT u.username) AS students " +
            "FROM course c " +
            "LEFT JOIN course_org co ON c.course_id = co.course_id " +
            "LEFT JOIN org_unit o ON co.org_id = o.id " +
            "LEFT JOIN org_unit p ON o.parent_id = p.id " +
            "LEFT JOIN elective el ON c.course_id = el.course_id " +
            "LEFT JOIN `user` u ON el.username = u.username AND u.role = '0' " +
            "WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        if (orgIds != null && !orgIds.isEmpty()) {
            sql.append("AND co.org_id IN (");
            for (int i = 0; i < orgIds.size(); i++) {
                if (i > 0) {
                    sql.append(',');
                }
                sql.append('?');
                params.add(orgIds.get(i));
            }
            sql.append(") ");
        }
        if (teacher != null && !teacher.trim().isEmpty()) {
            sql.append("AND c.teacher LIKE ? ");
            params.add("%" + teacher.trim() + "%");
        }
        sql.append("GROUP BY COALESCE(p.name, o.name, '未分配院系') ORDER BY selections DESC");
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{rs.getString("org_name"),
                                      rs.getInt("courses"),
                                      rs.getInt("selections"),
                                      rs.getInt("students")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 统计报表：当前筛选条件下参与选课的学生数（按院系（含下属专业）/ 授课教师过滤） */
    public int countStudentsByFilter(List<Long> orgIds, String teacher) {
        StringBuilder sql = new StringBuilder(
            "SELECT COUNT(DISTINCT e.username) FROM elective e " +
            "JOIN course c ON e.course_id = c.course_id " +
            "JOIN `user` u ON e.username = u.username AND u.role = '0' " +
            "LEFT JOIN course_org co ON c.course_id = co.course_id WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        if (orgIds != null && !orgIds.isEmpty()) {
            sql.append("AND co.org_id IN (");
            for (int i = 0; i < orgIds.size(); i++) {
                if (i > 0) {
                    sql.append(',');
                }
                sql.append('?');
                params.add(orgIds.get(i));
            }
            sql.append(") ");
        }
        if (teacher != null && !teacher.trim().isEmpty()) {
            sql.append("AND c.teacher LIKE ? ");
            params.add("%" + teacher.trim() + "%");
        }
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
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

    /** 统计报表：按课程统计（可选按院系（含下属专业）/ 教师筛选），含已选人数与选课率 */
    public List<Course> findReportCourses(List<Long> orgIds, String teacher) {
        StringBuilder sql = new StringBuilder(
            "SELECT c.course_id, c.course_name, c.teacher, c.point, " +
            "       c.time_1, c.time_2, c.location, c.limited, " +
            "       IFNULL(co.org_id, 0) AS org_id, IFNULL(o.name, '') AS org_name, " +
            "       IFNULL(e.cnt, 0) AS selected_count " +
            "FROM course c " +
            "LEFT JOIN (SELECT course_id, COUNT(*) AS cnt FROM elective GROUP BY course_id) e " +
            "       ON c.course_id = e.course_id " +
            "LEFT JOIN course_org co ON c.course_id = co.course_id " +
            "LEFT JOIN org_unit o ON co.org_id = o.id WHERE 1 = 1 ");
        List<Object> params = new ArrayList<Object>();
        if (orgIds != null && !orgIds.isEmpty()) {
            sql.append(" AND co.org_id IN (");
            for (int i = 0; i < orgIds.size(); i++) {
                if (i > 0) {
                    sql.append(',');
                }
                sql.append('?');
                params.add(orgIds.get(i));
            }
            sql.append(") ");
        }
        if (teacher != null && !teacher.trim().isEmpty()) {
            sql.append(" AND c.teacher LIKE ? ");
            params.add("%" + teacher.trim() + "%");
        }
        sql.append(" ORDER BY IFNULL(e.cnt, 0) DESC, c.course_id ASC");
        List<Course> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRowWithOrg(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 统计报表：近 N 天选课趋势（基于扩展表 elective_time） */
    public List<Object[]> getSelectTrend(int days) {
        List<Object[]> list = new ArrayList<>();
        String sql =
            "SELECT DATE_FORMAT(d.dt, '%m-%d') AS day_label, IFNULL(t.cnt, 0) AS cnt " +
            "FROM ( " +
            "  SELECT DATE_SUB(CURDATE(), INTERVAL seq DAY) AS dt FROM ( " +
            "    SELECT 0 AS seq UNION ALL SELECT 1 UNION ALL SELECT 2 UNION ALL SELECT 3 " +
            "    UNION ALL SELECT 4 UNION ALL SELECT 5 UNION ALL SELECT 6 " +
            "  ) nums WHERE seq < ? " +
            ") d " +
            "LEFT JOIN ( " +
            "  SELECT DATE(choose_time) AS d2, COUNT(*) AS cnt " +
            "  FROM elective_time WHERE choose_time >= DATE_SUB(CURDATE(), INTERVAL ? DAY) " +
            "  GROUP BY DATE(choose_time) " +
            ") t ON d.dt = t.d2 ORDER BY d.dt ASC";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setInt(1, days);
            ps.setInt(2, days - 1);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new Object[]{rs.getString("day_label"), rs.getInt("cnt")});
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 按课程编号读取开课专业（扩展表 course_org） */
    public long findOrgId(String courseId) {
        String sql = "SELECT org_id FROM course_org WHERE course_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    private Course mapRowWithOrg(ResultSet rs) throws SQLException {
        Course c = mapRowWithCount(rs);
        c.setOrgId(rs.getLong("org_id"));
        c.setOrgName(rs.getString("org_name"));
        return c;
    }

    private Course mapRowWithCount(ResultSet rs) throws SQLException {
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
        c.setSchedules(loadSchedules(c.getCourseId(), c.getTime1(), c.getTime2(), c.getLocation()));
        return c;
    }

    /** 查询一门课的全部上课安排；表中无记录时按旧时间编码兜底生成，保证页面始终有可展示的安排 */
    public List<CourseSchedule> loadSchedules(String courseId, String time1, String time2, String location) {
        List<CourseSchedule> list = new ArrayList<CourseSchedule>();
        if (courseId == null || courseId.trim().isEmpty()) {
            return list;
        }
        String sql = "SELECT seq, day_of_week, start_time, end_time, location " +
                     "FROM course_schedule WHERE course_id = ? ORDER BY seq";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, courseId);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(new CourseSchedule(rs.getInt("seq"), rs.getInt("day_of_week"),
                        rs.getString("start_time"), rs.getString("end_time"), rs.getString("location")));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        if (list.isEmpty()) {
            CourseSchedule s1 = TimeUtil.scheduleFromCode(time1, location, 1);
            if (s1 != null) {
                list.add(s1);
            }
            CourseSchedule s2 = TimeUtil.scheduleFromCode(time2, location, list.size() + 1);
            if (s2 != null) {
                list.add(s2);
            }
        }
        return list;
    }
}
