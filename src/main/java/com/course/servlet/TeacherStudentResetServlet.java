package com.course.servlet;

import com.course.dao.TeacherStudentDao;
import com.course.dao.UserDao;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;
import com.course.util.PasswordPolicy;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 教师重置所带学生密码（教师专属）。
 * <p>
 * 仅可重置「选修本人承担课程的在读学生」密码为初始密码 Gk123456；
 * 学生范围在全站统一口径下校验，不能重置其他教师学生、教师或管理员账号。
 * 重置成功后写入操作日志，返回教师端学生管理页。
 */
@WebServlet(urlPatterns = "/teacher/students/reset", name = "TeacherStudentResetServlet")
public class TeacherStudentResetServlet extends HttpServlet {

    private static final String INIT_PASSWORD = PasswordPolicy.INIT_PASSWORD;

    private final TeacherStudentDao studentDao = new TeacherStudentDao();
    private final UserDao userDao = new UserDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        if (me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/teacher/users");
            return;
        }
        if (!Constants.ROLE_TEACHER.equals(me.getRole())) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String username = request.getParameter("username");
        username = username == null ? "" : username.trim();
        if (username.isEmpty()) {
            back(request, response, "学生学号不能为空", "err");
            return;
        }

        String teacher = me.getRealname() == null ? "" : me.getRealname().trim();
        User target = userDao.findByUsername(username);
        if (target == null || !Constants.ROLE_STUDENT.equals(target.getRole())) {
            back(request, response, "仅能重置所带学生账号的密码", "err");
            return;
        }
        if (!studentDao.isTaughtStudent(teacher, username)) {
            back(request, response, "该学生未选修您承担的课程，不在您的学生范围内，无法重置密码", "err");
            return;
        }

        if (userDao.resetPassword(username, INIT_PASSWORD)) {
            LogUtil.record(me, Constants.LOG_RESET_PASSWORD, username,
                    "教师重置所带学生 " + target.getRealname() + "（" + username + "）密码为初始密码 " + INIT_PASSWORD, request);
            back(request, response, "学生 " + username + "（" + target.getRealname() + "）密码已重置为 "
                    + INIT_PASSWORD, "ok");
        } else {
            back(request, response, "重置密码失败，数据库异常请重试", "err");
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/students");
    }
}
