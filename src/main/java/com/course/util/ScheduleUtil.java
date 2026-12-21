package com.course.util;

import com.course.dao.CourseDao;
import com.course.entity.CourseSchedule;

import javax.servlet.http.HttpServletRequest;
import java.util.ArrayList;
import java.util.List;

/**
 * 课程上课安排（多次课）公共校验工具：
 * 解析表单/校验接口传参、按实际规则校验、检测教师与教室冲突。
 * 添加课程、编辑课程与前端即时冲突校验共用同一套规则，避免前后端口径不一致。
 */
public final class ScheduleUtil {

    private ScheduleUtil() {
    }

    /**
     * 从请求中解析同名多值参数：day / start / end / place（每次课一行，按顺序提交）。
     * 返回已规范化的安排列表（保持 seq 顺序）；参数缺失或无法解析时返回空列表。
     */
    public static List<CourseSchedule> parse(HttpServletRequest request) {
        String[] days = request.getParameterValues("day");
        String[] starts = request.getParameterValues("start");
        String[] ends = request.getParameterValues("end");
        String[] places = request.getParameterValues("place");
        List<CourseSchedule> list = new ArrayList<CourseSchedule>();
        if (days == null || starts == null || ends == null || places == null) {
            return list;
        }
        int n = Math.min(Math.min(days.length, starts.length), Math.min(ends.length, places.length));
        for (int i = 0; i < n; i++) {
            String dayStr = days[i] == null ? "" : days[i].trim();
            String start = TimeUtil.normalizeClock(starts[i]);
            String end = TimeUtil.normalizeClock(ends[i]);
            String place = places[i] == null ? "" : places[i].trim();
            // 整行为空的跳过（前端删除行后可能留下残留值）
            if (dayStr.isEmpty() && (starts[i] == null || starts[i].trim().isEmpty())
                    && (ends[i] == null || ends[i].trim().isEmpty()) && place.isEmpty()) {
                continue;
            }
            int day = -1;
            try {
                day = Integer.parseInt(dayStr);
            } catch (NumberFormatException ignored) {
            }
            CourseSchedule sc = new CourseSchedule(list.size() + 1, day,
                    start == null ? (starts[i] == null ? "" : starts[i].trim()) : start,
                    end == null ? (ends[i] == null ? "" : ends[i].trim()) : end,
                    place);
            list.add(sc);
        }
        return list;
    }

    /** 地点汇总：按次列出，重复教室只显示一次（如 教三-401、教三-402） */
    public static String locationSummary(List<CourseSchedule> list) {
        if (list == null || list.isEmpty()) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        List<String> seen = new ArrayList<String>();
        for (int i = 0; i < list.size(); i++) {
            String loc = list.get(i).getLocation();
            if (loc == null || loc.trim().isEmpty() || seen.contains(loc.trim())) {
                continue;
            }
            seen.add(loc.trim());
            if (sb.length() > 0) {
                sb.append("、");
            }
            sb.append(loc.trim());
        }
        return sb.toString();
    }

    /**
     * 业务规则校验（返回第一条错误提示；全部通过返回 null）：
     * 1. 每周 1~10 次；周一至周五；每天最多 2 次
     * 2. 时间为 HH:mm，08:00~21:30 之间；结束晚于开始；单次 30 分钟~5 小时
     * 3. 同一天各次时间不能重叠；每次地点必填且不超过 50 字
     */
    public static String validate(List<CourseSchedule> list) {
        if (list == null || list.isEmpty()) {
            return "请至少填写 1 次上课安排";
        }
        if (list.size() > TimeUtil.MAX_WEEKLY_SESSIONS) {
            return "每周最多安排 " + TimeUtil.MAX_WEEKLY_SESSIONS + " 次课（周一至周五每天最多 2 次）";
        }
        int[] dayCount = new int[6];
        for (int i = 0; i < list.size(); i++) {
            CourseSchedule sc = list.get(i);
            String p = "第 " + (i + 1) + " 次上课安排：";
            if (sc.getDayOfWeek() < 1 || sc.getDayOfWeek() > 5) {
                return p + "请选择星期（周一至周五）";
            }
            if (!TimeUtil.isValidClock(sc.getStartTime())) {
                return p + "开始时间格式应为 HH:mm，例如 08:05";
            }
            if (!TimeUtil.isValidClock(sc.getEndTime())) {
                return p + "结束时间格式应为 HH:mm，例如 09:50";
            }
            int start = TimeUtil.minuteOfDay(sc.getStartTime());
            int end = TimeUtil.minuteOfDay(sc.getEndTime());
            if (start < TimeUtil.DAY_START_MINUTES || end > TimeUtil.DAY_END_MINUTES) {
                return p + "上课时间需安排在 08:00~21:30 之间";
            }
            if (end <= start) {
                return p + "结束时间必须晚于开始时间";
            }
            int dur = end - start;
            if (dur < TimeUtil.MIN_DURATION_MINUTES) {
                return p + "单次课时不能少于 " + TimeUtil.MIN_DURATION_MINUTES + " 分钟";
            }
            if (dur > TimeUtil.MAX_DURATION_MINUTES) {
                return p + "单次课时不能超过 " + (TimeUtil.MAX_DURATION_MINUTES / 60) + " 小时";
            }
            if (sc.getLocation() == null || sc.getLocation().trim().isEmpty()) {
                return p + "请填写上课地点（如 教三-401）";
            }
            if (sc.getLocation().trim().length() > 50) {
                return p + "上课地点不能超过 50 个字";
            }
            dayCount[sc.getDayOfWeek()]++;
            if (dayCount[sc.getDayOfWeek()] > 2) {
                return "同一天最多安排 2 次课，请调整 " + sc.getDayText() + " 的安排";
            }
            // 同一天内时间段不能重叠
            for (int j = 0; j < i; j++) {
                CourseSchedule pre = list.get(j);
                if (TimeUtil.isOverlap(sc, pre)) {
                    return "第 " + (j + 1) + " 次与第 " + (i + 1) + " 次上课时间有重叠（"
                            + sc.getDayText() + "），请错开安排";
                }
            }
        }
        return null;
    }

    /**
     * 教师排课 + 教室占用冲突校验，返回给用户看的错误提示；无冲突返回 null。
     *
     * @param excludeCourseId 编辑课程时排除自身，新增时传空
     */
    public static String checkConflict(CourseDao courseDao, String teacher, List<CourseSchedule> list,
                                       String excludeCourseId) {
        CourseDao.ScheduleConflict tc = courseDao.findTeacherConflict(teacher, list, excludeCourseId);
        if (tc != null) {
            return "排课冲突：" + teacher + "在该时段已有《" + tc.getCourse().getCourseName()
                    + "》（" + tc.getTheirsText() + "），请调整上课时间";
        }
        CourseDao.ScheduleConflict rc = courseDao.findRoomConflict(list, excludeCourseId);
        if (rc != null) {
            return "教室占用冲突：" + rc.getTheirs().getLocation() + " 在 " + rc.getTheirs().getText()
                    + " 已被《" + rc.getCourse().getCourseName() + "》占用，请更换教室或调整上课时间";
        }
        return null;
    }

    /**
     * 事后冲突回查：编辑课程改时间后，检查已选学生是否因新课表与其他已选课程撞课。
     * 仅对已存在的课程（有 excludeCourseId）有意义，新增课程无人选课，直接跳过。
     * 返回提示文本，无冲突返回 null。
     */
    public static String checkStudentConflict(CourseDao courseDao, String excludeCourseId,
                                              List<CourseSchedule> list) {
        if (excludeCourseId == null || excludeCourseId.trim().isEmpty()) {
            return null;
        }
        return courseDao.findStudentConflictAfterEdit(excludeCourseId, list);
    }
}
