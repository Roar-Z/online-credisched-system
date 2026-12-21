package com.course.servlet;

import com.course.dao.ElectiveDao;
import com.course.entity.Course;
import com.course.entity.CourseSchedule;
import com.course.entity.CourseSlot;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.TimeUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 学生选课结果浏览 Servlet（文档：viewCourse 页面）
 * 列出当前学生已选课程及总学分，并构建个人周课表与选课概览数据。
 * 课表按每门课的全部上课安排（1~10 次）自动落格：行 = 开始时间落入的五大节，列 = 周一~周五，
 * 同一格可放多门不冲突的课。
 */
@WebServlet(urlPatterns = "/student/view", name = "MyCoursesServlet")
public class MyCoursesServlet extends HttpServlet {

    private final ElectiveDao electiveDao = new ElectiveDao();

    /** 五个上课时段时间文本，与 TimeUtil 的时段定义保持一致 */
    private static final String[] PERIODS = {
            "08:05-09:50",
            "10:15-12:00",
            "13:35-15:20",
            "15:45-17:30",
            "18:30-20:45"
    };

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        List<Course> courses = electiveDao.findMyCourses(user.getUsername());
        int totalCredits = electiveDao.sumCredits(user.getUsername());

        // 构建周课表：把每门课的每一次上课安排落到"周几×时段"网格中。
        // key 为 day*10+period（如周一第1节=11），value 为该格内的课程时段列表（可多门）。
        Map<Integer, List<CourseSlot>> schedule = new HashMap<Integer, List<CourseSlot>>();
        Set<String> teachers = new HashSet<String>();
        int weekPeriods = 0;
        for (Course c : courses) {
            // 按课程编号末位稳定分配配色(1~5)，同一课程的各次课同色
            int color = 1;
            if (c.getCourseId() != null && !c.getCourseId().isEmpty()) {
                char last = c.getCourseId().charAt(c.getCourseId().length() - 1);
                color = Character.isDigit(last) ? (last - '0') % 5 + 1 : 1;
            }
            c.setColorIndex(color);
            List<CourseSchedule> list = c.getSchedules();
            for (int i = 0; i < list.size(); i++) {
                putSlot(schedule, c, list.get(i));
            }
            weekPeriods += c.getWeekPeriods();
            if (c.getTeacher() != null && !c.getTeacher().trim().isEmpty()) {
                teachers.add(c.getTeacher());
            }
        }

        // 转成 5×5 网格（行=时段1~5，列=周一~周五），空格给空列表便于 JSP 顺序遍历
        List<List<List<CourseSlot>>> grid = new ArrayList<List<List<CourseSlot>>>();
        for (int p = 1; p <= 5; p++) {
            List<List<CourseSlot>> row = new ArrayList<List<CourseSlot>>();
            for (int d = 1; d <= 5; d++) {
                List<CourseSlot> cell = schedule.get(d * 10 + p);
                row.add(cell == null ? new ArrayList<CourseSlot>() : cell);
            }
            grid.add(row);
        }

        request.setAttribute("courses", courses);
        request.setAttribute("totalCredits", totalCredits);
        request.setAttribute("grid", grid);
        request.setAttribute("periods", PERIODS);
        request.setAttribute("teacherCount", teachers.size());
        request.setAttribute("weekPeriods", weekPeriods);
        // 本学期学分进度条：复用全局常量，页面不写死上限/预警线
        com.course.entity.SystemSetting setting = new com.course.dao.SettingDao().get();
        request.setAttribute("maxCredits", setting.getMaxCredits());
        request.setAttribute("minCredits", setting.getMinCredits());
        request.setAttribute("maxCourses", setting.getMaxCourses());
        // 选课通道关闭或不在起止时间内时，页面禁用退选按钮（服务端同样会拦截）
        request.setAttribute("selectBlockReason", new com.course.dao.SettingDao().getSelectBlockReason());
        request.setAttribute("creditPercent",
                (int) Math.round(totalCredits * 100.0 / Math.max(1, setting.getMaxCredits())));
        request.getRequestDispatcher("/viewCourse.jsp").forward(request, response);
    }

    /** 将一次上课安排按"星期 + 开始时间所在节次"填入课表网格，同一格允许多门课叠加 */
    private void putSlot(Map<Integer, List<CourseSlot>> schedule, Course course, CourseSchedule item) {
        if (item == null) {
            return;
        }
        int day = item.getDayOfWeek();
        int period = TimeUtil.periodOfStart(item.getStartTime());
        if (day < 1 || day > 5 || period < 1 || period > 5) {
            return;
        }
        Integer key = day * 10 + period;
        List<CourseSlot> cell = schedule.get(key);
        if (cell == null) {
            cell = new ArrayList<CourseSlot>();
            schedule.put(key, cell);
        }
        // 同一门课在同一大节有多次课时合并为一个格子条目，地点去重拼接，避免看起来重复的课程卡片
        String cid = course.getCourseId();
        for (int i = 0; i < cell.size(); i++) {
            CourseSlot exist = cell.get(i);
            if (exist.getCourse() != null && cid != null
                    && cid.equals(exist.getCourse().getCourseId())) {
                exist.appendLocation(item.getLocation());
                return;
            }
        }
        cell.add(new CourseSlot(course, item));
    }
}
