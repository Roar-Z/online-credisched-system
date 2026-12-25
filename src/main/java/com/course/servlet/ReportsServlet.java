package com.course.servlet;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 兼容入口：原「统计报表」已整合进「教学概览 / 数据总览」（/teacher/stats），
 * 保留 /teacher/reports 路径做 302 跳转，旧书签或外部链接仍可正常访问。
 */
@WebServlet(urlPatterns = "/teacher/reports", name = "ReportsServlet")
public class ReportsServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String qs = request.getQueryString();
        String target = request.getContextPath() + "/teacher/stats" + (qs == null || qs.isEmpty() ? "" : "?" + qs);
        response.sendRedirect(target);
    }
}
