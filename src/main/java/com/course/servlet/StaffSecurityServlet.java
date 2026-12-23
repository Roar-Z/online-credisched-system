package com.course.servlet;

import com.course.dao.UserDao;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 修改密码（仅教师可用）：校验当前密码后修改本账号登录密码，并写入操作日志。
 * 管理员账号不可通过此入口修改密码（仅通过数据库维护）；学生改密走 /student/password。
 */
@WebServlet(urlPatterns = "/teacher/security", name = "StaffSecurityServlet")
public class StaffSecurityServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        // 仅教师可自助改密；管理员账号密码不在系统内修改（仅通过数据库维护）
        if (me == null || !Constants.ROLE_TEACHER.equals(me.getRole())) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }
        request.setAttribute("active", "security");
        request.getRequestDispatcher("/security.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        // 仅教师可自助改密；管理员账号密码不在系统内修改（仅通过数据库维护）
        if (me == null || !Constants.ROLE_TEACHER.equals(me.getRole())) {
            if (ApiUtil.isAjax(request)) {
                if (me == null) {
                    ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
                } else {
                    ApiUtil.write(response, ApiUtil.FORBIDDEN, "当前账号不支持在此修改密码", null);
                }
                return;
            }
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String oldPassword = trim(request.getParameter("oldPassword"));
        String newPassword = trim(request.getParameter("newPassword"));
        String confirmPassword = trim(request.getParameter("confirmPassword"));

        if (oldPassword.isEmpty() || newPassword.isEmpty() || confirmPassword.isEmpty()) {
            back(request, response, "请完整填写当前密码、新密码和确认密码", "err");
            return;
        }
        String policyError = com.course.util.PasswordPolicy.validate(newPassword, me.getUsername());
        if (policyError != null) {
            back(request, response, "新密码不符合安全要求：" + policyError, "err");
            return;
        }
        if (!newPassword.equals(confirmPassword)) {
            back(request, response, "两次输入的新密码不一致", "err");
            return;
        }
        if (newPassword.equals(oldPassword)) {
            back(request, response, "新密码不能与当前密码相同", "err");
            return;
        }

        if (!userDao.updatePassword(me.getUsername(), oldPassword, newPassword)) {
            back(request, response, "当前密码不正确", "err");
            return;
        }

        me.setPassword(newPassword);
        LogUtil.record(me, Constants.LOG_CHANGE_PASSWORD, me.getUsername(), "修改登录密码", request);
        back(request, response, "密码修改成功，当前会话保持登录，下次登录请使用新密码", "ok");
    }

    private static String trim(String value) {
        return value == null ? "" : value.trim();
    }

    /** 顶栏弹窗用 AJAX（X-Requested-With）提交时返回 JSON；原 security.jsp 表单提交仍走重定向 */
    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        if (ApiUtil.isAjax(request)) {
            ApiUtil.write(response, "ok".equals(type) ? ApiUtil.SUCCESS : ApiUtil.BAD_REQUEST, msg, null);
            return;
        }
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/security");
    }

}
