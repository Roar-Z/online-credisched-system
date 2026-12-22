package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.NoticeDao;
import com.course.dao.OrgDao;
import com.course.dao.SettingDao;
import com.course.dao.TeacherStudentDao;
import com.course.entity.Course;
import com.course.entity.OrgUnit;
import com.course.entity.TeacherStudent;
import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.LogUtil;

import org.apache.poi.ss.usermodel.BorderStyle;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.FillPatternType;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.HorizontalAlignment;
import org.apache.poi.ss.usermodel.IndexedColors;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.VerticalAlignment;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URLEncoder;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 教师端「学生管理」Servlet（只读）。
 * <p>
 * 复用管理员账号管理的列表 / 筛选 / 分页布局，但数据范围严格限定为
 * 「选修本人承担课程的学生」，不暴露同班未选本人课程的学生，也不提供账号新增 / 编辑 / 重置密码。
 * 支持按班级（本人所带班级）、本人课程、学号 / 姓名筛选，排序分页与导出当前筛选名单；
 * 管理员访问会回到账号管理（/teacher/users），学生由 AuthFilter 拦截。
 */
@WebServlet(urlPatterns = {"/teacher/students", "/teacher/students/export"}, name = "TeacherStudentServlet")
public class TeacherStudentServlet extends HttpServlet {

    private static final int PAGE_SIZE = 8;

    private final TeacherStudentDao studentDao = new TeacherStudentDao();
    private final NoticeDao noticeDao = new NoticeDao();
    private final CourseDao courseDao = new CourseDao();
    private final OrgDao orgDao = new OrgDao();
    private final SettingDao settingDao = new SettingDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            response.sendRedirect(request.getContextPath() + "/login.jsp");
            return;
        }
        // 本页仅服务教师：管理员回账号管理，其他角色回到角色错误页
        if (me.isAdmin()) {
            response.sendRedirect(request.getContextPath() + "/teacher/users");
            return;
        }
        if (!Constants.ROLE_TEACHER.equals(me.getRole())) {
            response.sendRedirect(request.getContextPath() + "/error.jsp?code=role");
            return;
        }

        String teacher = me.getRealname() == null ? "" : me.getRealname().trim();
        List<OrgUnit> classes = noticeDao.findTeacherClasses(teacher);
        List<Course> myCourses = courseDao.findByTeacherWithCount(teacher);

        String kw = Constants.cleanKeyword(request.getParameter("kw"));
        if (kw.length() > 50) {
            kw = kw.substring(0, 50);
        }

        // 班级筛选项必须属于本人所带班级，否则按未筛选处理，防止拼参数探测其他班级
        Long classId = null;
        String classStr = trim(request.getParameter("classId"));
        if (!classStr.isEmpty()) {
            try {
                long parsed = Long.parseLong(classStr);
                for (OrgUnit cl : classes) {
                    if (cl.getId() == parsed) {
                        classId = parsed;
                        break;
                    }
                }
            } catch (NumberFormatException ignored) {
            }
        }

        // 课程筛选项必须是本人承担的课程，否则忽略，防止借筛选越权查看其他教师学生
        String courseId = trim(request.getParameter("courseId"));
        boolean validCourse = false;
        if (!courseId.isEmpty()) {
            for (Course c : myCourses) {
                if (c.getCourseId().equals(courseId)) {
                    validCourse = true;
                    break;
                }
            }
        }
        if (!validCourse) {
            courseId = "";
        }

        String sort = trim(request.getParameter("sort"));
        if (!"username".equals(sort) && !"realname".equals(sort)
                && !"class".equals(sort) && !"totalCredits".equals(sort)) {
            sort = "username";
        }
        String dir = "desc".equalsIgnoreCase(trim(request.getParameter("dir"))) ? "desc" : "asc";
        int minCredit = settingDao.get().getMinCredits();

        // 导出当前筛选结果（不分页，Excel 工作簿）
        if (request.getServletPath() != null && request.getServletPath().endsWith("/export")) {
            exportXlsx(response, request, me, teacher, kw, classId, courseId, sort, dir, minCredit, classes, myCourses);
            return;
        }

        int totalFiltered = studentDao.count(teacher, kw, classId, courseId);
        int pageSize = parsePageSize(request.getParameter("pageSize"));
        int totalPages = (int) Math.ceil(totalFiltered * 1.0 / pageSize);
        if (totalPages < 1) {
            totalPages = 1;
        }
        int page = parsePage(request.getParameter("page"), totalPages);
        int offset = (page - 1) * pageSize;

        List<TeacherStudent> students = studentDao.findPage(teacher, kw, classId, courseId, sort, dir, offset, pageSize);
        studentDao.fillMyCourses(teacher, students);
        decorateStudents(students, minCredit);

        int totalStudents = studentDao.count(teacher, "", null, "");

        request.setAttribute("active", "students");
        request.setAttribute("students", students);
        request.setAttribute("classes", classes);
        request.setAttribute("myCourses", myCourses);
        request.setAttribute("kw", kw);
        request.setAttribute("classFilter", classId == null ? "" : String.valueOf(classId));
        request.setAttribute("courseFilter", courseId);
        request.setAttribute("sort", sort);
        request.setAttribute("dir", dir);
        request.setAttribute("page", page);
        request.setAttribute("totalPages", totalPages);
        request.setAttribute("totalFiltered", totalFiltered);
        request.setAttribute("totalStudents", totalStudents);
        request.setAttribute("classCount", classes.size());
        request.setAttribute("courseCount", myCourses.size());
        request.setAttribute("pageSize", pageSize);
        request.setAttribute("minCredit", minCredit);
        request.getRequestDispatcher("/teacherStudents.jsp").forward(request, response);
    }

    /** 补全班级路径（院系 / 专业 / 班级）、学分预警状态与学生本人类课程列表 */
    private void decorateStudents(List<TeacherStudent> students, int minCredit) {
        if (students == null || students.isEmpty()) {
            return;
        }
        Map<Long, OrgUnit> orgMap = new HashMap<Long, OrgUnit>();
        List<OrgUnit> allOrgs = orgDao.findAll();
        for (OrgUnit o : allOrgs) {
            orgMap.put(o.getId(), o);
        }
        for (TeacherStudent s : students) {
            s.setWarning(s.getTotalCredits() < minCredit);
            s.setClassPath(buildClassPath(s.getClassIds(), orgMap));
        }
    }

    /**
     * 由班级组织 ID 向上追溯到院系，拼出「院系 / 专业 / 班级」；
     * 多个班级用分号隔开，无班级显示「未分配班级」。
     */
    private String buildClassPath(String classIds, Map<Long, OrgUnit> orgMap) {
        if (classIds == null || classIds.trim().isEmpty()) {
            return "未分配班级";
        }
        StringBuilder result = new StringBuilder();
        String[] parts = classIds.split(",");
        for (String part : parts) {
            long id;
            try {
                id = Long.parseLong(part.trim());
            } catch (NumberFormatException e) {
                continue;
            }
            OrgUnit cur = orgMap.get(id);
            if (cur == null) {
                continue;
            }
            List<String> names = new ArrayList<String>();
            int guard = 0;
            while (cur != null && guard++ < 8) {
                names.add(0, cur.getName());
                Long pid = cur.getParentId();
                cur = pid == null ? null : orgMap.get(pid);
            }
            if (result.length() > 0) {
                result.append("；");
            }
            for (int i = 0; i < names.size(); i++) {
                if (i > 0) {
                    result.append(" / ");
                }
                result.append(names.get(i));
            }
        }
        return result.length() == 0 ? "未分配班级" : result.toString();
    }

    /**
     * 导出当前筛选条件下的所带学生名单为 Excel 工作簿（.xlsx）。
     * <p>
     * 文件名按范围区分：全部班级 / 具体班级（如有课程、关键字筛选也追加后缀）并带导出日期；
     * 表格首行冻结并启用自动筛选，导出全部班级时可直接在 Excel 的「所属班级」列筛选某个班级。
     */
    private void exportXlsx(HttpServletResponse response, HttpServletRequest request, User me,
                            String teacher, String kw, Long classId, String courseId,
                            String sort, String dir, int minCredit,
                            List<OrgUnit> classes, List<Course> myCourses) throws IOException {
        List<TeacherStudent> students = studentDao.findAll(teacher, kw, classId, courseId, sort, dir);
        studentDao.fillMyCourses(teacher, students);
        decorateStudents(students, minCredit);

        // 文件名范围：指定班级取班级名，未指定即全部班级
        String classLabel = "全部班级";
        if (classId != null) {
            for (OrgUnit cl : classes) {
                if (cl.getId() == classId.longValue()) {
                    classLabel = cl.getName();
                    break;
                }
            }
        }
        String courseLabel = "";
        if (courseId != null && !courseId.isEmpty()) {
            for (Course c : myCourses) {
                if (c.getCourseId().equals(courseId)) {
                    courseLabel = c.getCourseName();
                    break;
                }
            }
        }
        String date = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        StringBuilder name = new StringBuilder("所带学生名单_").append(classLabel);
        if (!courseLabel.isEmpty()) {
            name.append('_').append(courseLabel);
        }
        if (kw != null && !kw.trim().isEmpty()) {
            name.append("_关键词筛选");
        }
        name.append('_').append(date).append(".xlsx");
        String displayName = sanitizeFileName(name.toString());
        String encoded = URLEncoder.encode(displayName, "UTF-8").replace("+", "%20");

        byte[] body = buildRosterWorkbook(students);

        response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
        response.setHeader("Content-Disposition",
                "attachment; filename=\"student-roster-" + date + ".xlsx\"; filename*=UTF-8''" + encoded);
        response.setHeader("Cache-Control", "no-cache");
        response.setContentLength(body.length);
        OutputStream out = response.getOutputStream();
        out.write(body);
        out.flush();
        out.close();

        LogUtil.record(me, Constants.LOG_EXPORT_ROSTER, "STUDENTS",
                "导出所带学生名单（" + classLabel + (courseLabel.isEmpty() ? "" : " / " + courseLabel)
                        + "，" + students.size() + " 人）", request);
    }

    /** 生成带表头样式、冻结首行、自动筛选与自适应列宽的学生名单工作簿 */
    private byte[] buildRosterWorkbook(List<TeacherStudent> students) throws IOException {
        String[] headers = {"序号", "学号", "姓名", "所属班级", "选修本人课程", "本人课程学分", "已选课程数", "总学分", "学分状态"};
        int[] widths = {7, 15, 11, 18, 46, 15, 12, 10, 10};
        int colCount = headers.length;

        Workbook wb = new XSSFWorkbook();
        try {
            Sheet sheet = wb.createSheet(sanitizeSheetName("所带学生名单"));
            sheet.getPrintSetup().setLandscape(true);
            sheet.getPrintSetup().setFitWidth((short) 1);
            sheet.getPrintSetup().setFitHeight((short) 0);
            sheet.setFitToPage(true);

            Font headerFont = wb.createFont();
            headerFont.setFontName("微软雅黑");
            headerFont.setFontHeightInPoints((short) 11);
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());

            CellStyle headerStyle = wb.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);
            headerStyle.setVerticalAlignment(VerticalAlignment.CENTER);
            headerStyle.setWrapText(true);
            applyThinBorders(headerStyle, IndexedColors.DARK_BLUE);

            Font bodyFont = wb.createFont();
            bodyFont.setFontName("微软雅黑");
            bodyFont.setFontHeightInPoints((short) 10);

            CellStyle bodyLeft = wb.createCellStyle();
            bodyLeft.setFont(bodyFont);
            bodyLeft.setVerticalAlignment(VerticalAlignment.CENTER);
            bodyLeft.setAlignment(HorizontalAlignment.LEFT);
            bodyLeft.setWrapText(true);
            applyThinBorders(bodyLeft, IndexedColors.GREY_25_PERCENT);

            CellStyle bodyCenter = wb.createCellStyle();
            bodyCenter.setFont(bodyFont);
            bodyCenter.setVerticalAlignment(VerticalAlignment.CENTER);
            bodyCenter.setAlignment(HorizontalAlignment.CENTER);
            applyThinBorders(bodyCenter, IndexedColors.GREY_25_PERCENT);

            CellStyle statusOk = wb.createCellStyle();
            statusOk.cloneStyleFrom(bodyCenter);
            Font okFont = wb.createFont();
            okFont.setFontName("微软雅黑");
            okFont.setFontHeightInPoints((short) 10);
            okFont.setBold(true);
            okFont.setColor(IndexedColors.GREEN.getIndex());
            statusOk.setFont(okFont);

            CellStyle statusWarn = wb.createCellStyle();
            statusWarn.cloneStyleFrom(bodyCenter);
            Font warnFont = wb.createFont();
            warnFont.setFontName("微软雅黑");
            warnFont.setFontHeightInPoints((short) 10);
            warnFont.setBold(true);
            warnFont.setColor(IndexedColors.RED.getIndex());
            statusWarn.setFont(warnFont);

            Row headerRow = sheet.createRow(0);
            headerRow.setHeightInPoints(26);
            for (int c = 0; c < colCount; c++) {
                Cell cell = headerRow.createCell(c);
                cell.setCellValue(headers[c]);
                cell.setCellStyle(headerStyle);
                sheet.setColumnWidth(c, widths[c] * 256 + 512);
            }

            for (int i = 0; i < students.size(); i++) {
                TeacherStudent s = students.get(i);
                Row row = sheet.createRow(i + 1);

                Cell c0 = row.createCell(0);
                c0.setCellValue(i + 1);
                c0.setCellStyle(bodyCenter);

                Cell c1 = row.createCell(1);
                c1.setCellValue(s.getUsername() == null ? "" : s.getUsername());
                c1.setCellStyle(bodyCenter);

                Cell c2 = row.createCell(2);
                c2.setCellValue(s.getRealname() == null ? "" : s.getRealname());
                c2.setCellStyle(bodyCenter);

                Cell c3 = row.createCell(3);
                c3.setCellValue(s.getClassName() == null || s.getClassName().isEmpty() ? "未分配班级" : s.getClassName());
                c3.setCellStyle(bodyCenter);

                StringBuilder courseText = new StringBuilder();
                for (int k = 0; k < s.getMyCourseList().size(); k++) {
                    Course c = s.getMyCourseList().get(k);
                    if (k > 0) {
                        courseText.append('\n');
                    }
                    courseText.append(c.getCourseName()).append('(').append(c.getCourseId()).append(')');
                }
                Cell c4 = row.createCell(4);
                c4.setCellValue(courseText.toString());
                c4.setCellStyle(bodyLeft);

                Cell c5 = row.createCell(5);
                c5.setCellValue(s.getMyCredits());
                c5.setCellStyle(bodyCenter);

                Cell c6 = row.createCell(6);
                c6.setCellValue(s.getTotalCourses());
                c6.setCellStyle(bodyCenter);

                Cell c7 = row.createCell(7);
                c7.setCellValue(s.getTotalCredits());
                c7.setCellStyle(bodyCenter);

                Cell c8 = row.createCell(8);
                c8.setCellValue(s.isWarning() ? "学分预警" : "达标");
                c8.setCellStyle(s.isWarning() ? statusWarn : statusOk);

                // 课程列可能多行，按行数估算行高避免内容被截断
                int lines = Math.max(1, countDisplayLines(courseText.toString(), 44));
                row.setHeightInPoints(Math.max(20f, lines * 16f + 4f));
            }

            // 冻结首行 + 自动筛选：导出全部班级时可在「所属班级」列直接筛选某个班级
            sheet.createFreezePane(0, 1);
            sheet.setAutoFilter(new CellRangeAddress(0, Math.max(0, students.size()), 0, colCount - 1));

            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            wb.write(bos);
            return bos.toByteArray();
        } finally {
            wb.close();
        }
    }

    private void applyThinBorders(CellStyle style, IndexedColors color) {
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);
        style.setTopBorderColor(color.getIndex());
        style.setBottomBorderColor(color.getIndex());
        style.setLeftBorderColor(color.getIndex());
        style.setRightBorderColor(color.getIndex());
    }

    /** 估算文本在指定列宽（约 displayWidth 个半角字符）下换行后的行数 */
    private int countDisplayLines(String text, int displayWidth) {
        if (text == null || text.isEmpty()) {
            return 1;
        }
        int lines = 1;
        int lineUnits = 0;
        for (String part : text.split("\n", -1)) {
            lineUnits = 0;
            for (int i = 0; i < part.length(); i++) {
                char ch = part.charAt(i);
                if (ch > 0x7F) {
                    lineUnits += 2;
                } else {
                    lineUnits += 1;
                }
            }
            lines += Math.max(0, (int) Math.ceil(lineUnits / (double) displayWidth) - 1);
        }
        return lines;
    }

    /** 清理 Windows 文件名中的非法字符，保留中文与下划线 */
    private String sanitizeFileName(String name) {
        String cleaned = name.replaceAll("[\\\\/:*?\"<>|\\r\\n\\t]", "_").replaceAll("\\s+", " ").trim();
        return cleaned.isEmpty() ? "所带学生名单.xlsx" : cleaned;
    }

    /** Excel 工作表名限制：不超过 31 字符且不含 []:*?/\ */
    private String sanitizeSheetName(String name) {
        String cleaned = name.replaceAll("[\\[\\]:*?/\\\\]", "_").trim();
        if (cleaned.length() > 31) {
            cleaned = cleaned.substring(0, 31);
        }
        return cleaned.isEmpty() ? "学生名单" : cleaned;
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

    /** 每页条数仅允许固定档位，避免任意参数导致超大查询 */
    private int parsePageSize(String raw) {
        try {
            int n = Integer.parseInt(raw);
            if (n == 8 || n == 16 || n == 24 || n == 32) {
                return n;
            }
        } catch (Exception ignored) {
        }
        return PAGE_SIZE;
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
