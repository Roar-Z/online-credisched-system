package com.course.servlet;

import com.course.dao.OrgDao;
import com.course.entity.OrgUnit;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 组织架构管理（管理员专属）：院系 / 专业 / 班级三级结构维护
 * 组织数据存放在新增表 org_unit，账号与课程的归属存放在 user_org / course_org，
 * 不改动 user、course 等原有表结构。
 */
@WebServlet(urlPatterns = "/teacher/org", name = "OrgManageServlet")
public class OrgManageServlet extends HttpServlet {

    private final OrgDao orgDao = new OrgDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }
        String msg = (String) request.getSession().getAttribute(Constants.MSG);
        String msgType = (String) request.getSession().getAttribute(Constants.MSG_TYPE);
        if (msg != null) {
            request.getSession().removeAttribute(Constants.MSG);
            request.getSession().removeAttribute(Constants.MSG_TYPE);
        }
        request.setAttribute("active", "org");
        request.setAttribute("flash", msg);
        request.setAttribute("flashOk", !"err".equals(msgType));
        List<OrgUnit> all = orgDao.findAll();
        int cnt1 = 0, cnt2 = 0, cnt3 = 0;
        for (OrgUnit u : all) {
            if ("1".equals(u.getType())) {
                cnt1++;
            } else if ("2".equals(u.getType())) {
                cnt2++;
            } else {
                cnt3++;
            }
        }
        List<OrgUnit> ordered = orderAsTree(all);
        // 统计口径：账号数、课程数按「本级 + 全部下级」汇总；课程归属专业，院系看得到下属各专业的课程汇总
        Map<Long, OrgUnit> byId = new HashMap<Long, OrgUnit>();
        for (OrgUnit u : all) {
            byId.put(u.getId(), u);
        }
        Map<Long, Integer> sumUsers = new HashMap<Long, Integer>();
        Map<Long, Integer> sumCourses = new HashMap<Long, Integer>();
        Map<Long, List<String>> courseNamesByOrg = orgDao.findCourseNamesByOrg();
        Map<Long, List<String>> sumCourseNames = new HashMap<Long, List<String>>();
        Map<Long, List<String>> userNamesByOrg = orgDao.findUserNamesByOrg();
        Map<Long, List<String>> sumUserNames = new HashMap<Long, List<String>>();
        for (OrgUnit u : all) {
            List<String> ownNames = courseNamesByOrg.get(u.getId());
            List<String> ownUserNames = userNamesByOrg.get(u.getId());
            java.util.Set<Long> seen = new java.util.HashSet<Long>();
            OrgUnit cur = u;
            while (cur != null && seen.add(cur.getId())) {
                Long cid = cur.getId();
                Integer pu = sumUsers.get(cid);
                sumUsers.put(cid, (pu == null ? 0 : pu) + u.getUserCount());
                Integer pc = sumCourses.get(cid);
                sumCourses.put(cid, (pc == null ? 0 : pc) + u.getCourseCount());
                if (ownNames != null && !ownNames.isEmpty()) {
                    List<String> list = sumCourseNames.get(cid);
                    if (list == null) {
                        list = new ArrayList<String>();
                        sumCourseNames.put(cid, list);
                    }
                    for (String nm : ownNames) {
                        if (!list.contains(nm)) {
                            list.add(nm);
                        }
                    }
                }
                if (ownUserNames != null && !ownUserNames.isEmpty()) {
                    List<String> list = sumUserNames.get(cid);
                    if (list == null) {
                        list = new ArrayList<String>();
                        sumUserNames.put(cid, list);
                    }
                    for (String nm : ownUserNames) {
                        if (!list.contains(nm)) {
                            list.add(nm);
                        }
                    }
                }
                Long pid = cur.getParentId();
                cur = (pid != null && byId.containsKey(pid)) ? byId.get(pid) : null;
            }
        }
        request.setAttribute("orgs", ordered);
        request.setAttribute("orgJson", buildOrgJson(ordered, sumUsers, sumCourses, sumCourseNames, sumUserNames));
        request.setAttribute("orgTotal", all.size());
        request.setAttribute("orgCnt1", cnt1);
        request.setAttribute("orgCnt2", cnt2);
        request.setAttribute("orgCnt3", cnt3);
        request.getRequestDispatcher("/org.jsp").forward(request, response);
    }

    /** 页面架构图数据（JSON 数组）：字段均经过转义，直接内嵌到 script 中供前端布局绘制 */
    private String buildOrgJson(List<OrgUnit> list, Map<Long, Integer> sumUsers,
                                Map<Long, Integer> sumCourses, Map<Long, List<String>> sumCourseNames,
                                Map<Long, List<String>> sumUserNames) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < list.size(); i++) {
            OrgUnit u = list.get(i);
            if (i > 0) {
                sb.append(",");
            }
            Integer tu = sumUsers.get(u.getId());
            Integer tc = sumCourses.get(u.getId());
            List<String> names = sumCourseNames.get(u.getId());
            List<String> userNames = sumUserNames.get(u.getId());
            sb.append("{\"id\":").append(u.getId())
              .append(",\"name\":\"").append(jsonEsc(u.getName())).append("\"")
              .append(",\"type\":\"").append(u.getType()).append("\"")
              .append(",\"typeName\":\"").append(u.getTypeName()).append("\"")
              .append(",\"parent\":").append(u.getParentId() == null ? "null" : String.valueOf(u.getParentId()))
              .append(",\"users\":").append(tu == null ? 0 : tu)
              .append(",\"courses\":").append(tc == null ? 0 : tc)
              .append(",\"ownUsers\":").append(u.getUserCount())
              .append(",\"ownCourses\":").append(u.getCourseCount())
              .append(",\"courseNames\":[");
            if (names != null) {
                for (int j = 0; j < names.size(); j++) {
                    if (j > 0) {
                        sb.append(",");
                    }
                    sb.append("\"").append(jsonEsc(names.get(j))).append("\"");
                }
            }
            sb.append("],\"userNames\":[");
            if (userNames != null) {
                for (int j = 0; j < userNames.size(); j++) {
                    if (j > 0) {
                        sb.append(",");
                    }
                    sb.append("\"").append(jsonEsc(userNames.get(j))).append("\"");
                }
            }
            sb.append("]}");
        }
        return sb.append("]").toString();
    }

    /**
     * 将平铺组织列表整理为树状前序（父节点紧邻其全部下级），并写入页面渲染用的层级缩进引导线。
     * 支持任意层级；父级不存在的孤儿节点当作根节点展示。
     */
    private List<OrgUnit> orderAsTree(List<OrgUnit> all) {
        Map<Long, OrgUnit> byId = new HashMap<>();
        for (OrgUnit u : all) {
            byId.put(u.getId(), u);
        }
        Map<Long, List<OrgUnit>> children = new HashMap<>();
        List<OrgUnit> roots = new ArrayList<>();
        for (OrgUnit u : all) {
            Long pid = u.getParentId();
            if (pid == null || !byId.containsKey(pid)) {
                roots.add(u);
            } else {
                List<OrgUnit> list = children.get(pid);
                if (list == null) {
                    list = new ArrayList<>();
                    children.put(pid, list);
                }
                list.add(u);
            }
        }
        List<OrgUnit> ordered = new ArrayList<>();
        List<Boolean> rootFlag = new ArrayList<>();
        for (OrgUnit root : roots) {
            walk(root, 0, rootFlag, true, children, ordered);
        }
        return ordered;
    }

    private void walk(OrgUnit u, int depth, List<Boolean> ancestorLast, boolean isLast,
                      Map<Long, List<OrgUnit>> children, List<OrgUnit> ordered) {
        u.setDepth(depth);
        List<String> guides = new ArrayList<>();
        for (Boolean last : ancestorLast) {
            guides.add(last ? "t-line t-blank" : "t-line");
        }
        if (depth > 0) {
            guides.add(isLast ? "t-line t-last" : "t-line");
        }
        u.setGuideClasses(guides);
        ordered.add(u);
        List<OrgUnit> kids = children.get(u.getId());
        if (kids == null || kids.isEmpty()) {
            return;
        }
        List<Boolean> nextAnc = new ArrayList<>(ancestorLast);
        if (depth > 0) {
            nextAnc.add(isLast);
        }
        for (int i = 0; i < kids.size(); i++) {
            walk(kids.get(i), depth + 1, nextAnc, i == kids.size() - 1, children, ordered);
        }
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        boolean ajax = "1".equals(trim(request.getParameter("ajax")));
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            if (ajax) {
                if (me == null) {
                    ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
                } else {
                    ApiUtil.write(response, ApiUtil.FORBIDDEN, "当前账号无权管理组织", null);
                }
                return;
            }
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }
        String action = trim(request.getParameter("action"));
        String idStr = trim(request.getParameter("id"));
        String name = trim(request.getParameter("name"));

        if ("delete".equals(action)) {
            long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                back(request, response, "组织编号不正确", "err");
                return;
            }
            OrgUnit unit = orgDao.findById(id);
            if (unit == null) {
                back(request, response, "组织不存在或已删除", "err");
                return;
            }
            String err = orgDao.delete(id);
            if (err != null) {
                back(request, response, err, "err");
                return;
            }
            LogUtil.record(me, Constants.LOG_DELETE_ORG, unit.getName(),
                    "删除组织「" + unit.getName() + "」（" + unit.getTypeName() + "）", request);
            back(request, response, "组织「" + unit.getName() + "」已删除", "ok");
            return;
        }

        if (name.isEmpty() || name.length() > 40) {
            if (ajax) {
                ApiUtil.write(response, ApiUtil.BAD_REQUEST, "组织名称必填且不超过 40 个字", null);
                return;
            }
            back(request, response, "组织名称必填且不超过 40 个字", "err");
            return;
        }

        if ("update".equals(action)) {
            long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                back(request, response, "组织编号不正确", "err");
                return;
            }
            OrgUnit unit = orgDao.findById(id);
            if (unit == null) {
                back(request, response, "组织不存在或已删除", "err");
                return;
            }
            String newType = trim(request.getParameter("type"));
            if (!"1".equals(newType) && !"2".equals(newType) && !"3".equals(newType)) {
                back(request, response, "请选择组织类型（院系 / 专业 / 班级）", "err");
                return;
            }
            Long newParentId = parseParentId(request);
            if ("1".equals(newType)) {
                newParentId = null;
            } else if (newParentId != null) {
                if (newParentId.longValue() == id) {
                    back(request, response, "上级组织不能选择自己", "err");
                    return;
                }
                OrgUnit parent = orgDao.findById(newParentId);
                if (parent == null) {
                    back(request, response, "上级组织不存在", "err");
                    return;
                }
                if (orgDao.findIdsWithDescendants(id).contains(newParentId)) {
                    back(request, response, "上级组织不能选择自己的下级，避免形成循环", "err");
                    return;
                }
            }
            // 重名校验：同一上级、同一类型下不允许出现两个同名组织（排除自身）
            if (orgDao.findDuplicateId(name, newType, newParentId, id) > 0) {
                back(request, response, "同一上级下已存在同名" + typeName(newType) + "「" + name + "」，请更换名称或调整上级", "err");
                return;
            }
            if (orgDao.update(id, name, newType, newParentId)) {
                StringBuilder detail = new StringBuilder();
                if (!unit.getName().equals(name)) {
                    detail.append("名称：").append(unit.getName()).append(" → ").append(name).append("；");
                }
                if (!unit.getType().equals(newType)) {
                    detail.append("类型：").append(unit.getTypeName()).append(" → ").append(typeName(newType)).append("；");
                }
                Long oldParent = unit.getParentId();
                boolean parentChanged = (oldParent == null ? newParentId != null : !oldParent.equals(newParentId));
                if (parentChanged) {
                    detail.append("上级组织：").append(unit.getParentName() == null || unit.getParentName().isEmpty() ? "无" : unit.getParentName())
                          .append(" → ");
                    if (newParentId == null) {
                        detail.append("无");
                    } else {
                        OrgUnit p = orgDao.findById(newParentId);
                        detail.append(p == null ? String.valueOf(newParentId) : p.getName());
                    }
                    detail.append("；");
                }
                String logDetail = detail.length() == 0 ? "编辑组织「" + name + "」" : "编辑组织「" + name + "」：" + detail;
                LogUtil.record(me, Constants.LOG_UPDATE_ORG, name, logDetail, request);
                back(request, response, "组织「" + name + "」已更新", "ok");
            } else {
                back(request, response, "保存失败，请稍后重试", "err");
            }
            return;
        }

        if ("rename".equals(action)) {
            long id;
            try {
                id = Long.parseLong(idStr);
            } catch (NumberFormatException e) {
                back(request, response, "组织编号不正确", "err");
                return;
            }
            OrgUnit unit = orgDao.findById(id);
            if (unit == null) {
                back(request, response, "组织不存在或已删除", "err");
                return;
            }
            if (orgDao.findDuplicateId(name, unit.getType(), unit.getParentId(), id) > 0) {
                back(request, response, "同一上级下已存在同名" + typeName(unit.getType()) + "「" + name + "」，请更换名称", "err");
                return;
            }
            if (orgDao.updateName(id, name)) {
                LogUtil.record(me, Constants.LOG_UPDATE_ORG, name,
                        "组织改名：" + unit.getName() + " → " + name, request);
                back(request, response, "组织名称已更新为「" + name + "」", "ok");
            } else {
                back(request, response, "保存失败，请稍后重试", "err");
            }
            return;
        }

        // 新增组织：院系为顶级（无上级）；专业/班级可自由选择任意组织为上级，也可不选
        String type = trim(request.getParameter("type"));
        if (!"1".equals(type) && !"2".equals(type) && !"3".equals(type)) {
            if (ajax) {
                ApiUtil.write(response, ApiUtil.BAD_REQUEST, "请选择组织类型（院系 / 专业 / 班级）", null);
                return;
            }
            back(request, response, "请选择组织类型（院系 / 专业 / 班级）", "err");
            return;
        }
        Long parentId = parseParentId(request);
        if ("1".equals(type)) {
            parentId = null;
        } else if (parentId != null) {
            OrgUnit parent = orgDao.findById(parentId);
            if (parent == null) {
                if (ajax) {
                    ApiUtil.write(response, ApiUtil.BAD_REQUEST, "上级组织不存在", null);
                    return;
                }
                back(request, response, "上级组织不存在", "err");
                return;
            }
        }
        long newId = orgDao.findDuplicateId(name, type, parentId, 0);
        if (newId > 0) {
            // 同一上级下已有同名同类型组织：不重复创建，提示已有组织
            String msg = "同一上级下已存在同名" + typeName(type) + "「" + name + "」，请勿重复创建";
            if (ajax) {
                ApiUtil.write(response, ApiUtil.CONFLICT, msg, null);
            } else {
                back(request, response, msg, "err");
            }
            return;
        }
        newId = orgDao.addReturnId(name, type, parentId);
        if (newId > 0) {
            LogUtil.record(me, Constants.LOG_ADD_ORG, name,
                    "新增组织「" + name + "」（" + typeName(type) + "）", request);
            if (ajax) {
                ApiUtil.write(response, ApiUtil.SUCCESS, "已新增" + typeName(type) + "「" + name + "」",
                        "{\"id\":" + newId + ",\"name\":\"" + ApiUtil.escape(name)
                                + "\",\"type\":\"" + type + "\",\"typeName\":\""
                                + ApiUtil.escape(typeName(type)) + "\"}");
                return;
            }
            back(request, response, "已新增" + typeName(type) + "「" + name + "」", "ok");
        } else {
            if (ajax) {
                ApiUtil.write(response, ApiUtil.SERVER_ERROR, "新增组织失败，请稍后重试", null);
                return;
            }
            back(request, response, "新增组织失败，请稍后重试", "err");
        }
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

    private Long parseParentId(HttpServletRequest request) {
        String parentStr = trim(request.getParameter("parentId"));
        if (!parentStr.isEmpty()) {
            try {
                return Long.parseLong(parentStr);
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private String typeName(String type) {
        if ("1".equals(type)) {
            return "院系";
        }
        return "2".equals(type) ? "专业" : "班级";
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg, String type)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        request.getSession().setAttribute(Constants.MSG_TYPE, type);
        response.sendRedirect(request.getContextPath() + "/teacher/org");
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
