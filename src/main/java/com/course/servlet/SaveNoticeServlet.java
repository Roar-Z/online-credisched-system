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
 * 发布 / 编辑通知公告（管理员专属）
 * 支持保存为草稿（status=0）或直接发布（status=1）、置顶（pinned=1）、
 * 设置过期时间（expireAt，留空为长期有效），
 * 以及选择可见范围：全体师生（all）/ 仅学生（student）/ 仅教师（teacher）。
 * 服务端校验角色、标题与正文长度、过期时间；成功后写入操作日志并回到公告页。
 */
@WebServlet(urlPatterns = "/teacher/notices/save", name = "SaveNoticeServlet")
public class SaveNoticeServlet extends HttpServlet {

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

        String idStr = trim(request.getParameter("id"));
        String title = trim(request.getParameter("title"));
        String content = trim(request.getParameter("content"));
        String status = "0".equals(trim(request.getParameter("status"))) ? "0" : "1";
        boolean pinned = "1".equals(trim(request.getParameter("pinned")));
        String audience = normalizeAudience(request.getParameter("audience"));
        Long targetOrgId = null;
        // 编辑教师班级通知时保留班级对象（仅当可见范围仍为“仅学生”时生效）
        if ("student".equals(audience)) {
            String targetStr = trim(request.getParameter("targetOrgId"));
            if (!targetStr.isEmpty()) {
                try {
                    long tid = Long.parseLong(targetStr);
                    if (tid > 0) {
                        targetOrgId = tid;
                    }
                } catch (NumberFormatException ignored) {
                }
            }
        }

        if (title.isEmpty()) {
            back(request, response, "err", "请输入公告标题");
            return;
        }
        if (title.length() > 60) {
            back(request, response, "err", "公告标题不能超过 60 个字");
            return;
        }
        if (content.isEmpty()) {
            back(request, response, "err", "请输入公告正文");
            return;
        }
        if (content.length() > 1000) {
            back(request, response, "err", "公告正文不能超过 1000 个字");
            return;
        }
        String expireAt;
        try {
            expireAt = normalizeExpire(request.getParameter("expireAt"));
        } catch (IllegalArgumentException e) {
            back(request, response, "err", "过期时间格式不正确");
            return;
        }
        if (expireAt != null && expireAt.compareTo(nowMinute()) <= 0) {
            back(request, response, "err", "过期时间必须晚于当前时间，留空表示长期有效");
            return;
        }

        String statusLabel = "0".equals(status) ? "草稿" : "已发布";
        String scopeLabel = scopeText(audience, targetOrgId);
        String expireLabel = expireText(expireAt);
        if (idStr.isEmpty()) {
            boolean ok = noticeDao.add(title, content, me, status, pinned, audience, targetOrgId, expireAt);
            if (ok) {
                LogUtil.record(me, Constants.LOG_ADD_NOTICE, title,
                        "新建通知公告（" + statusLabel + "，可见范围：" + scopeLabel + "，" + expireLabel + (pinned ? "，置顶" : "") + "）", request);
                back(request, response, "ok", "0".equals(status) ? "公告已保存为草稿" : "公告已发布（" + scopeLabel + "可见）");
            } else {
                back(request, response, "err", "公告保存失败，请稍后重试");
            }
            return;
        }

        long id;
        try {
            id = Long.parseLong(idStr);
        } catch (NumberFormatException e) {
            back(request, response, "err", "公告编号不正确");
            return;
        }
        Notice exists = noticeDao.findById(id);
        if (exists == null) {
            back(request, response, "err", "公告不存在或已被删除");
            return;
        }
        boolean ok = noticeDao.update(id, title, content, status, pinned, audience, targetOrgId, expireAt);
        if (ok) {
            LogUtil.record(me, Constants.LOG_UPDATE_NOTICE, title,
                    "编辑通知公告（" + statusLabel + "，可见范围：" + scopeLabel + "，" + expireLabel + (pinned ? "，置顶" : "") + "）", request);
            back(request, response, "ok", "公告已更新为" + statusLabel);
        } else {
            back(request, response, "err", "公告更新失败，请稍后重试");
        }
    }

    private String normalizeAudience(String audience) {
        if ("student".equals(audience) || "teacher".equals(audience)) {
            return audience;
        }
        return "all";
    }

    private String scopeText(String audience, Long targetOrgId) {
        if (targetOrgId != null) {
            return "指定班级学生";
        }
        if ("student".equals(audience)) {
            return "仅学生";
        }
        if ("teacher".equals(audience)) {
            return "仅教师";
        }
        return "全体师生";
    }

    private void back(HttpServletRequest request, HttpServletResponse response,
                      String type, String msg) throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/notices");
    }

    /** 解析 datetime-local（yyyy-MM-ddTHH:mm）并规范为 yyyy-MM-dd HH:mm；留空返回 null；格式错误抛 IllegalArgumentException */
    private String normalizeExpire(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String s = raw.trim().replace('T', ' ');
        if (s.length() == 16) {
            s = s + ":00";
        }
        java.text.SimpleDateFormat in = new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm:ss");
        in.setLenient(false);
        try {
            return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(in.parse(s));
        } catch (java.text.ParseException e) {
            throw new IllegalArgumentException("expire");
        }
    }

    private String nowMinute() {
        return new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm").format(new java.util.Date());
    }

    private String expireText(String expireAt) {
        return expireAt == null ? "长期有效" : "有效期至 " + expireAt;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
