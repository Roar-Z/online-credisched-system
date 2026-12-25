package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.ElectiveDao;
import com.course.entity.Course;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.util.List;

/**
 * 教师端选课名单导出 Servlet（创新亮点）
 * <p>
 * 教师只能导出本人承担课程的选课学生名单，管理员可导出任意课程名单：
 * 名单含学号与姓名，属敏感个人信息，按数据归属隔离，直接拼 courseId 越权访问会被 403 拒绝。
 * 纯 Servlet 输出字节流 + JDBC 查询，零第三方依赖。
 * Excel 打开 UTF-8 中文需要写入 BOM 头（EF BB BF），否则会乱码。
 * 导出属敏感操作，成功后写入操作日志便于审计追溯。
 */
@WebServlet(urlPatterns = "/teacher/export", name = "ExportRosterServlet")
public class ExportRosterServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();
    private final ElectiveDao electiveDao = new ElectiveDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        String courseId = request.getParameter("courseId");
        if (courseId == null || courseId.trim().isEmpty()) {
            response.sendError(HttpServletResponse.SC_BAD_REQUEST, "缺少课程编号");
            return;
        }
        courseId = courseId.trim();

        Course course = courseDao.findById(courseId);
        if (course == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND, "课程不存在");
            return;
        }

        // 数据权限：管理员可导出任意课程名单；教师只能导出本人承担课程的名单，防止拼 URL 越权获取学生信息
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || (!me.isAdmin() && !Constants.ROLE_TEACHER.equals(me.getRole()))) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "无权导出选课名单");
            return;
        }
        String myName = me.getRealname() == null ? "" : me.getRealname();
        String owner = course.getTeacher() == null ? "" : course.getTeacher().trim();
        if (!me.isAdmin() && !myName.equals(owner)) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "只能导出本人承担课程的选课名单");
            return;
        }

        List<Object[]> roster = electiveDao.findRosterByCourse(courseId);

        // CSV 文件名：课程编号 + 课程名，URL 编码避免中文文件名乱码
        String fileName = courseId + "_" + course.getCourseName() + "_选课名单.csv";
        String encoded = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20");

        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"");
        response.setHeader("Cache-Control", "no-cache");

        OutputStream out = response.getOutputStream();
        // UTF-8 BOM：让 Excel 正确识别中文
        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        StringBuilder sb = new StringBuilder();
        sb.append("课程编号,课程名称,学号,姓名\n");
        for (Object[] row : roster) {
            String username = String.valueOf(row[0]);
            String realname = String.valueOf(row[1]);
            sb.append(escape(course.getCourseId())).append(',')
              .append(escape(course.getCourseName())).append(',')
              .append(escape(username)).append(',')
              .append(escape(realname)).append('\n');
        }
        out.write(sb.toString().getBytes("UTF-8"));
        out.flush();

        // 敏感操作审计：记录谁在何时导出了哪门课的名单
        LogUtil.record(me, Constants.LOG_EXPORT_ROSTER, courseId,
                "导出课程《" + course.getCourseName() + "》的选课名单（" + roster.size() + " 人）", request);
    }

    /** CSV 字段转义：含逗号/引号/换行时用双引号包裹，内部引号翻倍；对公式开头字符做防注入处理 */
    private String escape(String s) {
        if (s == null) {
            return "";
        }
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
