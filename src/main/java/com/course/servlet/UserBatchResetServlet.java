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

/** 账号批量重置密码（管理员专属）：勾选多个教师/学生账号统一重置为 Gk123456 */
@WebServlet(urlPatterns = "/teacher/users/batchReset", name = "UserBatchResetServlet")
public class UserBatchResetServlet extends HttpServlet {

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
        String[] names = request.getParameterValues("usernames");
        if (names == null || names.length == 0) {
            back(request, response, "请先勾选要重置密码的账号", "err");
            return;
        }
        String initPassword = com.course.util.PasswordPolicy.INIT_PASSWORD;
        int ok = 0;
        for (String name : names) {
            if (name != null && userDao.resetPassword(name.trim(), initPassword)) {
                ok++;
            }
        }
        if (ok == 0) {
            back(request, response, "没有可重置的账号（管理员账号不支持重置）", "err");
            return;
        }
        LogUtil.record(me, Constants.LOG_BATCH_RESET, "BATCH",
                "批量重置 " + ok + " 个账号密码为 " + initPassword, request);
        back(request, response, "已批量重置 " + ok + " 个账号密码为 " + initPassword + "，请提醒本人及时修改", "ok");
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/users");
    }
}
