package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.entity.Notice;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/** 公告已读：单条标记或全部标为已读，记录写入扩展表 notice_read（仅作用于当前账号可见公告） */
@WebServlet(urlPatterns = "/notices/read", name = "NoticeReadServlet")
public class NoticeReadServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        handle(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        handle(request, response);
    }

    private void handle(HttpServletRequest request, HttpServletResponse response) throws IOException {
        boolean ajax = "1".equals(request.getParameter("ajax")) || ApiUtil.isAjax(request);
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            if (ajax) {
                ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
                return;
            }
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        String all = request.getParameter("all");
        if ("1".equals(all)) {
            noticeDao.markAllRead(me);
        } else {
            String idStr = request.getParameter("id") == null ? "" : request.getParameter("id").trim();
            long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                id = -1L;
            }
            if (id <= 0) {
                if (ajax) {
                    ApiUtil.write(response, ApiUtil.BAD_REQUEST, "通知参数不正确", null);
                    return;
                }
                request.getSession().setAttribute(Constants.MSG, "通知参数不正确");
                request.getSession().setAttribute(Constants.MSG_TYPE, "err");
                response.sendRedirect(request.getContextPath() + "/notices");
                return;
            }
            // 仅允许标记当前账号可见的通知，避免对不存在或无权查看的通知写入已读记录
            boolean visible = false;
            for (Notice n : noticeDao.findVisible(me)) {
                if (n.getId() == id) {
                    visible = true;
                    break;
                }
            }
            if (!visible) {
                if (ajax) {
                    ApiUtil.write(response, ApiUtil.NOT_FOUND, "通知不存在或已删除", null);
                    return;
                }
                request.getSession().setAttribute(Constants.MSG, "通知不存在或已删除");
                request.getSession().setAttribute(Constants.MSG_TYPE, "err");
                response.sendRedirect(request.getContextPath() + "/notices");
                return;
            }
            if (!noticeDao.markRead(id, me.getUsername())) {
                if (ajax) {
                    ApiUtil.write(response, ApiUtil.SERVER_ERROR, "操作失败，请稍后重试", null);
                    return;
                }
                request.getSession().setAttribute(Constants.MSG, "操作失败，请稍后重试");
                request.getSession().setAttribute(Constants.MSG_TYPE, "err");
                response.sendRedirect(request.getContextPath() + "/notices");
                return;
            }
        }
        // 铃铛面板 AJAX 标记已读：返回统一 JSON，不整页跳转
        if (ajax) {
            ApiUtil.write(response, ApiUtil.SUCCESS, "操作成功", null);
            return;
        }
        String back = request.getParameter("back");
        String target = "messages".equals(back) ? "/messages" : "/notices";
        response.sendRedirect(request.getContextPath() + target);
    }
}
