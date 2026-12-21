package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.OrgDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;
import java.util.Map;

/**
 * 教师/管理员课程列表（课程管理）
 * 支持关键词、开课院系筛选、分页与按编号/名称/选课人数/名额排序，统计卡使用全局口径。
 */
@WebServlet(urlPatterns = "/teacher/courses", name = "CourseListServlet")
public class CourseListServlet extends HttpServlet {

    private static final int PAGE_SIZE = 8;
    private final CourseDao courseDao = new CourseDao();
    private final OrgDao orgDao = new OrgDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);

        String kw = Constants.cleanKeyword(request.getParameter("kw"));
        String orgStr = trim(request.getParameter("org"));
        long orgId = 0;
        List<Long> orgIds = null;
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
        // 课程范围：教师默认只看本人承担课程（mine），可切全部（all）；管理员默认全部。
        boolean admin = me != null && me.isAdmin();
        String scope = trim(request.getParameter("scope"));
        if (admin) {
            scope = "all";   // 管理员管全局，范围固定全部
        } else if (!"all".equals(scope)) {
            scope = "mine";  // 教师默认本人课程；非法值也回落到本人
        }
        String teacherFilter = "mine".equals(scope) && me != null ? me.getRealname() : null;

        String sort = trim(request.getParameter("sort"));
        if (!"name".equals(sort) && !"selected".equals(sort) && !"limit".equals(sort)) {
            sort = "id";
        }
        String dir = "desc".equalsIgnoreCase(trim(request.getParameter("dir"))) ? "desc" : "asc";

        int total = courseDao.countForStaff(kw, orgIds, teacherFilter);
        int totalPages = (int) Math.ceil(total * 1.0 / PAGE_SIZE);
        if (totalPages < 1) {
            totalPages = 1;
        }
        int page = parsePage(request.getParameter("page"), totalPages);
        int offset = (page - 1) * PAGE_SIZE;
        List<Course> courses = courseDao.findPageForStaff(kw, orgIds, teacherFilter, sort, dir, offset, PAGE_SIZE);

        request.setAttribute("active", "courses");
        request.setAttribute("courses", courses);
        request.setAttribute("scope", scope);
        request.setAttribute("myName", me == null ? "" : me.getRealname());
        request.setAttribute("kw", kw);
        request.setAttribute("orgFilter", orgId == 0 ? "" : String.valueOf(orgId));
        request.setAttribute("sort", sort);
        request.setAttribute("dir", dir);
        request.setAttribute("page", page);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("total", total);
        request.setAttribute("pageSize", PAGE_SIZE);
        request.setAttribute("orgs", orgDao.findColleges());
        Map<String, Integer> portal = courseDao.getPortalStats();
        request.setAttribute("portal", portal);
        request.getRequestDispatcher("/courseList.jsp").forward(request, response);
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
