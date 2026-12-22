package com.course.servlet;

import com.course.dao.UserDao;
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
 * 管理员移除账号（管理员专属）。
 * <p>
 * 学生（role='0'）：直接移除，同时清理选课记录、选课时间、班级归属与通知记录。
 * 教师（role='1'）：仅当名下没有承担课程时才能移除，避免产生"无授课教师"的课程；
 *                 移除时清理账号、组织归属与通知记录，教师发布的公告作为历史保留。
 * 管理员账号不允许移除。操作写入日志，移除后不可恢复。
 */
@WebServlet(urlPatterns = "/teacher/users/delete", name = "DeleteAccountServlet")
public class DeleteAccountServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String username = request.getParameter("username");
        username = username == null ? "" : username.trim();
        if (username.isEmpty()) {
            back(request, response, "账号不能为空", "err");
            return;
        }

        User target = userDao.findByUsername(username);
        if (target == null) {
            back(request, response, "账号不存在，可能已被移除", "err");
            return;
        }
        if (target.isAdmin()) {
            back(request, response, "管理员账号不能移除", "err");
            return;
        }

        boolean student = Constants.ROLE_STUDENT.equals(target.getRole());
        boolean teacher = Constants.ROLE_TEACHER.equals(target.getRole());
        if (!student && !teacher) {
            back(request, response, "仅支持移除学生或教师账号", "err");
            return;
        }

        // 教师名下仍有课程时禁止移除：主流做法是先转移/删除课程再移除账号，
        // 否则会出现没有授课教师的课程，破坏数据完整性。
        if (teacher) {
            int courses = userDao.countCoursesByTeacher(target.getRealname());
            if (courses > 0) {
                back(request, response, "该教师仍承担 " + courses + " 门课程，请先在课程管理中删除或转交这些课程后再移除账号", "err");
                return;
            }
        }

        boolean ok = student ? userDao.deleteStudent(username) : userDao.deleteTeacher(username);
        if (ok) {
            String roleLabel = student ? "学生" : "教师";
            String detail = "移除" + roleLabel + "账号 " + target.getRealname() + "（" + username + "），同步清除"
                    + (student ? "选课记录、班级归属与通知记录" : "组织归属与通知记录（其发布的公告作为历史保留）");
            LogUtil.record(me, Constants.LOG_DELETE_ACCOUNT, username, detail, request);
            back(request, response, "已移除" + roleLabel + " " + username + "（" + target.getRealname() + "），操作不可恢复", "ok");
        } else {
            back(request, response, "移除失败，数据库异常请重试", "err");
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/users");
    }
}
