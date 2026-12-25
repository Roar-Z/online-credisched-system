package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.SettingDao;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.Map;

/** 导出中心（管理员专属）：统一收口课程清单、账号清单、选课汇总、学分预警等数据导出 */
@WebServlet(urlPatterns = "/teacher/exports", name = "ExportCenterServlet")
public class ExportCenterServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }
        Map<String, Integer> portal = new CourseDao().getPortalStats();
        request.setAttribute("active", "exports");
        request.setAttribute("portal", portal);
        request.setAttribute("minCredits", new SettingDao().get().getMinCredits());
        request.getRequestDispatcher("/exports.jsp").forward(request, response);
    }
}
