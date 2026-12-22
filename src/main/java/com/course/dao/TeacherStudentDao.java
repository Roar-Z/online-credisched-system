package com.course.dao;

import com.course.entity.Course;
import com.course.entity.TeacherStudent;
import com.course.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 教师端「学生管理」数据访问层。
 * <p>
 * 口径严格限定：学生范围 = 选修了该教师承担课程（course.teacher = 教师姓名）的在读学生
 * （user.role = '0'，elective 中存在该教师课程的选课记录），不包含同班未选其课程的学生。
 * 所属班级取 user_org 中 type = '3' 的班级组织；总学分 / 已选门数实时聚合全部选课。
 */
public class TeacherStudentDao {

    /** 选课学生主查询：外层仅取选修了本人课程的学生，班级与学分通过派生表聚合避免重复计数 */
    private static final String BASE_SELECT =
        "SELECT u.username, u.realname, " +
        "       IFNULL(cls.class_names, '') AS class_names, " +
        "       IFNULL(cls.class_ids, '') AS class_ids, " +
        "       IFNULL(enr.total_courses, 0) AS total_courses, " +
        "       IFNULL(enr.total_credits, 0) AS total_credits, " +
        "       IFNULL(mine.my_courses, 0) AS my_courses, " +
        "       IFNULL(mine.my_credits, 0) AS my_credits " +
        "FROM `user` u " +
        "JOIN (SELECT DISTINCT e.username FROM elective e " +
        "      JOIN course c ON c.course_id = e.course_id WHERE c.teacher = ?) taught " +
        "  ON taught.username = u.username " +
        "LEFT JOIN (SELECT uo.username, " +
        "                  GROUP_CONCAT(DISTINCT o.name ORDER BY o.id SEPARATOR '、') AS class_names, " +
        "                  GROUP_CONCAT(DISTINCT o.id ORDER BY o.id SEPARATOR ',') AS class_ids " +
        "           FROM user_org uo JOIN org_unit o ON o.id = uo.org_id AND o.type = '3' " +
        "           GROUP BY uo.username) cls ON cls.username = u.username " +
        "LEFT JOIN (SELECT e.username, COUNT(DISTINCT e.course_id) AS total_courses, " +
        "                  IFNULL(SUM(c.point), 0) AS total_credits " +
        "           FROM elective e JOIN course c ON c.course_id = e.course_id " +
        "           GROUP BY e.username) enr ON enr.username = u.username " +
        "LEFT JOIN (SELECT e.username, COUNT(DISTINCT e.course_id) AS my_courses, " +
        "                  IFNULL(SUM(c.point), 0) AS my_credits " +
        "           FROM elective e JOIN course c ON c.course_id = e.course_id " +
        "           WHERE c.teacher = ? GROUP BY e.username) mine ON mine.username = u.username ";

    private static final String BASE_COUNT =
        "SELECT COUNT(DISTINCT u.username) FROM `user` u " +
        "JOIN (SELECT DISTINCT e.username FROM elective e " +
        "      JOIN course c ON c.course_id = e.course_id WHERE c.teacher = ?) taught " +
        "  ON taught.username = u.username ";

    /** 分页查询所带学生；sort 白名单：username / realname / class / totalCredits */
    public List<TeacherStudent> findPage(String teacher, String keyword, Long classId,
                                         String courseId, String sort, String dir,
                                         int offset, int size) {
        List<Object> params = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        sql.append("WHERE u.role = '0' ");
        // 主查询中的两个 teacher 占位符：taught 与 mine
        params.add(teacher);
        params.add(teacher);
        appendFilters(sql, params, keyword, classId, courseId);
        String orderCol;
        if ("realname".equals(sort)) {
            orderCol = "u.realname";
        } else if ("class".equals(sort)) {
            orderCol = "class_names";
        } else if ("totalCredits".equals(sort)) {
            orderCol = "total_credits";
        } else {
            orderCol = "u.username";
        }
        String orderDir = "desc".equalsIgnoreCase(dir) ? "DESC" : "ASC";
        sql.append(" ORDER BY ").append(orderCol).append(' ').append(orderDir)
           .append(", u.username ASC LIMIT ?, ?");
        params.add(offset);
        params.add(size);
        return queryStudents(sql.toString(), params);
    }

    /** 导出用：同筛选条件的全部所带学生（不分页） */
    public List<TeacherStudent> findAll(String teacher, String keyword, Long classId,
                                       String courseId, String sort, String dir) {
        List<Object> params = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder(BASE_SELECT);
        sql.append("WHERE u.role = '0' ");
        params.add(teacher);
        params.add(teacher);
        appendFilters(sql, params, keyword, classId, courseId);
        String orderCol;
        if ("realname".equals(sort)) {
            orderCol = "u.realname";
        } else if ("class".equals(sort)) {
            orderCol = "class_names";
        } else if ("totalCredits".equals(sort)) {
            orderCol = "total_credits";
        } else {
            orderCol = "u.username";
        }
        String orderDir = "desc".equalsIgnoreCase(dir) ? "DESC" : "ASC";
        sql.append(" ORDER BY ").append(orderCol).append(' ').append(orderDir)
           .append(", u.username ASC");
        return queryStudents(sql.toString(), params);
    }

    /** 当前筛选条件下的所带学生数 */
    public int count(String teacher, String keyword, Long classId, String courseId) {
        List<Object> params = new ArrayList<Object>();
        StringBuilder sql = new StringBuilder(BASE_COUNT);
        sql.append("WHERE u.role = '0' ");
        params.add(teacher);
        appendFilters(sql, params, keyword, classId, courseId);
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Long) {
                    ps.setLong(i + 1, (Long) p);
                } else {
                    ps.setString(i + 1, String.valueOf(p));
                }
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

    /** 校验学生是否在教师所带范围内（选修本人承担课程的在读学生），用于重置密码等服务端权限校验 */
    public boolean isTaughtStudent(String teacher, String username) {
        if (teacher == null || username == null) {
            return false;
        }
        String sql =
            "SELECT 1 FROM `user` u " +
            "JOIN elective e ON e.username = u.username " +
            "JOIN course c ON c.course_id = e.course_id " +
            "WHERE u.role = '0' AND u.username = ? AND c.teacher = ? LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setString(2, teacher);
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 为当前页学生补全「本人课程」明细（仅查询该教师本人承担的课程） */
    public void fillMyCourses(String teacher, List<TeacherStudent> students) {
        if (students == null || students.isEmpty()) {
            return;
        }
        Map<String, TeacherStudent> map = new HashMap<String, TeacherStudent>();
        StringBuilder in = new StringBuilder();
        for (int i = 0; i < students.size(); i++) {
            TeacherStudent s = students.get(i);
            map.put(s.getUsername(), s);
            if (i > 0) {
                in.append(',');
            }
            in.append('?');
        }
        String sql =
            "SELECT e.username, c.course_id, c.course_name, c.point " +
            "FROM elective e JOIN course c ON c.course_id = e.course_id " +
            "WHERE c.teacher = ? AND e.username IN (" + in + ") " +
            "ORDER BY e.username, c.course_id";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacher);
            for (int i = 0; i < students.size(); i++) {
                ps.setString(i + 2, students.get(i).getUsername());
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                TeacherStudent owner = map.get(rs.getString("username"));
                if (owner == null) {
                    continue;
                }
                Course c = new Course();
                c.setCourseId(rs.getString("course_id"));
                c.setCourseName(rs.getString("course_name"));
                c.setPoint(rs.getInt("point"));
                owner.getMyCourseList().add(c);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 追加筛选条件。classId 已在 Servlet 校验为本人所带班级；
     * courseId 已在 Servlet 校验为本人承担课程，防止越权拼接查询。
     */
    private void appendFilters(StringBuilder sql, List<Object> params,
                               String keyword, Long classId, String courseId) {
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append("AND (u.username LIKE ? OR u.realname LIKE ?) ");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (classId != null && classId.longValue() > 0L) {
            sql.append("AND EXISTS (SELECT 1 FROM user_org uof JOIN org_unit oc ON oc.id = uof.org_id " +
                       "WHERE uof.username = u.username AND oc.type = '3' AND oc.id = ?) ");
            params.add(classId);
        }
        if (courseId != null && !courseId.trim().isEmpty()) {
            sql.append("AND EXISTS (SELECT 1 FROM elective ef WHERE ef.username = u.username AND ef.course_id = ?) ");
            params.add(courseId.trim());
        }
    }

    private List<TeacherStudent> queryStudents(String sql, List<Object> params) {
        List<TeacherStudent> list = new ArrayList<TeacherStudent>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) {
                Object p = params.get(i);
                if (p instanceof Long) {
                    ps.setLong(i + 1, (Long) p);
                } else if (p instanceof Integer) {
                    ps.setInt(i + 1, (Integer) p);
                } else {
                    ps.setString(i + 1, String.valueOf(p));
                }
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                TeacherStudent s = new TeacherStudent();
                s.setUsername(rs.getString("username"));
                s.setRealname(rs.getString("realname"));
                s.setClassName(rs.getString("class_names"));
                s.setClassIds(rs.getString("class_ids"));
                s.setTotalCourses(rs.getInt("total_courses"));
                s.setTotalCredits(rs.getInt("total_credits"));
                s.setMyCourses(rs.getInt("my_courses"));
                s.setMyCredits(rs.getInt("my_credits"));
                list.add(s);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }
}
