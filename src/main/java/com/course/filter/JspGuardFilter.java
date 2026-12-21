package com.course.filter;

import com.course.entity.User;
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
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/**
 * JSP 直访保护过滤器（公共模块）
 * <p>
 * 业务 JSP 页面只应由对应 Servlet 通过请求转发（FORWARD）渲染，
 * 浏览器直接访问 *.jsp 属于绕过 Servlet 的非法入口，可能绕过权限校验、
 * 或在未装载数据的情况下泄露页面结构。此处统一拦截：
 * 1. 仅放行登录页、错误页、首页跳转页；
 * 2. 未登录 → 跳转登录页；
 * 3. 已登录 → 跳转首页，由首页按角色分流到对应功能页。
 * <p>
 * 过滤器默认只作用于 REQUEST 分发，Servlet 的 forward 与 jsp:include 不受影响。
 */
@WebFilter(urlPatterns = {"*.jsp"}, filterName = "JspGuardFilter")
public class JspGuardFilter implements Filter {

    /** 允许直接访问的 JSP：登录页、错误页、首页分流页 */
    private static final Set<String> ALLOWED = new HashSet<String>(
            Arrays.asList("/login.jsp", "/error.jsp", "/index.jsp"));

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;

        String path = request.getServletPath();
        if (path == null || !path.endsWith(".jsp")) {
            path = request.getRequestURI().substring(request.getContextPath().length());
        }
        if (ALLOWED.contains(path)) {
            chain.doFilter(req, res);
            return;
        }

        HttpSession session = request.getSession(false);
        User user = session == null ? null : (User) session.getAttribute(Constants.SESSION_USER);
        if (user == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        // 已登录用户直接访问业务 JSP：统一回到首页，由首页按角色跳到对应功能页
        response.sendRedirect(request.getContextPath() + "/index.jsp");
    }

    @Override
    public void destroy() {
    }
}
