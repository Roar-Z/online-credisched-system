package com.course.filter;

import com.course.util.TermUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import java.io.IOException;

/**
 * 登录页学期注入过滤器（公共模块）
 * <p>
 * 拦截登录页请求，在服务端计算当前学期并写入 request 属性，
 * 供 login.jsp 通过 EL 读取。学期由后端提供，前端无法篡改。
 */
@WebFilter(urlPatterns = {"/login.jsp", "/"}, filterName = "LoginTermFilter")
public class LoginTermFilter implements Filter {

    /** request 中当前学期的属性名 */
    public static final String ATTR_TERM = "term";

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        request.setAttribute(ATTR_TERM, new com.course.dao.SettingDao().getTermName());
        chain.doFilter(req, res);
    }

    @Override
    public void destroy() {
    }
}
