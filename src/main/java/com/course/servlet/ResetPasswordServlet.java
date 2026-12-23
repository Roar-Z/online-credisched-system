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
 * 管理员重置账号密码（管理员专属）
 * 仅支持重置教师与学生账号为初始密码 Gk123456；管理员账号不支持在此重置。
 * 重置成功后写入操作日志，便于审计。
 */
@WebServlet(urlPatterns = "/teacher/users/reset", name = "ResetPasswordServlet")
public class ResetPasswordServlet extends HttpServlet {

    private static final String INIT_PASSWORD = com.course.util.PasswordPolicy.INIT_PASSWORD;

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
            back(request, response, "账号不存在，无法重置密码", "err");
            return;
        }
        if (target.isAdmin()) {
            back(request, response, "管理员账号不支持在此重置密码", "err");
            return;
        }

        if (userDao.resetPassword(username, INIT_PASSWORD)) {
            // 重置密码后同时解除该账号的登录锁定，避免用户被误锁后无法登录
            com.course.util.LoginAttemptGuard.get().clear(username);
            LogUtil.record(me, Constants.LOG_RESET_PASSWORD, username,
                    "重置账号 " + target.getRealname() + "（" + username + "）密码为初始密码 " + INIT_PASSWORD, request);
            back(request, response, "账号 " + username + "（" + target.getRealname() + "）密码已重置为 "
                    + INIT_PASSWORD, "ok");
        } else {
            back(request, response, "重置密码失败，数据库异常请重试", "err");
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/users");
    }
}
