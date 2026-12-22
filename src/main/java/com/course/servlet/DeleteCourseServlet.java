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
 * 删除课程（敏感操作，事务删除选课记录后写入操作日志）
 * 权限：管理员可删除任意课程；教师只能删除本人承担的课程。
 */
@WebServlet(urlPatterns = "/teacher/delete", name = "DeleteCourseServlet")
public class DeleteCourseServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String courseId = trim(request.getParameter("courseId"));
        if (courseId.isEmpty()) {
            back(request, response, "课程编号不能为空", false);
            return;
        }

        Course course = courseDao.findById(courseId);
        if (course == null) {
            back(request, response, "课程不存在，无需删除", false);
            return;
        }

        // 权限校验：管理员可删除任意课程；教师只能删除本人承担的课程（用真实姓名匹配 course.teacher）
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            back(request, response, "请先登录后再操作", false);
            return;
        }
        if (!me.isAdmin()) {
            String myName = me.getRealname() == null ? "" : me.getRealname();
            if (!myName.equals(trim(course.getTeacher()))) {
                back(request, response, "只能删除本人承担的课程，无权操作《" + course.getCourseName() + "》", false);
                return;
            }
        }

        if (courseDao.deleteCourseCascade(courseId)) {
            LogUtil.record(me, Constants.LOG_DELETE_COURSE, courseId,
                    "删除课程《" + course.getCourseName() + "》", request);
            back(request, response, "课程《" + course.getCourseName() + "》已删除", true);
        } else {
            back(request, response, "删除课程失败，数据库异常请重试", false);
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, boolean ok)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, ok ? "ok" : "err");
        response.sendRedirect(request.getContextPath() + "/teacher/courses");
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
