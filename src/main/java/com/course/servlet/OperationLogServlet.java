package com.course.servlet;

import com.course.dao.OperationLogDao;
import com.course.entity.OperationLog;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/**
 * 操作日志页 Servlet（增强功能：系统可追溯性）
 * 每页 10 条，支持按操作类型筛选、管理员多选删除与清空全部；日志最多保留 150 条。
 */
@WebServlet(urlPatterns = "/teacher/logs", name = "OperationLogServlet")
public class OperationLogServlet extends HttpServlet {

    private static final int PAGE_SIZE = 10;
    private final OperationLogDao logDao = new OperationLogDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String action = trim(request.getParameter("action"));
        if (action.isEmpty()) {
            action = "ALL";
        }
        int page = 1;
        String pageStr = trim(request.getParameter("page"));
        if (!pageStr.isEmpty()) {
            try {
                page = Integer.parseInt(pageStr);
            } catch (NumberFormatException ignored) {
            }
        }
        if (page < 1) {
            page = 1;
        }

        int totalFiltered = logDao.count(action);
        int totalPages = Math.max(1, (totalFiltered + PAGE_SIZE - 1) / PAGE_SIZE);
        if (page > totalPages) {
            page = totalPages;
        }

        request.setAttribute("active", "logs");
        request.setAttribute("actionFilter", action);
        request.setAttribute("logs", logDao.findPage(action, page, PAGE_SIZE));
        request.setAttribute("summary", logDao.getSummary());
        request.setAttribute("page", page);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalFiltered", totalFiltered);
        request.setAttribute("pageSize", PAGE_SIZE);
        request.getRequestDispatcher("/logs.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String op = trim(request.getParameter("op"));
        String action = trim(request.getParameter("action"));
        if (action.isEmpty()) {
            action = "ALL";
        }
        String pageStr = trim(request.getParameter("page"));
        String back = request.getContextPath() + "/teacher/logs?action="
                + java.net.URLEncoder.encode(action, "UTF-8")
                + (pageStr.isEmpty() ? "" : "&page=" + java.net.URLEncoder.encode(pageStr, "UTF-8"));

        if ("clearAll".equals(op)) {
            int n = logDao.clearAll();
            request.getSession().setAttribute(Constants.MSG, "已清空全部操作日志（共 " + n + " 条）");
            request.getSession().setAttribute(Constants.MSG_TYPE, "ok");
            response.sendRedirect(request.getContextPath() + "/teacher/logs");
            return;
        }

        if ("deletePage".equals(op)) {
            int page = 1;
            try { page = Integer.parseInt(pageStr); } catch (NumberFormatException ignored) { }
            if (page < 1) { page = 1; }
            int totalFiltered = logDao.count(action);
            int totalPages = Math.max(1, (totalFiltered + PAGE_SIZE - 1) / PAGE_SIZE);
            if (page > totalPages) { page = totalPages; }
            List<OperationLog> pageLogs = logDao.findPage(action, page, PAGE_SIZE);
            if (pageLogs.isEmpty()) {
                request.getSession().setAttribute(Constants.MSG, "当前页没有可删除的日志");
                request.getSession().setAttribute(Constants.MSG_TYPE, "err");
            } else {
                List<Long> ids = new ArrayList<Long>();
                for (OperationLog l : pageLogs) { ids.add(l.getId()); }
                int n = logDao.deleteByIds(ids);
                request.getSession().setAttribute(Constants.MSG, "已删除当前页的 " + n + " 条操作日志");
                request.getSession().setAttribute(Constants.MSG_TYPE, "ok");
            }
            response.sendRedirect(back);
            return;
        }

        if ("deleteSelected".equals(op)) {
            String[] idArr = request.getParameterValues("ids");
            List<Long> ids = new ArrayList<Long>();
            if (idArr != null) {
                for (String s : idArr) {
                    try {
                        ids.add(Long.parseLong(trim(s)));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
            if (ids.isEmpty()) {
                request.getSession().setAttribute(Constants.MSG, "请先勾选要删除的日志");
                request.getSession().setAttribute(Constants.MSG_TYPE, "err");
            } else {
                int n = logDao.deleteByIds(ids);
                request.getSession().setAttribute(Constants.MSG, "已删除选中的 " + n + " 条操作日志");
                request.getSession().setAttribute(Constants.MSG_TYPE, "ok");
            }
            response.sendRedirect(back);
            return;
        }

        request.getSession().setAttribute(Constants.MSG, "不支持的操作");
        request.getSession().setAttribute(Constants.MSG_TYPE, "err");
        response.sendRedirect(back);
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
