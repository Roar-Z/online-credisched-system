package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.entity.Notice;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * 删除通知公告（管理员专属）
 * 服务端校验角色与公告是否存在，成功后写入操作日志。
 */
@WebServlet(urlPatterns = "/teacher/notices/delete", name = "DeleteNoticeServlet")
public class DeleteNoticeServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String idStr = request.getParameter("id");
        long id;
        try {
            id = Long.parseLong(idStr == null ? "" : idStr.trim());
        } catch (NumberFormatException e) {
            request.getSession().setAttribute(Constants.MSG, "公告编号不正确");
            request.getSession().setAttribute(Constants.MSG_TYPE, "err");
            response.sendRedirect(request.getContextPath() + "/notices");
            return;
        }

        Notice exists = noticeDao.findById(id);
        if (exists == null) {
            request.getSession().setAttribute(Constants.MSG, "公告不存在或已被删除");
            request.getSession().setAttribute(Constants.MSG_TYPE, "err");
            response.sendRedirect(request.getContextPath() + "/notices");
            return;
        }

        boolean ok = noticeDao.delete(id);
        if (ok) {
            LogUtil.record(me, Constants.LOG_DELETE_NOTICE, exists.getTitle(),
                    "删除通知公告", request);
            request.getSession().setAttribute(Constants.MSG, "公告已删除");
            request.getSession().setAttribute(Constants.MSG_TYPE, "ok");
        } else {
            request.getSession().setAttribute(Constants.MSG, "公告删除失败，请稍后重试");
            request.getSession().setAttribute(Constants.MSG_TYPE, "err");
        }
        response.sendRedirect(request.getContextPath() + "/notices");
    }
}
