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
 * 通知公告撤回 / 重新发布
 * - 管理员（/teacher/notices/recall）：可撤回任意已发布公告，面向范围为学生 / 教师 / 全体师生均生效；
 * - 教师（/teacher/notice/recall）：仅可撤回本人发送的班级通知（面向该班全体学生）；
 * - 撤回后接收端不再展示该通知、不计未读与红点，发布端保留记录并标注「已撤回」；
 * - 重新发布（restore）：取消撤回标记并清空已读 / 隐藏记录，接收端重新按未读展示；
 * - 服务端校验登录角色、发布者归属与通知状态，成功后写入操作日志并回到原管理页面。
 */
@WebServlet(urlPatterns = {"/teacher/notices/recall", "/teacher/notice/recall"}, name = "NoticeRecallServlet")
public class NoticeRecallServlet extends HttpServlet {

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        boolean admin = me.isAdmin();
        boolean teacher = Constants.ROLE_TEACHER.equals(me.getRole());
        if (!admin && !teacher) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String action = trim(request.getParameter("action"));
        if (!"recall".equals(action) && !"restore".equals(action)) {
            back(request, response, me, "err", "不支持的操作类型");
            return;
        }
        long id;
        try {
            id = Long.parseLong(trim(request.getParameter("id")));
        } catch (NumberFormatException e) {
            back(request, response, me, "err", "通知编号不正确");
            return;
        }
        Notice n = noticeDao.findById(id);
        if (n == null) {
            back(request, response, me, "err", "通知不存在或已被删除");
            return;
        }
        if (!"1".equals(n.getStatus())) {
            back(request, response, me, "err", "草稿通知不可撤回，请先发布");
            return;
        }
        if (!admin && !me.getUsername().equals(n.getPublisherUsername())) {
            back(request, response, me, "err", "只能撤回本人发送的通知");
            return;
        }

        String scope = scopeText(n);
        if ("recall".equals(action)) {
            if (n.isRecalled()) {
                back(request, response, me, "err", "该通知已撤回，无需重复操作");
                return;
            }
            if (noticeDao.recall(id)) {
                LogUtil.record(me, Constants.LOG_RECALL_NOTICE, n.getTitle(),
                        "撤回通知（面向" + scope + "，撤回后接收端不再展示、不计未读）", request);
                back(request, response, me, "ok", "已撤回通知，面向" + scope + "不再展示");
            } else {
                back(request, response, me, "err", "撤回失败，请稍后重试");
            }
            return;
        }

        // restore：重新发布
        if (!n.isRecalled()) {
            back(request, response, me, "err", "该通知未撤回，无需重新发布");
            return;
        }
        if (noticeDao.restore(id)) {
            LogUtil.record(me, Constants.LOG_RESTORE_NOTICE, n.getTitle(),
                    "重新发布已撤回通知（面向" + scope + "，接收端按未读重新展示）", request);
            back(request, response, me, "ok", "已重新发布通知，面向" + scope + "重新展示");
        } else {
            back(request, response, me, "err", "重新发布失败，请稍后重试");
        }
    }

    /** 接收对象文案：班级通知（指定班级）或按可见范围（全体师生 / 仅学生 / 仅教师） */
    private String scopeText(Notice n) {
        if (n.getTargetOrgId() != null) {
            String name = n.getTargetOrgName();
            return (name == null || name.trim().isEmpty() ? "指定班级" : name) + "全体学生";
        }
        if ("student".equals(n.getAudience())) {
            return "全体学生";
        }
        if ("teacher".equals(n.getAudience())) {
            return "全体教师";
        }
        return "全体师生";
    }

    private void back(HttpServletRequest request, HttpServletResponse response,
                      User me, String type, String msg) throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        if (me.isAdmin()) {
            String status = trim(request.getParameter("status"));
            String query = "";
            if ("0".equals(status) || "1".equals(status) || "2".equals(status) || "3".equals(status)) {
                query = "?status=" + status;
            }
            response.sendRedirect(request.getContextPath() + "/notices" + query);
        } else {
            response.sendRedirect(request.getContextPath() + "/messages");
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
