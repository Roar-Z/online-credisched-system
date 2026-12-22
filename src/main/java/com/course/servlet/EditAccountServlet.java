package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.dao.OrgDao;
import com.course.dao.UserDao;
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
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 管理员编辑教师 / 学生账号信息（管理员专属）
 * 可修改登录账号（工号/学号）、姓名与所属组织；密码不在此直接修改，
 * 只能通过「重置密码」重置为初始密码，避免管理员直接设置或查看明文密码。
 * 关联数据由 DAO 在事务内同步：选课记录中的学号、课程表中的教师姓名。
 * 管理员账号与角色字段不在此入口修改，编辑成功后写入操作日志。
 */
@WebServlet(urlPatterns = "/teacher/users/edit", name = "EditAccountServlet")
public class EditAccountServlet extends HttpServlet {

    /** 工号/学号规则与新增账号一致：4-20 位字母或数字 */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9]{4,20}$");

    private final UserDao userDao = new UserDao();
    private final OrgDao orgDao = new OrgDao();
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

        String oldUsername = trim(request.getParameter("oldUsername"));
        String username = trim(request.getParameter("username"));
        String realname = trim(request.getParameter("realname"));
        java.util.List<Long> orgIds = AddAccountServlet.parseOrgIds(request.getParameterValues("orgId"));

        User target = oldUsername.isEmpty() ? null : userDao.findByUsername(oldUsername);
        if (target == null) {
            back(request, response, "账号不存在或已被删除，无法编辑", "err");
            return;
        }
        if (target.isAdmin()) {
            back(request, response, "管理员账号不支持在此编辑", "err");
            return;
        }

        boolean isTeacher = Constants.ROLE_TEACHER.equals(target.getRole());
        String roleLabel = isTeacher ? "教师" : "学生";
        String idLabel = isTeacher ? "工号" : "学号";

        if (username.isEmpty() || realname.isEmpty()) {
            back(request, response, idLabel + "和姓名均为必填，请完整填写", "err");
            return;
        }
        if (!USERNAME_PATTERN.matcher(username).matches()) {
            back(request, response, idLabel + "需为 4-20 位字母或数字", "err");
            return;
        }
        if (realname.length() > 20) {
            back(request, response, roleLabel + "姓名不能超过 20 个字", "err");
            return;
        }
        if (!oldUsername.equals(username) && userDao.findByUsername(username) != null) {
            back(request, response, idLabel + "或账号 " + username + " 已被使用，请更换后重试", "err");
            return;
        }
        // 组织归属校验：教师可多选院系/专业/班级（可带多个班级）；学生只能单选班级且必选
        if (isTeacher) {
            for (Long oid : orgIds) {
                OrgUnit targetOrg = orgDao.findById(oid);
                if (targetOrg == null) {
                    back(request, response, "教师所选组织不存在，请重新选择", "err");
                    return;
                }
            }
        } else {
            if (orgIds.size() != 1) {
                back(request, response, "请选择学生所在班级（且只能选一个）", "err");
                return;
            }
            OrgUnit targetOrg = orgDao.findById(orgIds.get(0));
            if (targetOrg == null || !"3".equals(targetOrg.getType())) {
                back(request, response, "学生账号只能选择班级", "err");
                return;
            }
        }
        // 课程按教师姓名归属，改成与其他教师重名的姓名会导致课程归属混乱
        if (isTeacher && !realname.equals(target.getRealname())
                && userDao.existsOtherTeacherName(realname, oldUsername)) {
            back(request, response, "已存在同名教师「" + realname + "」，请更换姓名后再保存", "err");
            return;
        }

        // 逐项对比，记录本次实际修改了什么（不记录明文密码）
        List<String> changes = new ArrayList<String>();
        if (!oldUsername.equals(username)) {
            changes.add("账号 " + oldUsername + " → " + username);
        }
        if (!target.getRealname().equals(realname)) {
            changes.add("姓名 " + target.getRealname() + " → " + realname);
        }
        if (!sameOrgIds(orgIds, target.getOrgIdsCsv())) {
            changes.add("所属组织已调整");
        }
        if (changes.isEmpty()) {
            back(request, response, "未检测到修改内容", "err");
            return;
        }

        // 密码保持原值：编辑账号不直接修改密码，忘记密码由管理员通过「重置密码」重置为初始密码
        String finalPassword = target.getPassword();
        if (userDao.updateAccount(oldUsername, target.getRealname(), target.getRole(),
                username, realname, finalPassword, orgIds, true)) {
            LogUtil.record(me, Constants.LOG_UPDATE_ACCOUNT, username,
                    "编辑" + roleLabel + "账号（" + idLabel + " " + oldUsername + "）：" + join(changes), request);
            // 系统通知：账号资料变更结果精确推送给本人（管理员不能在本入口编辑自己，收件人必为他人）。
            String changeNote = join(changes).replaceAll("^(；)+|；+$", "");
            List<String> recipients = new ArrayList<String>();
            recipients.add(username);
            String content = "你的账号资料已由管理员更新：" + changeNote
                    + "。如非本人操作或有疑问，请联系管理员核实。";
            noticeDao.addSystemNotice("个人信息变更提醒", content, me, recipients);
            back(request, response, roleLabel + "账号已更新：" + idLabel + " " + username + "（" + realname + "）", "ok");
        } else {
            back(request, response, "保存账号信息失败，数据库异常请重试", "err");
        }
    }

    /** 比较提交的组织集合与原组织串是否一致（忽略顺序） */
    private boolean sameOrgIds(List<Long> submitted, String oldCsv) {
        java.util.Set<Long> a = new java.util.HashSet<Long>(submitted);
        java.util.Set<Long> b = new java.util.HashSet<Long>();
        if (oldCsv != null && !oldCsv.trim().isEmpty()) {
            for (String p : oldCsv.split(",")) {
                try { b.add(Long.parseLong(p.trim())); } catch (NumberFormatException ignored) { }
            }
        }
        return a.equals(b);
    }

    private String join(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                sb.append("；");
            }
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/users");
    }

    private long parseOrgId(String raw) {
        try {
            return Long.parseLong(raw == null ? "0" : raw.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
