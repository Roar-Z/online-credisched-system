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
import java.util.LinkedHashSet;
import java.util.Set;

/**
 * 删除教师本人发送的班级通知（单条 / 多选 / 全选）
 * 参数 ids 支持多个同名参数或逗号分隔；逐条校验发布者为当前教师，
 * 非本人发布的通知跳过不删，成功后写入操作日志并回消息中心。
 */
@WebServlet(urlPatterns = "/teacher/notice/delete", name = "TeacherNoticeDeleteServlet")
public class TeacherNoticeDeleteServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !Constants.ROLE_TEACHER.equals(me.getRole())) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        Set<Long> ids = new LinkedHashSet<>();
        String[] values = request.getParameterValues("ids");
        if (values != null) {
            for (String v : values) {
                if (v == null) {
                    continue;
                }
                for (String part : v.split(",")) {
                    String p = part.trim();
                    if (p.isEmpty()) {
                        continue;
                    }
                    try {
                        ids.add(Long.parseLong(p));
                    } catch (NumberFormatException ignored) {
                    }
                }
            }
        }
        String single = request.getParameter("id");
        if (single != null && !single.trim().isEmpty()) {
            try {
                ids.add(Long.parseLong(single.trim()));
            } catch (NumberFormatException ignored) {
            }
        }
        if (ids.isEmpty()) {
            back(request, response, "err", "请选择要删除的通知");
            return;
        }

        int deleted = 0;
        int skipped = 0;
        for (Long id : ids) {
            Notice n = noticeDao.findById(id);
            if (n == null) {
                continue;
            }
            if (!me.getUsername().equals(n.getPublisherUsername())) {
                skipped++;
                continue;
            }
            if (noticeDao.delete(id)) {
                deleted++;
                LogUtil.record(me, Constants.LOG_DELETE_NOTICE, n.getTitle(),
                        "删除本人发送的班级通知", request);
            }
        }

        if (deleted > 0) {
            String msg = "已删除 " + deleted + " 条通知";
            if (skipped > 0) {
                msg += "，另有 " + skipped + " 条非本人发布未删除";
            }
            back(request, response, "ok", msg);
        } else if (skipped > 0) {
            back(request, response, "err", "只能删除本人发送的通知");
        } else {
            back(request, response, "err", "通知删除失败，请稍后重试");
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response,
                      String type, String msg) throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/messages");
    }
}
