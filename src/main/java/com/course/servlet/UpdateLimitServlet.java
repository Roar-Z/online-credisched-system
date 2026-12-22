package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 调整课程限选人数（敏感操作，写入操作日志）
 * 权限：管理员可调整任意课程；教师只能调整本人承担的课程。
 */
@WebServlet(urlPatterns = "/teacher/limit", name = "UpdateLimitServlet")
public class UpdateLimitServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String courseId = trim(request.getParameter("courseId"));
        String limitedStr = trim(request.getParameter("limited"));

        if (courseId.isEmpty() || limitedStr.isEmpty()) {
            back(request, response, "课程编号或限选人数不能为空", false);
            return;
        }

        int limited;
        try {
            limited = Integer.parseInt(limitedStr);
            if (limited <= 0) {
                back(request, response, "限选人数必须为正整数", false);
                return;
            }
        } catch (NumberFormatException e) {
            back(request, response, "限选人数必须为数字", false);
            return;
        }

        Course course = courseDao.findById(courseId);
        if (course == null) {
            back(request, response, "课程不存在，无法调整名额", false);
            return;
        }

        // 权限校验：管理员可调整任意课程；教师只能调整本人承担的课程
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            back(request, response, "请先登录后再操作", false);
            return;
        }
        if (!me.isAdmin()) {
            String myName = me.getRealname() == null ? "" : me.getRealname();
            if (!myName.equals(trim(course.getTeacher()))) {
                back(request, response, "只能调整本人承担的课程，无权操作《" + course.getCourseName() + "》", false);
                return;
            }
        }

        int oldLimit = course.getLimited();
        if (courseDao.updateLimit(courseId, limited)) {
            LogUtil.record(me, Constants.LOG_UPDATE_LIMIT, courseId,
                    "将《" + course.getCourseName() + "》限选人数由 "
                            + oldLimit + " 调整为 " + limited, request);
            back(request, response, "《" + course.getCourseName() + "》限选人数已更新为 " + limited + " 人", true);
        } else {
            back(request, response, "调整名额失败，数据库异常请重试", false);
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, boolean ok)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, ok ? "ok" : "err");
        // 从选课监控页发起的调整，处理完回到监控页；其余回到课程列表
        String from = trim(request.getParameter("from"));
        String target = "monitor".equals(from) ? "/teacher/monitor" : "/teacher/courses";
        response.sendRedirect(request.getContextPath() + target);
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
