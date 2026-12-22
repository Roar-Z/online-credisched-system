package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.ElectiveDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 个人档案动态统计：供右上角「个人信息」弹窗 AJAX 拉取。
 * 路径放在 /profileStats（不受 AuthFilter 角色过滤限制），本 Servlet 自行校验登录。
 * 按角色返回不同统计：学生看学业概览，教师看本人教学概览，管理员看全局教学概览。
 */
@WebServlet(urlPatterns = "/profileStats", name = "ProfileStatsServlet")
public class ProfileStatsServlet extends HttpServlet {

    private final ElectiveDao electiveDao = new ElectiveDao();
    private final CourseDao courseDao = new CourseDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");

        HttpSession session = request.getSession(false);
        User me = session == null ? null : (User) session.getAttribute(Constants.SESSION_USER);
        if (me == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
            return;
        }

        StringBuilder json = new StringBuilder("{");
        Object lastLogin = session.getAttribute(Constants.LAST_LOGIN_TIME);
        json.append("\"lastLogin\":\"").append(ApiUtil.escape(lastLogin == null ? "" : String.valueOf(lastLogin))).append('"');
        if (Constants.isStaff(me.getRole())) {
            appendTeacherStats(json, me);
        } else {
            appendStudentStats(json, me);
        }
        json.append('}');
        ApiUtil.write(response, ApiUtil.SUCCESS, "获取成功", json.toString());
    }

    /** 学生：已选课程、已修学分、授课教师数、授课节次、选课/学分进度 */
    private void appendStudentStats(StringBuilder json, User me) {
        String username = me.getUsername();
        List<Course> courses = electiveDao.findMyCourses(username);
        int credits = electiveDao.sumCredits(username);
        Set<String> teachers = new HashSet<String>();
        int periods = 0;
        for (Course c : courses) {
            if (c.getTeacher() != null && !c.getTeacher().trim().isEmpty()) {
                teachers.add(c.getTeacher().trim());
            }
            periods += c.getWeekPeriods(); // 按课程每周全部上课安排折算（1~10 次）
        }
        json.append(",\"role\":\"student\"");
        json.append(",\"courseCount\":").append(courses.size());
        json.append(",\"credits\":").append(credits);
        json.append(",\"teacherCount\":").append(teachers.size());
        json.append(",\"periods\":").append(periods);
        com.course.entity.SystemSetting setting = new com.course.dao.SettingDao().get();
        json.append(",\"maxCredits\":").append(setting.getMaxCredits());
        json.append(",\"minCredits\":").append(setting.getMinCredits());
        json.append(",\"maxCourses\":").append(setting.getMaxCourses());
    }

    /** 教师：主讲课程、开课学分、授课学生、累计选课人次；管理员：全部课程与全部选课学生 */
    private void appendTeacherStats(StringBuilder json, User me) {
        boolean admin = me.isAdmin();
        String teacher = me.getRealname();
        List<Course> courses = admin
                ? courseDao.findAllWithCount()
                : courseDao.findByTeacherWithCount(teacher);
        int credits = 0;
        int selections = 0;
        for (Course c : courses) {
            credits += c.getPoint();
            selections += c.getSelectedCount();
        }
        int students = admin
                ? electiveDao.countStudentsWithElective()
                : electiveDao.countStudentsOfTeacher(teacher);
        json.append(",\"role\":\"").append(admin ? "admin" : "teacher").append('"');
        json.append(",\"courseCount\":").append(courses.size());
        json.append(",\"credits\":").append(credits);
        json.append(",\"studentCount\":").append(students);
        json.append(",\"selections\":").append(selections);
    }

}
