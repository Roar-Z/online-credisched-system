package com.course.servlet;

import com.course.dao.TemplateDao;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 通知模板管理（管理员专属）：新增 / 编辑 / 删除常用公告模板，发布公告时可一键套用 */
@WebServlet(urlPatterns = "/teacher/templates", name = "NoticeTemplateServlet")
public class NoticeTemplateServlet extends HttpServlet {

    private final TemplateDao templateDao = new TemplateDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }
        String msg = (String) request.getSession().getAttribute(Constants.MSG);
        String msgType = (String) request.getSession().getAttribute(Constants.MSG_TYPE);
        if (msg != null) {
            request.getSession().removeAttribute(Constants.MSG);
            request.getSession().removeAttribute(Constants.MSG_TYPE);
        }
        request.setAttribute("active", "templates");
        request.setAttribute("flash", msg);
        request.setAttribute("flashOk", !"err".equals(msgType));
        request.setAttribute("templates", templateDao.findAll());
        request.getRequestDispatcher("/templates.jsp").forward(request, response);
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
        String action = trim(request.getParameter("action"));
        String idStr = trim(request.getParameter("id"));

        if ("delete".equals(action)) {
            long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                back(request, response, "模板编号不正确", "err");
                return;
            }
            if (templateDao.delete(id)) {
                LogUtil.record(me, Constants.LOG_DELETE_TEMPLATE, "TEMPLATE#" + id, "删除通知模板", request);
                back(request, response, "模板已删除", "ok");
            } else {
                back(request, response, "模板删除失败，请稍后重试", "err");
            }
            return;
        }

        String name = trim(request.getParameter("name"));
        String title = trim(request.getParameter("title"));
        String content = trim(request.getParameter("content"));
        if (name.isEmpty() || title.isEmpty() || content.isEmpty()) {
            back(request, response, "模板名称、标题与正文均为必填", "err");
            return;
        }
        if (name.length() > 40 || title.length() > 60 || content.length() > 1000) {
            back(request, response, "模板名称 ≤40 字、标题 ≤60 字、正文 ≤1000 字", "err");
            return;
        }
        long id = 0L;
        if (!idStr.isEmpty()) {
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                back(request, response, "模板编号不正确", "err");
                return;
            }
        }
        // 模板名称全局唯一（编辑时排除自身），避免同名模板造成选择与统计混乱
        if (templateDao.findDuplicateId(name, id) > 0) {
            back(request, response, "模板「" + name + "」已存在，请更换名称", "err");
            return;
        }
        if (idStr.isEmpty()) {
            if (templateDao.add(name, title, content)) {
                LogUtil.record(me, Constants.LOG_ADD_TEMPLATE, name, "新增通知模板「" + name + "」", request);
                back(request, response, "模板「" + name + "」已新增", "ok");
            } else {
                back(request, response, "新增模板失败，请稍后重试", "err");
            }
            return;
        }
        if (templateDao.update(id, name, title, content)) {
            LogUtil.record(me, Constants.LOG_UPDATE_TEMPLATE, name, "编辑通知模板「" + name + "」", request);
            back(request, response, "模板「" + name + "」已更新", "ok");
        } else {
            back(request, response, "保存模板失败，请稍后重试", "err");
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/templates");
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
