package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.dao.TemplateDao;
import com.course.entity.Notice;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Set;

/**
 * 通知公告列表页（教师、管理员、学生均可查看）
 * - 管理员：可按全部 / 已发布（未过期）/ 草稿 / 已过期筛选，展示可见范围，提供发布 / 编辑 / 删除入口与模板套用；不展示已读未读；
 * - 教师：看到已发布的「全体师生 / 仅教师」公告及本人发出的班级通知，可标记已读；
 * - 学生：看到已发布的「全体师生 / 仅学生」公告及发往本班的班级通知，可标记已读。
 */
@WebServlet(urlPatterns = {"/notices", "/teacher/notices"}, name = "NoticeServlet")
public class NoticeServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();
    private final TemplateDao templateDao = new TemplateDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        // 学生端不再保留独立的公告入口：公告、班级通知与系统消息统一在消息中心查看。
        // 兼容历史收藏夹、旧链接和页面说明里残留的 /notices 地址，自动跳转到统一入口。
        if (!me.isAdmin() && !Constants.isStaff(me.getRole())) {
            response.sendRedirect(request.getContextPath() + "/messages");
            return;
        }

        String msg = (String) request.getSession().getAttribute(Constants.MSG);
        String msgType = (String) request.getSession().getAttribute(Constants.MSG_TYPE);
        if (msg != null) {
            request.getSession().removeAttribute(Constants.MSG);
            request.getSession().removeAttribute(Constants.MSG_TYPE);
        }
        request.setAttribute("flash", msg);
        request.setAttribute("flashOk", !"err".equals(msgType));
        request.setAttribute("active", "notices");
        request.setAttribute("unreadCount", me.isAdmin() ? 0 : noticeDao.countUnread(me));

        if (me.isAdmin()) {
            String status = request.getParameter("status");
            if (!"0".equals(status) && !"1".equals(status) && !"2".equals(status) && !"3".equals(status)) {
                status = "";
            }
            List<Notice> notices = noticeDao.findForAdmin(status);
            request.setAttribute("statusFilter", status);
            request.setAttribute("templates", templateDao.findAll());
            request.setAttribute("notices", notices);
        } else {
            boolean teacher = "1".equals(me.getRole());
            List<Notice> notices = noticeDao.findVisible(me);
            Set<Long> readIds = noticeDao.findReadIds(me.getUsername());
            for (Notice n : notices) {
                boolean own = teacher && me.getUsername().equals(n.getPublisherUsername());
                n.setRead(own || readIds.contains(n.getId()));
            }
            request.setAttribute("notices", notices);
        }
        request.getRequestDispatcher("/notices.jsp").forward(request, response);
    }
}
