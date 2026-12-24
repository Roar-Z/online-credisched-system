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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 消息中心：删除（隐藏）当前账号「收到的通知」。
 * - 仅对当前账号隐藏（写入 notice_delete），不删除原通知，不影响其他账号；
 * - 支持单条 / 勾选批量（ids=1,2,3）与删除全部已读（mode=read）；
 * - 本人发布的通知不属于“收到的通知”，需在「我发布的」中通过 /teacher/notice/delete 删除。
 */
@WebServlet(urlPatterns = "/notices/delete", name = "NoticeDeleteServlet")
public class NoticeDeleteServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        String mode = trim(request.getParameter("mode"));
        boolean teacher = "1".equals(me.getRole());
        List<Notice> visible = noticeDao.findVisible(me);
        Set<Long> readIds = noticeDao.findReadIds(me.getUsername());
        Map<Long, Notice> receivedMap = new HashMap<>();
        List<Notice> readReceived = new ArrayList<>();
        for (Notice n : visible) {
            boolean own = teacher && !n.isSystem() && me.getUsername().equals(n.getPublisherUsername());
            if (own) {
                continue;
            }
            receivedMap.put(n.getId(), n);
            if (readIds.contains(n.getId())) {
                readReceived.add(n);
            }
        }

        int n = 0;
        if ("read".equals(mode)) {
            for (Notice x : readReceived) {
                if (noticeDao.hideForUser(x.getId(), me.getUsername())) {
                    n++;
                }
            }
            back(request, response, n > 0 ? "已删除 " + n + " 条已读通知" : "没有可删除的已读通知", n > 0);
            return;
        }

        String idsParam = trim(request.getParameter("ids"));
        if (idsParam.isEmpty()) {
            back(request, response, "请先选择要删除的通知", false);
            return;
        }
        Set<Long> ids = new HashSet<>();
        for (String part : idsParam.split(",")) {
            String t = part.trim();
            if (t.isEmpty()) {
                continue;
            }
            try {
                ids.add(Long.parseLong(t));
            } catch (NumberFormatException ignored) {
            }
        }
        for (Long id : ids) {
            Notice target = receivedMap.get(id);
            if (target == null) {
                continue;
            }
            if (noticeDao.hideForUser(id, me.getUsername())) {
                n++;
            }
        }
        if (n > 0) {
            back(request, response, "已删除 " + n + " 条通知", true);
        } else {
            back(request, response, "未找到可删除的通知（仅可删除收到的通知）", false);
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, boolean ok)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, ok ? "ok" : "err");
        response.sendRedirect(request.getContextPath() + "/messages");
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
