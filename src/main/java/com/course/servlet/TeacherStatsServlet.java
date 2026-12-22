package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.OrgDao;
import com.course.dao.SettingDao;
import com.course.dao.UserDao;
import com.course.entity.Course;
import com.course.entity.OrgUnit;
import com.course.entity.User;
import com.course.util.Constants;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 教学概览 / 数据总览 Servlet（原「统计报表」已整合进本页）
 * <p>
 * 教师登录：只统计本人承担课程的教学数据（教学概览）；
 * 管理员登录：一个页面内完成全局概览 + 按开课院系/授课教师筛选的统计报表与导出入口（课程归属专业，按院系统计时归并下属专业）。
 * 图表用本地 ECharts，后端仅提供聚合数据，保持 JSP/Servlet 技术栈。
 */
@WebServlet(urlPatterns = "/teacher/stats", name = "TeacherStatsServlet")
public class TeacherStatsServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();
    private final UserDao userDao = new UserDao();
    private final OrgDao orgDao = new OrgDao();
    private final SettingDao settingDao = new SettingDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 当前登录人：教师用真实姓名匹配 course.teacher；管理员看全部课程
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        boolean admin = me != null && me.isAdmin();
        String teacher = me == null ? "" : me.getRealname();

        List<Course> mine;
        if (admin) {
            // 管理员：按开课院系筛选（统计范围含该院系下属各专业），筛选条件作用于下方图表与统计报表
            String orgStr = trim(request.getParameter("org"));
            String teacherFilter = "";
            Long orgId = null;
            if (!orgStr.isEmpty()) {
                try {
                    orgId = Long.parseLong(orgStr);
                } catch (NumberFormatException ignored) {
                }
            }
            List<Long> orgIds = orgId == null ? null : orgDao.findIdsWithDescendants(orgId);
            mine = courseDao.findReportCourses(orgIds, teacherFilter);

            List<OrgUnit> orgs = orgDao.findColleges();
            String orgLabel = "全部院系";
            if (orgId != null) {
                for (OrgUnit o : orgs) {
                    if (o.getId() == orgId.longValue()) {
                        orgLabel = o.getName();
                        break;
                    }
                }
            }
            List<Object[]> trend = courseDao.getSelectTrend(7);
            int trendMax = 1;
            for (Object[] t : trend) {
                int c = (Integer) t[1];
                if (c > trendMax) {
                    trendMax = c;
                }
            }
            request.setAttribute("orgs", orgs);
            request.setAttribute("orgFilter", orgId == null ? "" : String.valueOf(orgId));
            request.setAttribute("teacherFilter", teacherFilter);
            request.setAttribute("filtered", orgId != null);
            request.setAttribute("filterSummary", orgLabel);
            request.setAttribute("generatedAt", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss").format(new Date()));
            request.setAttribute("reportCourses", mine);
            request.setAttribute("orgReport", courseDao.getOrgReport(orgIds, teacherFilter));
            request.setAttribute("trend", trend);
            request.setAttribute("trendMax", trendMax);
            request.setAttribute("studentCountFiltered", courseDao.countStudentsByFilter(orgIds, teacherFilter));
            // 顶部四格概览始终为全局口径，不受下方报表筛选条件影响
            List<Course> allCourses = courseDao.findReportCourses(null, "");
            int overviewSelections = 0;
            for (Course ac : allCourses) {
                overviewSelections += ac.getSelectedCount();
            }
            request.setAttribute("overviewCourses", allCourses.size());
            request.setAttribute("overviewSelections", overviewSelections);
            request.setAttribute("overviewStudents", courseDao.countStudentsByFilter(null, ""));
            request.setAttribute("minCredits", settingDao.get().getMinCredits());
            // 全局账号规模（不受筛选影响）
            request.setAttribute("teacherCount", userDao.countUsers(Constants.ROLE_TEACHER));
            request.setAttribute("studentCount", userDao.countUsers(Constants.ROLE_STUDENT));
            request.setAttribute("workload", courseDao.getTeacherWorkload());
        } else {
            mine = courseDao.findByTeacherWithCount(teacher);
        }

        int courseCount = mine.size();       // 带课门数
        int selections = 0;                  // 累计选课人次
        int totalPoints = 0;                 // 总学分
        int weeklyPeriods = 0;               // 周课时：每周固定上课时段数（两次课，去重）
        Map<Integer, Integer> creditDist = new LinkedHashMap<>();

        for (Course c : mine) {
            selections += c.getSelectedCount();
            totalPoints += c.getPoint();

            // 学分结构：各学分的课程门数，供左图「课程学分结构」使用
            int p = c.getPoint();
            Integer old = creditDist.get(p);
            creditDist.put(p, (old == null ? 0 : old) + 1);

            // 周课时：按每门课每周全部上课安排折算（每次按 45 分钟 1 节，四舍五入至少 1 节）
            weeklyPeriods += c.getWeekPeriods();
        }

        request.setAttribute("isAdmin", admin);
        request.setAttribute("teacher", admin ? "全部课程" : teacher);
        request.setAttribute("mine", mine);
        request.setAttribute("courseCount", courseCount);
        request.setAttribute("selections", selections);
        request.setAttribute("totalPoints", totalPoints);
        request.setAttribute("weeklyPeriods", weeklyPeriods);
        request.setAttribute("credits", creditDist);
        // 图表数据以 JSON 内嵌，页面切换筛选时前端局部刷新容器后可直接重新渲染图表（不整页跳转、不闪屏）
        request.setAttribute("statsDataJson",
                buildStatsJson(admin, mine, creditDist, admin ? "暂无课程" : "您暂未承担课程"));

        request.getRequestDispatcher("/stats.jsp").forward(request, response);
    }

    /** 组装图表所需 JSON：课程选课率 + 学分结构，字段名与前端脚本对应 */
    private String buildStatsJson(boolean admin, List<Course> mine, Map<Integer, Integer> creditDist, String emptyText) {
        StringBuilder sb = new StringBuilder();
        sb.append("{\"admin\":").append(admin).append(",\"emptyText\":\"").append(jsonEsc(emptyText)).append("\",\"courses\":[");
        for (int i = 0; i < mine.size(); i++) {
            Course c = mine.get(i);
            if (i > 0) {
                sb.append(",");
            }
            sb.append("{\"name\":\"").append(jsonEsc(c.getCourseName()))
              .append("\",\"selected\":").append(c.getSelectedCount())
              .append(",\"limited\":").append(c.getLimited())
              .append(",\"full\":").append(c.isFull()).append("}");
        }
        sb.append("],\"credits\":[");
        boolean first = true;
        for (Map.Entry<Integer, Integer> e : creditDist.entrySet()) {
            if (!first) {
                sb.append(",");
            }
            first = false;
            sb.append("{\"name\":\"").append(e.getKey()).append(" 学分\",\"value\":").append(e.getValue()).append("}");
        }
        sb.append("]}");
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

    /** 时间段编码合法性：两位，十位周几(1~5)、个位时段(1~5)，合法计 1 课时 */
    private int countPeriods(String code) {
        if (code == null || code.length() != 2) {
            return 0;
        }
        int day = Character.getNumericValue(code.charAt(0));
        int period = Character.getNumericValue(code.charAt(1));
        return (day >= 1 && day <= 5 && period >= 1 && period <= 5) ? 1 : 0;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
