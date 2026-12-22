package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.ElectiveDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 教师端「个人信息」页面数据（入口：顶栏账号下拉「个人信息」→ 独立页面 /teacher/profile）。
 * <p>
 * 只服务教师本人（role=1），管理员与学生在入口与数据层双重拦截：
 * - 入口：仅教师顶栏账号下拉展示「个人信息」链接（左栏不单设分组），管理员端组件不动；
 * - 数据层：本 Servlet 再次校验角色，非教师直接回退到各自首页，避免越权看到他人/全局数据。
 * <p>
 * 页面所有数据均为服务端实时查询并渲染（非前端写死、非占位符）：
 * - 基本资料：姓名、工号、角色、所属院系，均取自登录会话中的 User；
 * - 教学概览：主讲课程、开课学分、授课学生、选课人次，口径与「教学概览」一致，直接查 course / elective；
 * - 账号安全：账号状态、最近登录时间（取自本次登录写入的 Session 时间），并标注数据来源与统计时间。
 */
@WebServlet(urlPatterns = "/teacher/profile", name = "TeacherProfileServlet")
public class TeacherProfileServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();
    private final ElectiveDao electiveDao = new ElectiveDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 禁止缓存：个人数据随选课/退选实时变化，刷新即取最新
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate, max-age=0");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        HttpSession session = request.getSession(false);
        User me = session == null ? null : (User) session.getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        // 仅教师本人可访问：管理员回其数据总览，学生由 AuthFilter 在 /teacher/* 已拦截，这里兜底
        if (me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/teacher/stats");
            return;
        }
        if (!Constants.ROLE_TEACHER.equals(me.getRole())) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String teacher = me.getRealname() == null ? "" : me.getRealname().trim();

        // 教学概览：与 ProfileStatsServlet / TeacherStatsServlet 完全同一口径，实时查库
        // 汇总指标走聚合查询，承担课程明细按页查询（每页 3 门，与卡片高度匹配）
        final int pageSize = 3;
        int courseCount = courseDao.countByTeacher(teacher);
        int totalPages = Math.max(1, (courseCount + pageSize - 1) / pageSize);
        int page = 1;
        String pageStr = request.getParameter("page");
        if (pageStr != null && !pageStr.trim().isEmpty()) {
            try {
                page = Integer.parseInt(pageStr.trim());
            } catch (NumberFormatException ignored) {
            }
        }
        if (page < 1) {
            page = 1;
        }
        if (page > totalPages) {
            page = totalPages;
        }
        List<Course> pageCourses = courseDao.findByTeacherWithCount(teacher, (page - 1) * pageSize, pageSize);
        int[] sums = courseDao.sumCreditsAndSelections(teacher);
        int credits = sums[0];
        int selections = sums[1];
        int students = electiveDao.countStudentsOfTeacher(teacher);

        request.setAttribute("courseCount", courseCount);
        request.setAttribute("credits", credits);
        request.setAttribute("studentCount", students);
        request.setAttribute("selections", selections);
        // 承担课程明细（名称、学分、已选人数 / 限选人数），分页数据
        request.setAttribute("myCourses", pageCourses);
        request.setAttribute("coursePage", page);
        request.setAttribute("courseTotalPages", totalPages);

        // 账号安全：最近登录取自登录时写入的会话时间；无则留空由页面显示占位
        Object lastLogin = session.getAttribute(Constants.LAST_LOGIN_TIME);
        request.setAttribute("lastLogin", lastLogin == null ? "" : String.valueOf(lastLogin));
        request.setAttribute("statTime", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));

        request.getRequestDispatcher("/teacherProfile.jsp").forward(request, response);
    }
}
