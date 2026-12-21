package com.course.filter;

import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;

/**
 * 登录与权限控制过滤器（公共模块）
 * <p>
 * 拦截 /student/* 与 /teacher/* 两类资源：
 * 1. 未登录 → 跳转登录页
 * 2. 角色不匹配 → 拒绝并返回：/student/* 仅学生；/teacher/* 教师与管理员共用
 * 这就实现了文档说的"登录与会话管理、权限控制与过滤器"。
 * 页面级角色分流之后，具体写操作的"本人课程 / 全部课程"边界由各 Servlet 再校验。
 */
@WebFilter(urlPatterns = {"/student/*", "/teacher/*"}, filterName = "AuthFilter")
public class AuthFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute(Constants.SESSION_USER);

        String path = request.getRequestURI();   // 形如 /online-course-selection/student/choose
        boolean ajax = ApiUtil.isAjax(request);

        if (user == null) {
            // 未登录：异步请求返回统一 JSON（前端据 code=401 提示并跳转登录），普通请求跳登录页
            if (ajax) {
                ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
                return;
            }
            request.getSession().setAttribute(Constants.MSG, "请先登录后再访问该系统");
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }

        if (path.contains("/student/") && !Constants.ROLE_STUDENT.equals(user.getRole())) {
            // 教师或管理员试图访问学生功能
            if (ajax) {
                ApiUtil.write(response, ApiUtil.FORBIDDEN, "当前账号无权执行该操作", null);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }
        if (path.contains("/teacher/") && !Constants.isStaff(user.getRole())) {
            // 学生试图访问后台功能
            if (ajax) {
                ApiUtil.write(response, ApiUtil.FORBIDDEN, "当前账号无权执行该操作", null);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }
}
