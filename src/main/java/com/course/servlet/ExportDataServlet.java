package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.ElectiveDao;
import com.course.dao.SettingDao;
import com.course.dao.UserDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;
import com.course.util.TimeUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;

/**
 * 导出中心数据导出（管理员专属）
 * type=courses 课程清单；accounts 账号清单；warnings 学分预警名单
 * 全部 CSV 带 UTF-8 BOM，导出成功后写入操作日志。
 */
@WebServlet(urlPatterns = "/teacher/exportData", name = "ExportDataServlet")
public class ExportDataServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();
    private final UserDao userDao = new UserDao();
    private final ElectiveDao electiveDao = new ElectiveDao();
    private final SettingDao settingDao = new SettingDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "仅管理员可导出报表数据");
            return;
        }
        String type = request.getParameter("type") == null ? "" : request.getParameter("type").trim();
        StringBuilder csv = new StringBuilder();
        String fileName;

        if ("courses".equals(type)) {
            fileName = "课程清单_" + dateStr() + ".csv";
            csv.append("课程编号,课程名称,授课教师,开课专业,学分,上课时间,上课地点,限选人数,已选人数,选课率\n");
            List<Course> courses = courseDao.findPageForStaff("", null, "id", "asc", 0, 5000);
            for (Course c : courses) {
                csv.append(csvCell(c.getCourseId())).append(',')
                   .append(csvCell(c.getCourseName())).append(',')
                   .append(csvCell(c.getTeacher())).append(',')
                   .append(csvCell(c.getOrgName())).append(',')
                   .append(c.getPoint()).append(',')
                   .append(csvCell(c.getTimeText())).append(',')
                   .append(csvCell(c.getLocationText())).append(',')
                   .append(c.getLimited()).append(',')
                   .append(c.getSelectedCount()).append(',')
                   .append(c.getSelectRateText()).append("%\n");
            }
            LogUtil.record(me, Constants.LOG_EXPORT_DATA, "COURSES", "导出课程清单（共 " + courses.size() + " 门）", request);
        } else if ("accounts".equals(type)) {
            fileName = "账号清单_" + dateStr() + ".csv";
            csv.append("账号,姓名,角色,所属组织\n");
            List<User> users = userDao.findUsersPage("", "", null, "role", "desc", 0, 5000);
            for (User u : users) {
                csv.append(csvCell(u.getUsername())).append(',')
                   .append(csvCell(u.getRealname())).append(',')
                   .append(csvCell(u.getRoleName())).append(',')
                   .append(csvCell(u.getOrgName())).append('\n');
            }
            LogUtil.record(me, Constants.LOG_EXPORT_DATA, "ACCOUNTS", "导出账号清单（共 " + users.size() + " 个）", request);
        } else if ("warnings".equals(type)) {
            int minCredit = settingDao.get().getMinCredits();
            fileName = "学分预警名单_" + dateStr() + ".csv";
            csv.append("学号,姓名,所属院系,班级,授课教师,已修学分,已选门数\n");
            List<Object[]> rows = electiveDao.findAllCreditWarnings(minCredit);
            for (Object[] r : rows) {
                csv.append(csvCell(r[0])).append(',')
                   .append(csvCell(r[1])).append(',')
                   .append(csvCell(r[5])).append(',')
                   .append(csvCell(r[6])).append(',')
                   .append(csvCell(r[7])).append(',')
                   .append(r[2]).append(',')
                   .append(r[3]).append('\n');
            }
            LogUtil.record(me, Constants.LOG_EXPORT_DATA, "WARNINGS", "导出学分预警名单（共 " + rows.size() + " 人）", request);
        } else {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "不支持的导出类型");
            return;
        }

        String encoded = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20");
        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"");
        response.setHeader("Cache-Control", "no-store");
        OutputStream out = response.getOutputStream();
        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});
        out.write(csv.toString().getBytes("UTF-8"));
        out.flush();
    }

    private String dateStr() {
        return new SimpleDateFormat("yyyyMMdd").format(new Date());
    }

    private String csvCell(Object v) {
        String s = v == null ? "" : String.valueOf(v);
        if (s.length() > 0) {
            char c0 = s.charAt(0);
            if (c0 == '=' || c0 == '+' || c0 == '-' || c0 == '@' || c0 == '\t' || c0 == '\r') {
                s = "'" + s;
            }
        }
        if (s.indexOf(',') >= 0 || s.indexOf('"') >= 0 || s.indexOf('\n') >= 0 || s.indexOf('\r') >= 0) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }
}
