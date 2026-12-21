package com.course.filter;

import com.course.util.ApiUtil;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 异步接口统一异常兜底（公共模块）
 * <p>
 * 任何 Servlet 抛出未捕获异常时：
 * 1. 异步请求（X-Requested-With: XMLHttpRequest）→ 输出统一 JSON
 *    {"code":500,"msg":"系统繁忙，请稍后重试","data":null}，前端可直接展示 msg；
 * 2. 普通页面请求 → 继续交给容器 error-page（/error.jsp）展示友好错误页。
 * <p>
 * 异常堆栈只写入服务端日志，不返回给浏览器。
 */
@WebFilter(urlPatterns = "/*", filterName = "ApiExceptionFilter")
public class ApiExceptionFilter implements Filter {

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest req, ServletResponse res, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest request = (HttpServletRequest) req;
        HttpServletResponse response = (HttpServletResponse) res;
        try {
            chain.doFilter(req, res);
        } catch (Throwable t) {
            if (ApiUtil.isAjax(request) && !response.isCommitted()) {
                System.err.println("[API-ERROR] " + request.getMethod() + " " + request.getRequestURI());
                t.printStackTrace();
                response.resetBuffer();
                ApiUtil.write(response, ApiUtil.SERVER_ERROR, "系统繁忙，请稍后重试", null);
                return;
            }
            if (t instanceof IOException) {
                throw (IOException) t;
            }
            if (t instanceof ServletException) {
                throw (ServletException) t;
            }
            if (t instanceof RuntimeException) {
                throw (RuntimeException) t;
            }
            if (t instanceof Error) {
                throw (Error) t;
            }
            throw new ServletException(t);
        }
    }

    @Override
    public void destroy() {
    }
}
