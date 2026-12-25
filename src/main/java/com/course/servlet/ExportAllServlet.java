package com.course.servlet;

import com.course.dao.ElectiveDao;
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
 * 管理员全局选课汇总导出（管理员专属，教师端不提供）
 * 导出全部学生的全部选课记录，含学号、姓名等个人信息，属敏感操作：
 * 仅管理员可访问，导出成功后写入操作日志；UTF-8 BOM 保证 Excel 打开中文不乱码。
 */
@WebServlet(urlPatterns = "/teacher/exportAll", name = "ExportAllServlet")
public class ExportAllServlet extends HttpServlet {

    private final ElectiveDao electiveDao = new ElectiveDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !me.isAdmin()) {
            response.sendError(HttpServletResponse.SC_FORBIDDEN, "仅管理员可导出选课汇总");
            return;
        }

        List<Object[]> rows = electiveDao.findAllSelectionsForExport();
        String date = new SimpleDateFormat("yyyyMMdd").format(new Date());
        String fileName = "选课汇总_" + date + ".csv";
        String encoded = URLEncoder.encode(fileName, "UTF-8").replace("+", "%20");

        response.setContentType("text/csv;charset=UTF-8");
        response.setHeader("Content-Disposition", "attachment; filename=\"" + encoded + "\"");
        response.setHeader("Cache-Control", "no-store");

        OutputStream out = response.getOutputStream();
        out.write(new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF});

        StringBuilder sb = new StringBuilder();
        sb.append("学号,姓名,课程编号,课程名称,授课教师,学分,上课时间,上课地点\n");
        for (Object[] r : rows) {
            sb.append(escape(r[0])).append(',')
              .append(escape(r[1])).append(',')
              .append(escape(r[2])).append(',')
              .append(escape(r[3])).append(',')
              .append(escape(r[4])).append(',')
              .append(r[5]).append(',')
              .append(escape(r[6])).append(',')
              .append(escape(r[8])).append('\n');
        }
        out.write(sb.toString().getBytes("UTF-8"));
        out.flush();

        LogUtil.record(me, Constants.LOG_EXPORT_ALL, "ALL",
                "导出全校选课汇总（共 " + rows.size() + " 条选课记录）", request);
    }

    /** CSV 字段转义：含逗号/引号/换行时用双引号包裹，内部引号翻倍；对公式开头字符做防注入处理 */
    private String escape(Object value) {
        String s = value == null ? "" : String.valueOf(value);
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
