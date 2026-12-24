package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.entity.Notice;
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
import java.util.Set;

/**
 * 消息中心（所有登录角色可用）
 * - 学生：查看收到的通知（未读提醒、已读标记、可删除收到的通知；已过期通知置灰展示且不计未读）；
 * - 教师：分为「收到的通知」与「我发布的」两块：可删除收到的通知，可编辑/删除本人发送的班级通知；
 * - 管理员：仅查看已发布公告与可见范围，不展示已读未读。
 */
@WebServlet(urlPatterns = "/messages", name = "MessagesServlet")
public class MessagesServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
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

        boolean admin = me.isAdmin();
        boolean teacher = "1".equals(me.getRole());
        List<Notice> notices;
        List<Notice> received = new ArrayList<>();
        List<Notice> own = new ArrayList<>();
        int unread = 0;
        int readReceivedCount = 0;
        if (admin) {
            notices = noticeDao.findPublished();
        } else {
            notices = noticeDao.findVisible(me);
            Set<Long> readIds = noticeDao.findReadIds(me.getUsername());
            for (Notice n : notices) {
                boolean isOwn = teacher && !n.isSystem() && me.getUsername().equals(n.getPublisherUsername());
                boolean read = isOwn || readIds.contains(n.getId());
                n.setRead(read);
                if (isOwn) {
                    own.add(n);
                } else {
                    received.add(n);
                    // 已过期通知仍展示（置灰 + 已过期标签、可查看详情），但不计入未读、不显示红点
                    if (!n.isExpired()) {
                        if (read) {
                            readReceivedCount++;
                        } else {
                            unread++;
                        }
                    }
                }
            }
        }
        if (teacher) {
            request.setAttribute("classes", noticeDao.findTeacherClasses(me.getRealname()));
            request.setAttribute("openSend", "1".equals(request.getParameter("send")));
        }
        request.setAttribute("active", "messages");
        request.setAttribute("notices", notices);
        request.setAttribute("receivedNotices", received);
        request.setAttribute("ownNotices", own);
        request.setAttribute("hasReadReceived", readReceivedCount > 0);
        request.setAttribute("readReceivedCount", readReceivedCount);
        request.setAttribute("unreadCount", unread);
        request.setAttribute("isAdmin", admin);
        request.setAttribute("isStaff", Constants.isStaff(me.getRole()));
        request.setAttribute("isTeacher", teacher);
        request.getRequestDispatcher("/messages.jsp").forward(request, response);
    }
}
