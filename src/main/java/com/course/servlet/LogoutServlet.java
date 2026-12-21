package com.course.servlet;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 退出登录：销毁 Session 并返回登录页 */
@WebServlet(urlPatterns = "/logout", name = "LogoutServlet")
public class LogoutServlet extends HttpServlet {

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        if (request.getSession(false) != null) {
            request.getSession().invalidate();
        }
        // 退出后回到登录页，用查询参数带一次性提示；登录页读取后会从地址栏清理该参数
        response.sendRedirect(request.getContextPath() + "/login.jsp?logout=1");
    }
}
