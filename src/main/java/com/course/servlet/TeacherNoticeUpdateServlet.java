package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.entity.Notice;
import com.course.entity.OrgUnit;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 编辑教师本人发送的班级通知（仅发布者本人）
 * 只能改为本人授课的班级；标题 / 内容 / 班级 / 过期时间校验与发送一致，成功后写入操作日志并回消息中心。
 */
@WebServlet(urlPatterns = "/teacher/notice/update", name = "TeacherNoticeUpdateServlet")
public class TeacherNoticeUpdateServlet extends HttpServlet {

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

        long id;
        try {
            id = Long.parseLong(trim(request.getParameter("id")));
        } catch (NumberFormatException e) {
            back(request, response, "err", "通知编号不正确");
            return;
        }
        Notice exists = noticeDao.findById(id);
        if (exists == null) {
            back(request, response, "err", "通知不存在或已被删除");
            return;
        }
        if (!me.getUsername().equals(exists.getPublisherUsername())) {
            back(request, response, "err", "只能编辑本人发送的通知");
            return;
        }

        long orgId;
        try {
            orgId = Long.parseLong(trim(request.getParameter("orgId")));
        } catch (NumberFormatException e) {
            back(request, response, "err", "请选择要发送的班级");
            return;
        }
        List<OrgUnit> classes = noticeDao.findTeacherClasses(me.getRealname());
        OrgUnit target = null;
        for (OrgUnit o : classes) {
            if (o.getId() == orgId) {
                target = o;
                break;
            }
        }
        if (target == null) {
            back(request, response, "err", "只能选择本人授课的班级");
            return;
        }

        String title = trim(request.getParameter("title"));
        String content = trim(request.getParameter("content"));
        if (title.isEmpty()) {
            back(request, response, "err", "请输入通知标题");
            return;
        }
        if (title.length() > 60) {
            back(request, response, "err", "通知标题不能超过 60 个字");
            return;
        }
        if (content.isEmpty()) {
            back(request, response, "err", "请输入通知内容");
            return;
        }
        if (content.length() > 1000) {
            back(request, response, "err", "通知内容不能超过 1000 个字");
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

        boolean ok = noticeDao.update(id, title, content, exists.getStatus(), exists.isPinned(),
                exists.getAudience(), target.getId(), expireAt);
        if (ok) {
            LogUtil.record(me, Constants.LOG_UPDATE_NOTICE, title,
                    "编辑本人发送的班级通知（面向「" + target.getName() + "」全体学生，" + (expireAt == null ? "长期有效" : "有效期至 " + expireAt) + "）", request);
            back(request, response, "ok", "通知已更新");
        } else {
            back(request, response, "err", "通知更新失败，请稍后重试");
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response,
                      String type, String msg) throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/messages");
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

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
