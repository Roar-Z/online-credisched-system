package com.course.servlet;

import com.course.dao.NoticeDao;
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
 * 教师发送班级通知（仅教师角色）
 * 只能选择本人授课的班级，发布后该班全体学生可见，可设置过期时间（留空为长期有效）；
 * 服务端校验班级归属、内容长度与过期时间，并写入操作日志。
 */
@WebServlet(urlPatterns = "/teacher/notice/send", name = "TeacherNoticeServlet")
public class TeacherNoticeServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        response.sendRedirect(request.getContextPath() + "/messages?send=1");
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        if (!"1".equals(me.getRole())) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String orgIdStr = trim(request.getParameter("orgId"));
        String title = trim(request.getParameter("title"));
        String content = trim(request.getParameter("content"));

        long orgId;
        try {
            orgId = Long.parseLong(orgIdStr);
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
            back(request, response, "err", "只能向本人授课的班级发送通知");
            return;
        }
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

        boolean ok = noticeDao.add(title, content, me, "1", false, "student", target.getId(), expireAt);
        if (ok) {
            LogUtil.record(me, Constants.LOG_SEND_NOTICE, title,
                    "向班级「" + target.getName() + "」全体学生发送通知（" + (expireAt == null ? "长期有效" : "有效期至 " + expireAt) + "）", request);
            back(request, response, "ok", "通知已发送给「" + target.getName() + "」全体学生");
        } else {
            back(request, response, "err", "通知发送失败，请稍后重试");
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
