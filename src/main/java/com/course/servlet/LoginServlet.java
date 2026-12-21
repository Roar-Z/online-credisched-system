package com.course.servlet;

import com.course.dao.UserDao;
import com.course.entity.User;
import com.course.util.AjaxUtil;
import com.course.util.ApiUtil;
import com.course.util.Constants;
import com.course.util.LoginAttemptGuard;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 登录 Servlet
 * 文档：login 页面填写用户名、密码，选择角色，校验非空；
 * 增强：学生端、教师端共用同一登录页，均需通过四位数字图形验证码校验。
 * 管理员不单独设置登录身份，使用教师身份登录，进入后由服务端按角色权限区分可操作范围。
 */
@WebServlet(urlPatterns = "/login", name = "LoginServlet")
public class LoginServlet extends HttpServlet {

    private final UserDao userDao = new UserDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        HttpSession session = request.getSession();
        String username = trim(request.getParameter("username"));
        String password = trim(request.getParameter("password"));
        String role = trim(request.getParameter("role"));
        String captcha = trim(request.getParameter("captcha"));
        LoginAttemptGuard guard = LoginAttemptGuard.get();

        // 0. 登录保护：按账号维度锁定（不按 session），锁定期间不查库、不消耗验证码
        long remain = guard.remainingLockSeconds(username);
        if (remain > 0) {
            fail(request, response, "登录失败次数过多，已锁定 " + remain + " 秒后重试", "", null, null);
            return;
        }

        // 1. 字段级非空验证：逐项给出具体提示，避免笼统一句“均不能为空”
        if (username.isEmpty()) {
            fail(request, response, "请输入学号或教师工号", "username", null, null);
            return;
        }
        if (password.isEmpty()) {
            fail(request, response, "请输入密码", "password", username, null);
            return;
        }
        if (role.isEmpty()) {
            fail(request, response, "请选择登录身份", "role", username, null);
            return;
        }
        if (captcha.isEmpty() || captcha.length() != 4) {
            fail(request, response, "请输入四位数字验证码", "captcha", username, role);
            return;
        }

        // 2. 角色合法性校验：登录页只提供学生、教师两种身份
        if (!Constants.ROLE_STUDENT.equals(role) && !Constants.ROLE_TEACHER.equals(role)) {
            fail(request, response, "请选择有效的登录角色", "role", username, role);
            return;
        }


        // 3. 图形验证码校验（一次性使用，防止重复提交）
        String expected = (String) session.getAttribute(Constants.CAPTCHA_CODE);
        session.removeAttribute(Constants.CAPTCHA_CODE);
        if (expected == null || !expected.equals(captcha)) {
            // 验证码错误只提示，不计数、不锁定：它不是账号安全问题，不消耗任何尝试次数
            fail(request, response, "验证码错误或已失效，请重新输入", "captcha", username, role);
            return;
        }


        // 4. 数据库校验：管理员账号使用教师身份登录，兼容 role=2 的账号
        User user = userDao.login(username, password, role);
        if (user == null && Constants.ROLE_TEACHER.equals(role)) {
            user = userDao.login(username, password, Constants.ROLE_ADMIN);
        }
        if (user == null) {
            int fails = guard.recordFailure(username, Constants.MAX_LOGIN_FAILS,
                    Constants.LOGIN_LOCK_MINUTES * 60L * 1000L);
            String msg;
            if (fails >= Constants.MAX_LOGIN_FAILS) {
                msg = "连续 " + Constants.MAX_LOGIN_FAILS + " 次密码错误，账号已锁定 "
                        + Constants.LOGIN_LOCK_MINUTES + " 分钟";
            } else {
                msg = "用户名或密码错误，请重新输入（还剩 "
                        + (Constants.MAX_LOGIN_FAILS - fails) + " 次机会）";
            }
            fail(request, response, msg, "password", username, role);
            return;
        }


        // 5. 登录成功：清除账号失败计数，写入 Session，按角色跳转
        guard.clear(username);
        session.removeAttribute(Constants.CAPTCHA_FAIL_COUNT);
        session.setAttribute(Constants.SESSION_USER, user);
        // 记录本次登录时间，供个人信息弹窗展示「最近一次登录」
        session.setAttribute(Constants.LAST_LOGIN_TIME,
                new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new java.util.Date()));
        // 登录成功轻提示：用 Session 闪存一次，目标页读取后清除，刷新不再重复出现
        session.setAttribute(Constants.MSG, "登录成功，欢迎回来");
        session.setAttribute(Constants.MSG_TYPE, "ok");
        // 管理员默认进入管理总览，教师进入课程管理，学生进入选课页
        String home = user.isAdmin()
                ? "/teacher/stats"
                : (Constants.isStaff(user.getRole()) ? "/teacher/courses" : "/student/choose");
        String redirect = request.getContextPath() + home;
        if (AjaxUtil.isAjax(request)) {
            ApiUtil.write(response, ApiUtil.SUCCESS, "登录成功",
                    "{\"redirect\":\"" + ApiUtil.escape(redirect) + "\"}");
        } else {
            response.sendRedirect(redirect);
        }
    }

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        response.sendRedirect(request.getContextPath() + "/login.jsp");
    }

    /** 登录失败：AJAX 返回 JSON，前端只更新提示；普通表单仍保持整页提示作为兜底 */
    private void fail(HttpServletRequest request, HttpServletResponse response,
                      String msg, String field, String username, String role) throws ServletException, IOException {
        if (AjaxUtil.isAjax(request)) {
            String data = field.isEmpty() ? null : "{\"field\":\"" + ApiUtil.escape(field) + "\"}";
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, msg, data);
            return;
        }
        request.setAttribute(Constants.MSG, msg);
        if (username != null) { request.setAttribute("username", username); }
        if (role != null) { request.setAttribute("role", role); }
        request.getRequestDispatcher("/login.jsp").forward(request, response);
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
