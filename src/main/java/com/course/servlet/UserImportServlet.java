package com.course.servlet;

import com.course.dao.OrgDao;
import com.course.dao.UserDao;
import com.course.entity.OrgUnit;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.MultipartConfig;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.Part;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 账号批量导入（管理员专属）：上传 CSV 批量创建教师 / 学生账号
 * CSV 列顺序：账号,姓名,角色(教师/学生 或 1/0),所属组织(可选)
 * <p>
 * CSV 按标准规则解析：字段可用双引号包裹，字段内逗号保留，双引号用两个双引号转义；
 * 组织列支持三种写法：组织 ID、完整路径（上级/下级/班级）、唯一组织名称。
 * 同名组织不再默认取第一个，而是要求使用完整路径或 ID，避免挂错班级。
 * 初始密码统一 Gk123456；单条失败不影响其他行，最后汇总成功/失败数量并写日志。
 */
@WebServlet(urlPatterns = "/teacher/users/import", name = "UserImportServlet")
@MultipartConfig(maxFileSize = 1024 * 1024, maxRequestSize = 2 * 1024 * 1024)
public class UserImportServlet extends HttpServlet {

    private static final Pattern USERNAME_PATTERN = Pattern.compile("^[A-Za-z0-9]{4,20}$");
    private static final int MAX_ROWS = 500;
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
        Part part;
        try {
            part = request.getPart("file");
        } catch (Exception e) {
            back(request, response, "读取上传文件失败，请确认文件大小不超过 1MB", "err");
            return;
        }
        if (part == null || part.getSize() == 0) {
            back(request, response, "请选择要导入的 CSV 文件", "err");
            return;
        }

        List<OrgUnit> orgs = orgDao.findAll();
        int success = 0;
        int fail = 0;
        List<String> errors = new ArrayList<String>();

        BufferedReader reader = new BufferedReader(new InputStreamReader(part.getInputStream(), "UTF-8"));
        List<String[]> rows;
        try {
            rows = parseCsv(reader);
        } finally {
            reader.close();
        }

        for (int index = 0; index < rows.size(); index++) {
            String[] cols = rows.get(index);
            int lineNo = index + 1;
            if (index == 0 && cols.length > 0) {
                String first = cols[0].trim();
                if (first.startsWith("\uFEFF")) {
                    first = first.substring(1);
                }
                if (first.contains("账号") || first.toLowerCase().contains("username")) {
                    continue; // 跳过表头
                }
            }
            boolean emptyRow = true;
            for (String col : cols) {
                if (col != null && !col.trim().isEmpty()) {
                    emptyRow = false;
                    break;
                }
            }
            if (emptyRow) {
                continue;
            }
            if (index >= MAX_ROWS) {
                addErr(errors, "超过单次导入 " + MAX_ROWS + " 行上限，其余行已忽略");
                break;
            }
            if (cols.length < 3) {
                fail++;
                addErr(errors, "第 " + lineNo + " 行列数不足");
                continue;
            }
            String username = cols[0].trim();
            String realname = cols[1].trim();
            String roleRaw = cols[2].trim();
            String orgName = cols.length > 3 ? cols[3].trim() : "";
            String role = ("教师".equals(roleRaw) || "老师".equals(roleRaw) || "1".equals(roleRaw))
                    ? Constants.ROLE_TEACHER
                    : (("学生".equals(roleRaw) || "0".equals(roleRaw)) ? Constants.ROLE_STUDENT : "");
            if (!USERNAME_PATTERN.matcher(username).matches()) {
                fail++;
                addErr(errors, "第 " + lineNo + " 行账号格式不正确");
                continue;
            }
            if (realname.isEmpty() || realname.length() > 20 || role.isEmpty()) {
                fail++;
                addErr(errors, "第 " + lineNo + " 行姓名或角色不正确");
                continue;
            }
            if (userDao.findByUsername(username) != null) {
                fail++;
                addErr(errors, "第 " + lineNo + " 行账号 " + username + " 已存在");
                continue;
            }
            // 教师姓名用于识别课程归属，同名教师不允许重复导入/创建
            if (Constants.ROLE_TEACHER.equals(role) && userDao.existsTeacherName(realname)) {
                fail++;
                addErr(errors, "第 " + lineNo + " 行教师姓名 " + realname + " 已存在");
                continue;
            }

            long orgId = resolveOrgId(orgName, orgs);
            if (orgId < 0) {
                fail++;
                addErr(errors, "第 " + lineNo + " 行组织「" + orgName + "」"
                        + (orgId == -2 ? "不唯一，请使用完整路径或组织 ID" : "不存在，请核对后重试"));
                continue;
            }
            if (Constants.ROLE_STUDENT.equals(role) && orgId > 0 && !"3".equals(findOrg(orgs, orgId).getType())) {
                fail++;
                addErr(errors, "第 " + lineNo + " 行学生账号只能归属班级");
                continue;
            }

            if (userDao.addAccount(username, com.course.util.PasswordPolicy.INIT_PASSWORD, realname, role, orgId)) {
                success++;
            } else {
                fail++;
                addErr(errors, "第 " + lineNo + " 行写入失败");
            }
        }

        String summary = "导入完成：成功 " + success + " 条，失败 " + fail + " 条";
        if (!errors.isEmpty()) {
            StringBuilder sb = new StringBuilder(summary).append("（");
            for (int i = 0; i < Math.min(3, errors.size()); i++) {
                if (i > 0) {
                    sb.append("；");
                }
                sb.append(errors.get(i));
            }
            if (errors.size() > 3) {
                sb.append(" 等");
            }
            sb.append("）");
            summary = sb.toString();
        }
        LogUtil.record(me, Constants.LOG_IMPORT_ACCOUNT, "IMPORT",
                "批量导入账号：成功 " + success + " 条，失败 " + fail + " 条", request);
        back(request, response, summary, fail == 0 ? "ok" : "err");
    }

    /**
     * 标准 CSV 解析：支持双引号包裹字段、字段内逗号与换行、两个双引号表示一个引号。
     * 相比 line.split(",", -1)，带引号的姓名/组织字段不会被错误拆列。
     */
    private static List<String[]> parseCsv(BufferedReader reader) throws IOException {
        List<String[]> rows = new ArrayList<String[]>();
        List<String> fields = new ArrayList<String>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        int ch;
        while ((ch = reader.read()) != -1) {
            char c = (char) ch;
            if (inQuotes) {
                if (c == '"') {
                    int next = reader.read();
                    if (next == '"') {
                        field.append('"');
                    } else {
                        inQuotes = false;
                        if (next == ',') {
                            fields.add(field.toString());
                            field.setLength(0);
                        } else if (next == '\n' || next == '\r') {
                            if (next == '\r') {
                                reader.mark(1);
                                if (reader.read() != '\n') {
                                    reader.reset();
                                }
                            }
                            fields.add(field.toString());
                            field.setLength(0);
                            rows.add(fields.toArray(new String[0]));
                            fields = new ArrayList<String>();
                        } else if (next != -1) {
                            field.append((char) next);
                        }
                    }
                } else {
                    field.append(c);
                }
                continue;
            }
            if (c == '"' && field.length() == 0) {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r') {
                    reader.mark(1);
                    if (reader.read() != '\n') {
                        reader.reset();
                    }
                }
                fields.add(field.toString());
                field.setLength(0);
                rows.add(fields.toArray(new String[0]));
                fields = new ArrayList<String>();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !fields.isEmpty()) {
            fields.add(field.toString());
            rows.add(fields.toArray(new String[0]));
        }
        return rows;
    }

    /** 组织解析：ID > 完整路径 > 唯一名称；返回 0 表示未填写，负数表示不存在或不唯一 */
    private long resolveOrgId(String raw, List<OrgUnit> orgs) {
        if (raw == null || raw.trim().isEmpty()) {
            return 0L;
        }
        String value = raw.trim();
        if (value.startsWith("\uFEFF")) {
            value = value.substring(1);
        }
        if (value.matches("^\\d{1,10}$")) {
            long id = Long.parseLong(value);
            return findOrg(orgs, id) == null ? -1L : id;
        }
        if (value.contains("/") || value.contains(">")) {
            String[] parts = value.split("[/>]");
            long parentId = -1L;
            for (String part : parts) {
                String name = part.trim();
                if (name.isEmpty()) {
                    return -1L;
                }
                OrgUnit match = null;
                int count = 0;
                for (OrgUnit o : orgs) {
                    if (!name.equals(o.getName())) {
                        continue;
                    }
                    Long parent = o.getParentId();
                    boolean parentOk = parentId < 0
                            ? parent == null
                            : (parent != null && parent.longValue() == parentId);
                    if (parentOk) {
                        match = o;
                        count++;
                    }
                }
                if (count == 0) {
                    return -1L;
                }
                if (count > 1) {
                    return -2L;
                }
                parentId = match.getId();
            }
            return parentId;
        }
        long found = 0L;
        int count = 0;
        for (OrgUnit o : orgs) {
            if (value.equals(o.getName())) {
                found = o.getId();
                count++;
            }
        }
        if (count == 1) {
            return found;
        }
        return count > 1 ? -2L : -1L;
    }

    private OrgUnit findOrg(List<OrgUnit> orgs, long id) {
        for (OrgUnit o : orgs) {
            if (o.getId() == id) {
                return o;
            }
        }
        return null;
    }

    private void addErr(List<String> errors, String msg) {
        if (errors.size() < 20) {
            errors.add(msg);
        }
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/users");
    }
}
