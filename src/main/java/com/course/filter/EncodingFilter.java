package com.course.filter;

import javax.servlet.Filter;
import javax.servlet.FilterChain;
import javax.servlet.FilterConfig;
import javax.servlet.ServletException;
import javax.servlet.ServletRequest;
import javax.servlet.ServletResponse;
import javax.servlet.annotation.WebFilter;
import java.io.IOException;

/**
 * 统一字符编码过滤器（公共模块）
 * 拦截所有请求，统一设置 UTF-8，彻底解决中文乱码问题。
 */
@WebFilter(urlPatterns = "/*", filterName = "EncodingFilter")
public class EncodingFilter implements Filter {

    private static final String ENCODING = "UTF-8";

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        // 静态资源（CSS/JS/SVG/图片）按字节原样输出，不能给响应设置字符编码，
        // 否则容器会按响应编码重新编码文本资源，导致 UTF-8 内容（中文注释、·、✓ 等）被转码损坏。
        String uri = (request instanceof javax.servlet.http.HttpServletRequest)
                ? ((javax.servlet.http.HttpServletRequest) request).getRequestURI()
                : null;
        String ctx = request.getServletContext().getContextPath();
        if (uri != null && uri.startsWith(ctx + "/assets/")) {
            chain.doFilter(request, response);
            return;
        }
        request.setCharacterEncoding(ENCODING);
        response.setCharacterEncoding(ENCODING);
        chain.doFilter(request, response);
    }

    @Override
    public void destroy() {
    }
}
