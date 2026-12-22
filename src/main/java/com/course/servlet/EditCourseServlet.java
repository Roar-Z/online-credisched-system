package com.course.servlet;

import com.course.dao.CourseDao;
import com.course.dao.NoticeDao;
import com.course.dao.UserDao;
import com.course.entity.Course;
import com.course.entity.CourseSchedule;
import com.course.entity.User;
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
import java.util.ArrayList;
import java.util.List;

/**
 * 编辑课程 Servlet（管理员可编辑任意课程的全部字段；教师只能编辑本人承担的课程）
 * GET  → 回显课程信息（含全部上课安排）到编辑表单页
 * POST → 校验非空、学分/名额、上课安排（1~10 次、自定义起止时间与地点）、排课与教室冲突（排除自身）、
 *        编号唯一后事务更新
 * 编号变更时事务内同步更新 elective 中的课程编号与 course_schedule，已选记录不丢失。
 */
@WebServlet(urlPatterns = "/teacher/edit", name = "EditCourseServlet")
public class EditCourseServlet extends HttpServlet {

    private final CourseDao courseDao = new CourseDao();
    private final UserDao userDao = new UserDao();
    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        String courseId = trim(request.getParameter("courseId"));
        Course course = courseId.isEmpty() ? null : courseDao.findById(courseId);
        if (course == null) {
            back(request, response, "课程不存在或已被删除，无法编辑");
            return;
        }
        if (!canEdit(me, course)) {
            back(request, response, "只能编辑本人承担的课程，无权操作《" + course.getCourseName() + "》");
            return;
        }

        request.setAttribute("course", course);
        com.course.dao.OrgDao orgDao = new com.course.dao.OrgDao();
        request.setAttribute("orgs", orgDao.findMajors());
        request.setAttribute("colleges", orgDao.findColleges());
        request.setAttribute("courseOrgId", courseDao.findOrgId(courseId));
        // 教室候选（datalist 提示，仍允许自由输入）
        request.setAttribute("rooms", courseDao.findAllRooms());
        // 上课安排（1~10 次）供编辑表单逐行回显
        request.setAttribute("schedules", course.getSchedules());
        if (me != null && me.isAdmin()) {
            // 管理员编辑课程时从系统内教师账号中选择授课教师，避免录入不存在的姓名
            request.setAttribute("teachers", userDao.findTeacherNames());
        }
        request.getRequestDispatcher("/editCourse.jsp").forward(request, response);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        request.setCharacterEncoding("UTF-8");
        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null || !Constants.isStaff(me.getRole())) {
            back(request, response, "当前账号无权编辑课程");
            return;
        }

        String oldCourseId = trim(request.getParameter("oldCourseId"));
        Course old = oldCourseId.isEmpty() ? null : courseDao.findById(oldCourseId);
        if (old == null) {
            back(request, response, "课程不存在或已被删除，无法编辑");
            return;
        }
        // 权限校验：管理员可编辑任意课程；教师只能编辑本人承担的课程（按真实姓名归属）
        if (!canEdit(me, old)) {
            back(request, response, "只能编辑本人承担的课程，无权操作《" + old.getCourseName() + "》");
            return;
        }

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
                back(request, response, "开课专业只能选择专业，请重新选择");
                return;
            }
        }

        // 教师端的授课教师以登录人为准，不允许把课程转给他人；管理员可重新指派任意教师
        if (!me.isAdmin()) {
            teacher = me.getRealname();
        } else if (!userDao.existsTeacherName(teacher)) {
            back(request, response, "授课教师「" + teacher + "」不是系统内的教师账号，请重新选择");
            return;
        }

        // 1. 非空验证
        if (courseId.isEmpty() || courseName.isEmpty() || teacher.isEmpty()
                || pointStr.isEmpty() || limitedStr.isEmpty()) {
            back(request, response, "所有字段均为必填，请完整填写");
            return;
        }
        // 课程编号格式：2 位字母 + 4 位数字（规范化后为大写），例如 CS0007
        if (!courseId.matches("[A-Z]{2}\\d{4}")) {
            back(request, response, "课程编号需为 2 位字母 + 4 位数字（不区分大小写），例如 CS0007");
            return;
        }

        int point, limited;
        try {
            point = Integer.parseInt(pointStr);
            limited = Integer.parseInt(limitedStr);
            if (point <= 0 || limited <= 0) {
                back(request, response, "学分和限选人数必须为正整数");
                return;
            }
        } catch (NumberFormatException e) {
            back(request, response, "学分和限选人数必须为数字");
            return;
        }

        // 2. 上课安排解析与规则校验（1~10 次、每天最多 2 次、单次 30 分钟~5 小时、08:00~21:30、时间不重叠）
        List<CourseSchedule> schedules = ScheduleUtil.parse(request);
        String scheduleErr = ScheduleUtil.validate(schedules);
        if (scheduleErr != null) {
            back(request, response, scheduleErr);
            return;
        }

        // 3. 教师排课冲突（排除正在编辑的课程自身）+ 教室占用冲突
        String conflict = ScheduleUtil.checkConflict(courseDao, teacher, schedules, oldCourseId);
        if (conflict != null) {
            back(request, response, conflict);
            return;
        }

        // 3.5 事后冲突回查：上课安排有变化时，检查已选学生是否会因新课表与其他已选课程撞课
        String oldSchedText = safe(old.getTimeText());
        String newSchedText = TimeUtil.formatSchedules(schedules);
        if (!oldSchedText.equals(newSchedText)) {
            String studentConflict = courseDao.findStudentConflictAfterEdit(oldCourseId, schedules);
            if (studentConflict != null) {
                back(request, response, studentConflict + "，请调整安排或先让相关学生退课");
                return;
            }
        }

        // 4. 课程编号唯一性校验（修改了编号时才需要检查）
        if (!oldCourseId.equals(courseId) && courseDao.findById(courseId) != null) {
            back(request, response, "课程编号已存在，请更换后重试");
            return;
        }

        // 5. 与修改前逐项对比，没有变化就不写库
        List<String> changes = new ArrayList<String>();
        if (!oldCourseId.equals(courseId)) {
            changes.add("编号 " + oldCourseId + " → " + courseId);
        }
        if (!safe(old.getCourseName()).equals(courseName)) {
            changes.add("名称 " + safe(old.getCourseName()) + " → " + courseName);
        }
        if (!safe(old.getTeacher()).equals(teacher)) {
            changes.add("教师 " + safe(old.getTeacher()) + " → " + teacher);
        }
        if (old.getPoint() != point) {
            changes.add("学分 " + old.getPoint() + " → " + point);
        }
        String oldTime = old.getTimeText();
        String newTime = TimeUtil.formatSchedules(schedules);
        if (!oldTime.equals(newTime)) {
            changes.add("上课安排 " + oldTime + " → " + newTime);
        }
        String oldLoc = old.getLocationText();
        String newLoc = ScheduleUtil.locationSummary(schedules);
        if (!safe(oldLoc).equals(newLoc)) {
            changes.add("地点 " + safe(oldLoc) + " → " + newLoc);
        }
        if (old.getLimited() != limited) {
            changes.add("名额 " + old.getLimited() + " → " + limited);
        }
        if (changes.isEmpty()) {
            back(request, response, "未检测到修改内容");
            return;
        }

        Course course = new Course();
        course.setCourseId(courseId);
        course.setCourseName(courseName);
        course.setTeacher(teacher);
        course.setPoint(point);
        course.setSchedules(schedules);
        course.setLimited(limited);
        if (orgId <= 0) {
            orgId = courseDao.findOrgId(oldCourseId);
        }
        course.setOrgId(orgId);

        if (courseDao.updateCourse(course, oldCourseId)) {
            String detail = "编辑课程《" + courseName + "》：" + join(changes);
            if (detail.length() > 240) {
                detail = detail.substring(0, 240) + "…";
            }
            LogUtil.record(me, Constants.LOG_UPDATE_COURSE, courseId, detail, request);

            // 自动通知：课程信息变更后，精确推送给已选该课的学生（排除操作者本人）。
            // 系统通知只进学生「收到的通知」，不进公告管理与「我发布的」。
            int notified = 0;
            List<String> recipients = courseDao.findEnrolledUsernames(courseId);
            recipients.remove(me.getUsername());
            if (!recipients.isEmpty()) {
                String content = "你已选的课程《" + courseName + "》信息发生变更：" + join(changes)
                        + "。请登录系统查看最新课程安排，如有疑问请联系任课教师或管理员。";
                notified = noticeDao.addSystemNotice("课程信息变更通知", content, me, recipients);
            }
            back(request, response, "课程《" + courseName + "》已更新"
                    + (notified > 0 ? "，已通知 " + notified + " 名已选学生" : ""));
        } else {
            back(request, response, "课程保存失败，数据库异常请重试");
        }
    }

    /** 管理员可编辑任意课程；教师只能编辑本人承担的课程 */
    private boolean canEdit(User me, Course course) {
        if (me == null) {
            return false;
        }
        if (me.isAdmin()) {
            return true;
        }
        String myName = me.getRealname() == null ? "" : me.getRealname();
        return myName.equals(trim(course.getTeacher()));
    }

    private String join(List<String> parts) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < parts.size(); i++) {
            if (i > 0) {
                sb.append("；");
            }
            sb.append(parts.get(i));
        }
        return sb.toString();
    }

    private void back(HttpServletRequest request, HttpServletResponse response, String msg)
            throws IOException {
        request.getSession().setAttribute(Constants.MSG, msg);
        response.sendRedirect(request.getContextPath() + "/teacher/courses");
    }

    private String safe(String s) {
        return s == null ? "" : s;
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
