package com.course.servlet;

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
import java.util.regex.Pattern;

/**
 * 管理员新增账号（管理员专属）
 * 支持新增教师账号（role=1）与学生账号（role=0），只使用现有 user 表字段，
 * 初始密码统一为 Gk123456。创建成功后写入操作日志；
 * 教师账号可登录后台只管理本人承担的课程，学生账号可登录学生端选课。
 */
@WebServlet(urlPatterns = "/teacher/users/add", name = "AddAccountServlet")
public class AddAccountServlet extends HttpServlet {

    /** 工号/学号规则与登录页一致：4-20 位字母或数字 */
    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9]{4,20}$");
    private static final String INIT_PASSWORD = com.course.util.PasswordPolicy.INIT_PASSWORD;

    private final UserDao userDao = new UserDao();
    private final OrgDao orgDao = new OrgDao();

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String username = trim(request.getParameter("username"));
        String realname = trim(request.getParameter("realname"));
        String role = trim(request.getParameter("role"));
        java.util.List<Long> orgIds = parseOrgIds(request.getParameterValues("orgId"));
        // 只允许创建教师或学生账号，管理员账号不通过此入口创建
        boolean isTeacher = Constants.ROLE_TEACHER.equals(role);
        if (!isTeacher && !Constants.ROLE_STUDENT.equals(role)) {
            back(request, response, "请选择要创建的账号类型（教师或学生）", "err");
            return;
        }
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
        if (userDao.findByUsername(username) != null) {
            back(request, response, idLabel + "或账号 " + username + " 已被使用，请更换后重试", "err");
            return;
        }
        // 教师按姓名识别课程归属，同名教师会导致课程归属、排课冲突与统计混在一起，禁止重名
        if (isTeacher && userDao.existsTeacherName(realname)) {
            back(request, response, "已存在同名教师「" + realname + "」，请更换姓名后再创建", "err");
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

        if (userDao.addAccount(username, INIT_PASSWORD, realname, role, orgIds)) {
            LogUtil.record(me, Constants.LOG_ADD_ACCOUNT, username,
                    "新增" + roleLabel + "账号 " + realname + "（" + idLabel + " " + username + "），初始密码 " + INIT_PASSWORD, request);
            back(request, response, roleLabel + "账号已创建：" + idLabel + " " + username + "，初始密码 " + INIT_PASSWORD, "ok");
        } else {
            back(request, response, "创建" + roleLabel + "账号失败，数据库异常请重试", "err");
        }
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

    /** 解析多选组织 id（去重、去非法值、保持顺序） */
    static java.util.List<Long> parseOrgIds(String[] raws) {
        java.util.List<Long> ids = new java.util.ArrayList<Long>();
        if (raws == null) { return ids; }
        for (String raw : raws) {
            try {
                long id = Long.parseLong(raw == null ? "" : raw.trim());
                if (id > 0 && !ids.contains(id)) { ids.add(id); }
            } catch (NumberFormatException ignored) {
            }
        }
        return ids;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
