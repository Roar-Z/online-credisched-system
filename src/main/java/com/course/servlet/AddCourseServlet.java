package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.UserDao;
import com.course.entity.Course;
import com.course.entity.CourseSchedule;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;
import com.course.util.LogUtil;
import com.course.util.ScheduleUtil;
import com.course.util.TimeUtil;

import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.List;

/**
 * 教师/管理员添加课程 Servlet（文档：addCourse 页面，教师端与管理员端共用）
 * GET  → 跳转添加课程表单页；action=checkConflict 时返回冲突 JSON
 * POST → 校验非空、上课安排（1~10 次，自定义起止时间与地点）、排课冲突、教室占用、编号唯一，
 *        写入数据库后返回课程列表
 * 权限边界：教师只能为本人开课（授课教师强制为登录人姓名）；管理员可代任意在职教师录入。
 *
 * 排课冲突检测融合在"添加课程"的输入校验里，包含两类：
 * 1. 同一教师不能在同一天同一时间有两门课（按时间段重叠判断）；
 * 2. 同一教室不能在同一天同一时间排两门课（每次课地点可不同）。
 * 前端填写教师、上课时间与地点后即时提示，提交时服务端再做一次强校验。
 */
@WebServlet(urlPatterns = "/teacher/add", name = "AddCourseServlet")
public class AddCourseServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();
    private final UserDao userDao = new UserDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 输入时即时校验：复用同一个 Servlet，不新增独立页面或接口路径
        if ("checkConflict".equals(trim(request.getParameter("action")))) {
            checkConflict(request, response);
            return;
        }
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me != null && me.isAdmin()) {
            // 管理员添加课程时从系统内教师账号中选择授课教师，避免录入不存在的姓名
            request.setAttribute("teachers", userDao.findTeacherNames());
        }
        com.course.dao.OrgDao orgDao = new com.course.dao.OrgDao();
        request.setAttribute("orgs", orgDao.findMajors());
        request.setAttribute("colleges", orgDao.findColleges());
        request.setAttribute("myOrgId", me == null ? 0 : orgDao.findMajorId(me.getOrgId()));
        request.setAttribute("rooms", courseDao.findAllRooms());
        request.getRequestDispatcher("/addCourse.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        // 开课专业「下拉即建」：在添加课程时自定义专业名称 + 选择上级院系，AJAX 建专业后回显 id
        if ("createMajor".equals(trim(request.getParameter("action")))) {
            createMajor(request, response);
            return;
        }
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        // 课程编号统一规范化（去符号、全角转半角、转大写），保证不区分大小写
        String courseId = Constants.normalizeCourseId(request.getParameter("courseId"));
        String courseName = trim(request.getParameter("courseName"));
        String teacher = trim(request.getParameter("teacher"));
        String pointStr = trim(request.getParameter("point"));
        String limitedStr = trim(request.getParameter("limited"));
        long orgId = parseOrgId(request.getParameter("orgId"));

        // 课程归属专业（专业归属院系）：开课单位只能选专业，不能挂到院系或班级上
        if (orgId > 0) {
            com.course.entity.OrgUnit chosenOrg = new com.course.dao.OrgDao().findById(orgId);
            if (chosenOrg == null || !"2".equals(chosenOrg.getType())) {
                backWithError(request, response, "开课专业只能选择专业，请重新选择");
                return;
            }
        }

        // 0. 角色数据边界：教师只能为本人开课；管理员可选择任意在职教师
        if (me != null && Constants.ROLE_TEACHER.equals(me.getRole())) {
            teacher = me.getRealname();
        } else if (me == null || !me.isAdmin()) {
            backWithError(request, response, "当前账号无权添加课程");
            return;
        }

        // 1. 非空验证
        if (courseId.isEmpty() || courseName.isEmpty() || teacher.isEmpty()
                || pointStr.isEmpty() || limitedStr.isEmpty()) {
            backWithError(request, response, "所有字段均为必填，请完整填写");
            return;
        }

        // 课程编号格式：2 位字母 + 4 位数字（规范化后为大写），例如 CS0007
        if (!courseId.matches("[A-Z]{2}\\d{4}")) {
            backWithError(request, response, "课程编号需为 2 位字母 + 4 位数字（不区分大小写），例如 CS0007");
            return;
        }

        // 管理员录入的授课教师必须是系统内已开通的教师账号
        if (me.isAdmin() && !userDao.existsTeacherName(teacher)) {
            backWithError(request, response, "授课教师「" + teacher + "」不是系统内的教师账号，请重新选择");
            return;
        }

        int point, limited;
        try {
            point = Integer.parseInt(pointStr);
            limited = Integer.parseInt(limitedStr);
            if (point <= 0 || limited <= 0) {
                backWithError(request, response, "学分和限选人数必须为正整数");
                return;
            }
        } catch (NumberFormatException e) {
            backWithError(request, response, "学分和限选人数必须为数字");
            return;
        }

        // 2. 上课安排解析与业务规则校验（1~10 次、每天最多 2 次、30 分钟~5 小时、08:00~21:30、时间不重叠）
        List<CourseSchedule> schedules = ScheduleUtil.parse(request);
        String scheduleErr = ScheduleUtil.validate(schedules);
        if (scheduleErr != null) {
            backWithError(request, response, scheduleErr);
            return;
        }

        // 3. 教师排课冲突与教室占用冲突校验（按时间段重叠判断）
        String conflict = ScheduleUtil.checkConflict(courseDao, teacher, schedules, "");
        if (conflict != null) {
            backWithError(request, response, conflict);
            return;
        }

        // 4. 课程编号唯一性校验
        if (courseDao.findById(courseId) != null) {
            backWithError(request, response, "课程编号已存在，请更换后重试");
            return;
        }

        // 5. 写入数据库
        Course course = new Course();
        course.setCourseId(courseId);
        course.setCourseName(courseName);
        course.setTeacher(teacher);
        course.setPoint(point);
        course.setSchedules(schedules);
        course.setLimited(limited);
        if (orgId <= 0 && me != null) {
            orgId = new com.course.dao.OrgDao().findMajorId(me.getOrgId());
        }
        if (orgId <= 0) {
            backWithError(request, response, "请选择开课专业，课程需要归入具体专业");
            return;
        }
        course.setOrgId(orgId);

        if (courseDao.addCourse(course)) {
            // 敏感操作留痕：新增课程写入 operation_log
            LogUtil.record(me, Constants.LOG_ADD_COURSE, courseId,
                    "新增课程《" + courseName + "》，限选 " + limited + " 人，每周 " + schedules.size()
                            + " 次课（" + TimeUtil.formatSchedules(schedules) + "）", request);

            request.getSession().setAttribute(Constants.MSG, "课程添加成功");
            response.sendRedirect(request.getContextPath() + "/teacher/courses");
        } else {
            backWithError(request, response, "课程添加失败，数据库异常请重试");
        }
    }

    /**
     * 开课专业「下拉即建」：教师/管理员在添加课程时可自定义专业名称并选择上级院系，
     * 新建的专业（org_unit type=2）随即作为开课专业候选。仅接收 AJAX，返回极简 JSON。
     * 权限边界：教师与管理员均可建（开课场景）；上级必须是已存在的院系（type=1）。
     */
    private void createMajor(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
            return;
        }
        if (!Constants.isStaff(me.getRole())) {
            ApiUtil.write(response, ApiUtil.FORBIDDEN, "当前账号无权创建专业", null);
            return;
        }
        String name = trim(request.getParameter("majorName"));
        long collegeId = parseOrgId(request.getParameter("collegeId"));
        if (name.isEmpty() || name.length() > 40) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "专业名称必填且不超过 40 个字", null);
            return;
        }
        com.course.dao.OrgDao orgDao = new com.course.dao.OrgDao();
        com.course.entity.OrgUnit college = orgDao.findById(collegeId);
        if (college == null || !"1".equals(college.getType())) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "请选择有效的上级院系", null);
            return;
        }
        // 同一院系下已有同名专业时直接复用，不重复创建
        long dupId = orgDao.findDuplicateId(name, "2", collegeId, 0);
        if (dupId > 0) {
            ApiUtil.write(response, ApiUtil.SUCCESS, "该院系下已有同名专业，已直接选用",
                    "{\"existed\":true,\"id\":" + dupId + ",\"name\":\"" + ApiUtil.escape(name)
                            + "\",\"collegeId\":" + collegeId + ",\"collegeName\":\""
                            + ApiUtil.escape(college.getName()) + "\"}");
            return;
        }
        long newId = orgDao.addReturnId(name, "2", collegeId);
        if (newId <= 0) {
            ApiUtil.write(response, ApiUtil.SERVER_ERROR, "新建专业失败，请稍后重试", null);
            return;
        }
        LogUtil.record(me, Constants.LOG_ADD_ORG, name,
                "添加课程时新建专业「" + name + "」（隶属" + college.getName() + "）", request);
        ApiUtil.write(response, ApiUtil.SUCCESS, "专业已创建并选用",
                "{\"existed\":false,\"id\":" + newId + ",\"name\":\"" + ApiUtil.escape(name)
                        + "\",\"collegeId\":" + collegeId + ",\"collegeName\":\""
                        + ApiUtil.escape(college.getName()) + "\"}");
    }

    /**
     * 输入时校验：检查教师排课冲突 + 教室占用冲突（多次课，按时间段重叠）。
     * 参数：flag=action=checkConflict、teacher、day/start/end/place（同名多值）、excludeId（编辑时传）。
     * 只做读取，不新增独立模块；返回统一 JSON：
     * code=200 时 data 为 {ready, conflict, message}；参数不完整时 code=400 并带提示文案。
     */
    private void checkConflict(HttpServletRequest request, HttpServletResponse response)
            throws IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
            return;
        }
        String teacher = trim(request.getParameter("teacher"));
        if (Constants.ROLE_TEACHER.equals(me.getRole())) {
            // 教师端的授课教师以登录人为准，忽略前端传参，避免越权检测他人排课
            teacher = me.getRealname();
        } else if (teacher.isEmpty()) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "请选择授课教师后再校验", null);
            return;
        } else if (!userDao.existsTeacherName(teacher)) {
            // 管理员端也只允许查询系统内在职教师，避免用任意姓名探测排课数据
            ApiUtil.write(response, ApiUtil.BAD_REQUEST,
                    "授课教师「" + teacher + "」不是系统内的教师账号，请重新选择", null);
            return;
        }
        // 编辑课程时传入 excludeId：排除正在编辑的课程本身，避免与自己冲突
        String excludeId = trim(request.getParameter("excludeId"));

        List<CourseSchedule> schedules = ScheduleUtil.parse(request);
        if (schedules.isEmpty() || ScheduleUtil.validate(schedules) != null) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "请填写完整的上课安排（星期、起止时间与地点）后再校验",
                    "{\"ready\":false,\"conflict\":false}");
            return;
        }

        String conflict = ScheduleUtil.checkConflict(courseDao, teacher, schedules, excludeId);
        // 事后冲突回查：编辑已有课程时，同时校验新课表是否让学生与其他已选课程撞课
        if (conflict == null && !excludeId.isEmpty()) {
            conflict = ScheduleUtil.checkStudentConflict(courseDao, excludeId, schedules);
        }
        if (conflict != null) {
            ApiUtil.write(response, ApiUtil.SUCCESS, "检查完成",
                    "{\"ready\":true,\"conflict\":true,\"message\":\"" + ApiUtil.escape(conflict) + "\"}");
            return;
        }
        ApiUtil.write(response, ApiUtil.SUCCESS, "检查完成",
                "{\"ready\":true,\"conflict\":false,\"message\":\"排课与教室均可用\"}");
    }

    private void backWithError(HttpServletRequest request, HttpServletResponse response, String msg)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        response.sendRedirect(request.getContextPath() + "/teacher/add");
    }

    private long parseOrgId(String raw) {
        try {
            return Long.parseLong(raw == null ? "0" : raw.trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
