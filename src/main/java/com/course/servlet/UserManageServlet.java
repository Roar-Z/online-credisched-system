package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.dao.OrgDao;
import com.course.dao.UserDao;
import com.course.entity.OrgUnit;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/**
 * 管理员账号管理（管理员专属）
 * 支持按角色、组织、关键字筛选，分页与排序；新增、编辑、重置密码、批量重置、CSV 导入同组处理。
 */
@WebServlet(urlPatterns = "/teacher/users", name = "UserManageServlet")
public class UserManageServlet extends HttpServlet {

    private static final int PAGE_SIZE = 8;
    private final UserDao userDao = new UserDao();
    private final OrgDao orgDao = new OrgDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String role = trim(request.getParameter("role"));
        if (!"0".equals(role) && !"1".equals(role)) {
            role = "";
        }
        String kw = Constants.cleanKeyword(request.getParameter("kw"));
        String orgStr = trim(request.getParameter("org"));
        List<Long> orgIds = null;
        long orgId = 0;
        if (!orgStr.isEmpty()) {
            try {
                orgId = Long.parseLong(orgStr);
                if (orgId > 0) {
                    orgIds = orgDao.findIdsWithDescendants(orgId);
                }
            } catch (NumberFormatException ignored) {
                orgId = 0;
            }
        }
        String sort = trim(request.getParameter("sort"));
        if (!"username".equals(sort) && !"realname".equals(sort) && !"org".equals(sort)) {
            sort = "role";
        }
        String dir = "desc".equalsIgnoreCase(trim(request.getParameter("dir"))) ? "desc" : "asc";

        int totalFiltered = userDao.countUsersFiltered(role, kw, orgIds);
        int totalPages = (int) Math.ceil(totalFiltered * 1.0 / PAGE_SIZE);
        if (totalPages < 1) {
            totalPages = 1;
        }
        int page = parsePage(request.getParameter("page"), totalPages);
        int offset = (page - 1) * PAGE_SIZE;

        List<User> users = userDao.findUsersPage(role, kw, orgIds, sort, dir, offset, PAGE_SIZE);

        request.setAttribute("active", "users");
        request.setAttribute("users", users);
        request.setAttribute("roleFilter", role);
        request.setAttribute("kw", kw);
        request.setAttribute("orgFilter", orgId == 0 ? "" : String.valueOf(orgId));
        request.setAttribute("sort", sort);
        request.setAttribute("dir", dir);
        request.setAttribute("page", page);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalFiltered", totalFiltered);
        request.setAttribute("pageSize", PAGE_SIZE);
        List<com.course.entity.OrgUnit> orgs = orgDao.findAll();
        request.setAttribute("orgs", orgs);
        // 新增 / 编辑弹窗按角色筛选可选组织：学生只可选班级，教师只可选院系或专业
        request.setAttribute("orgOptionsJson", buildOrgOptionsJson(orgs));
        // 教师「所带班级」：编辑弹窗里勾选的归属班级（user_org 中 type=3）与实际授课班级（已选其课程学生所属班级）取并集，
        // 保证与账号编辑弹窗勾选一致，同时保留按选课数据实时识别授课班级的能力
        Map<String, String> orgTypeById = new HashMap<String, String>();
        for (int i = 0; i < orgs.size(); i++) {
            OrgUnit o = orgs.get(i);
            orgTypeById.put(String.valueOf(o.getId()), o.getType());
        }
        Map<String, String> teacherTaughtClasses = new HashMap<String, String>();
        NoticeDao noticeDao = new NoticeDao();
        for (int i = 0; i < users.size(); i++) {
            User u = users.get(i);
            if (!Constants.ROLE_TEACHER.equals(u.getRole())) {
                continue;
            }
            LinkedHashSet<String> taughtIds = new LinkedHashSet<String>();
            String assignedCsv = u.getOrgIdsCsv();
            if (assignedCsv != null && !assignedCsv.trim().isEmpty()) {
                String[] parts = assignedCsv.split(",");
                for (int j = 0; j < parts.length; j++) {
                    String id = parts[j].trim();
                    if ("3".equals(orgTypeById.get(id))) {
                        taughtIds.add(id);
                    }
                }
            }
            if (u.getRealname() != null && !u.getRealname().trim().isEmpty()) {
                List<OrgUnit> classes = noticeDao.findTeacherClasses(u.getRealname().trim());
                for (int j = 0; j < classes.size(); j++) {
                    taughtIds.add(String.valueOf(classes.get(j).getId()));
                }
            }
            StringBuilder ids = new StringBuilder();
            for (String id : taughtIds) {
                if (ids.length() > 0) {
                    ids.append(',');
                }
                ids.append(id);
            }
            teacherTaughtClasses.put(u.getUsername(), ids.toString());
        }
        request.setAttribute("teacherTaughtClasses", teacherTaughtClasses);
        request.setAttribute("totalUsers", userDao.countUsers(""));
        request.setAttribute("teacherUsers", userDao.countUsers(Constants.ROLE_TEACHER));
        request.setAttribute("studentUsers", userDao.countUsers(Constants.ROLE_STUDENT));
        request.getRequestDispatcher("/users.jsp").forward(request, response);
    }

    /** 组织下拉数据 JSON（id/name/type/parentId），供弹窗按角色动态生成选项 */
    private String buildOrgOptionsJson(List<com.course.entity.OrgUnit> orgs) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < orgs.size(); i++) {
            com.course.entity.OrgUnit o = orgs.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"id\":").append(o.getId())
              .append(",\"name\":\"").append(jsonEsc(o.getName())).append("\"")
              .append(",\"type\":\"").append(jsonEsc(o.getType())).append("\"")
              .append(",\"parentId\":").append(o.getParentId() == null ? 0 : o.getParentId().longValue())
              .append("}");
        }
        sb.append("]");
        return sb.toString();
    }

    private String jsonEsc(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"': sb.append("\\\""); break;
                case '\\': sb.append("\\\\"); break;
                case '\n': sb.append("\\n"); break;
                case '\r': sb.append("\\r"); break;
                case '\t': sb.append("\\t"); break;
                case '<': sb.append("\\u003c"); break;
                case '>': sb.append("\\u003e"); break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }

    private int parsePage(String raw, int totalPages) {
        try {
            int p = Integer.parseInt(raw);
            if (p < 1) {
                p = 1;
            }
            return Math.min(p, totalPages);
        } catch (Exception e) {
            return 1;
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
