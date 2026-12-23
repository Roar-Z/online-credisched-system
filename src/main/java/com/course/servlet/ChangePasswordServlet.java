package com.course.servlet;

import com.course.dao.UserDao;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 学生账号自助修改密码（AJAX 接口，统一返回 {"code":...,"msg":"...","data":null}）。
 * 只使用现有 user 表字段（username / password / realname / role），不新增数据表。
 * 路径位于 /student/ 下，由 AuthFilter 统一做登录与角色校验。
 */
@WebServlet(urlPatterns = "/student/password", name = "ChangePasswordServlet")
public class ChangePasswordServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        request.setCharacterEncoding("UTF-8");
        HttpSession session = request.getSession();
        User user = (User) session.getAttribute(Constants.SESSION_USER);

        if (user == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
            return;
        }

        String oldPwd = trim(request.getParameter("oldPassword"));
        String newPwd = trim(request.getParameter("newPassword"));
        String confirmPwd = trim(request.getParameter("confirmPassword"));

        if (oldPwd.isEmpty()) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "请输入当前密码", null);
            return;
        }
        if (newPwd.isEmpty()) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "请输入新密码", null);
            return;
        }
        String policyError = com.course.util.PasswordPolicy.validate(newPwd, user.getUsername());
        if (policyError != null) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "新密码不符合安全要求：" + policyError, null);
            return;
        }
        if (!newPwd.equals(confirmPwd)) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "两次输入的新密码不一致", null);
            return;
        }
        if (newPwd.equals(oldPwd)) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "新密码不能与当前密码相同", null);
            return;
        }

        // 从数据库取最新密码校验，避免 session 中的旧副本造成误判
        User latest = userDao.findByUsername(user.getUsername());
        if (latest == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "账号不存在，请重新登录", null);
            return;
        }
        if (!latest.getPassword().equals(oldPwd)) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "当前密码不正确", null);
            return;
        }

        boolean changed = userDao.updatePassword(user.getUsername(), oldPwd, newPwd);
        if (!changed) {
            ApiUtil.write(response, ApiUtil.SERVER_ERROR, "修改失败，请稍后重试", null);
            return;
        }

        // 同步 session 中的用户副本，改完无需重新登录。
        // 直接修改原对象的密码字段，保留组织等扩展属性，避免重建对象导致页面信息丢失。
        user.setPassword(newPwd);
        LogUtil.record(user, "修改密码", user.getUsername(), "学生自助修改登录密码", request);
        ApiUtil.write(response, ApiUtil.SUCCESS, "密码修改成功", null);
    }

    private static String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
