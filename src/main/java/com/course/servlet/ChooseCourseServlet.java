package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.ElectiveDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.TimeUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 学生选课页面 Servlet（文档：chooseCourse 页面）
 * <p>
 * 列出本学期全部开放课程：已选课程保留在列表中并标记"已选"，
 * 未选课程若与已选课程时间冲突则标记"时间冲突"，供页面给出可操作状态。
 */
@WebServlet(urlPatterns = "/student/choose", name = "ChooseCourseServlet")
public class ChooseCourseServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();
    private final ElectiveDao electiveDao = new ElectiveDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User user = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        String username = user.getUsername();

        // 服务端分页参数：关键词 / 星期 / 选课状态 / 页码
        String kw = Constants.cleanKeyword(request.getParameter("kw"));
        String week = trim(request.getParameter("week"));
        String state = trim(request.getParameter("state"));
        int pageSize = Constants.COURSE_PAGE_SIZE;

        int total = courseDao.countForStudent(username, kw, week, state);
        int totalPages = (int) Math.ceil(total * 1.0 / pageSize);
        if (totalPages < 1) {
            totalPages = 1;
        }
        int page = parsePage(request.getParameter("page"), totalPages);
        int offset = (page - 1) * pageSize;

        // 只查当前页：筛选与分页都在 SQL 层完成，浏览器不加载全部课程
        List<Course> courses = courseDao.findPageForStudent(username, kw, week, state, offset, pageSize);
        List<Course> myCourses = electiveDao.findMyCourses(username);

        // 未选课程：与已选课程任一时间段重合即视为冲突，前端直接禁用选课按钮
        // 同时记录冲突课程名，供页面给出"与《XX》时间冲突"的具体提示
        for (Course c : courses) {
            if (c.isChosen()) {
                continue;
            }
            StringBuilder conflictNames = new StringBuilder();
            for (Course mine : myCourses) {
                if (TimeUtil.isConflict(c.getSchedules(), mine.getSchedules())) {
                    c.setConflict(true);
                    if (conflictNames.length() > 0) {
                        conflictNames.append("、");
                    }
                    conflictNames.append(mine.getCourseName());
                }
            }
            if (conflictNames.length() > 0) {
                c.setConflictWith(conflictNames.toString());
            }
        }

        request.setAttribute("courses", courses);
        request.setAttribute("myCount", myCourses.size());
        request.setAttribute("myCredits", electiveDao.sumCredits(username));
        com.course.entity.SystemSetting setting = new com.course.dao.SettingDao().get();
        request.setAttribute("maxCredits", setting.getMaxCredits());
        request.setAttribute("maxCourses", setting.getMaxCourses());
        request.setAttribute("electiveOpen", setting.isElectiveOpen());
        request.setAttribute("selectBlockReason", new com.course.dao.SettingDao().getSelectBlockReason());

        // 回显筛选条件与分页信息
        request.setAttribute("kw", kw);
        request.setAttribute("week", week);
        request.setAttribute("state", state);
        request.setAttribute("page", page);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("total", total);
        request.setAttribute("pageSize", pageSize);

        // 局部刷新只返回课程表格与分页片段，前端替换对应区域，页面不跳转、视口不回顶。
        String view = "1".equals(request.getParameter("partial"))
                ? "/chooseCourseList.jsp"
                : "/chooseCourse.jsp";
        request.getRequestDispatcher(view).forward(request, response);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }

    /** 页码容错：非法值回退到第 1 页，超出范围钳制到末页 */
    private static int parsePage(String raw, int totalPages) {
        try {
            int p = Integer.parseInt(raw);
            if (p < 1) {
                p = 1;
            }
            if (p > totalPages) {
                p = totalPages;
            }
            return p;
        } catch (Exception e) {
            return 1;
        }
    }
}
