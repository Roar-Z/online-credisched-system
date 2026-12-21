package com.course.util;

import com.course.dao.CourseDao;
import com.course.dao.ElectiveDao;
import com.course.entity.Course;

import java.util.List;

/**
 * 选课/退选异步响应的数据拼装工具。
 * <p>
 * AJAX 提交后不整页刷新，前端只更新数字与课程行状态，
 * 因此这里一次性输出全部课程的最新状态，供前端按课程编号局部重绘。
 */
public final class AjaxUtil {

    private AjaxUtil() {
    }

    /**
     * 输出 JSON 片段：myCount / myCredits / rows[]。
     * rows 中每门课带 chosen、conflict、sel、limit、full 五个状态字段。
     */
    public static String courseStateJson(String username) {
        CourseDao courseDao = new CourseDao();
        ElectiveDao electiveDao = new ElectiveDao();

        List<Course> all = courseDao.findAllForStudent(username);
        List<Course> mine = electiveDao.findMyCourses(username);

        // 与选课页同样的冲突判断：未选课程与任一已选课程时间段重合即为冲突
        // 同时记录冲突课程名，供页面给出具体提示（与选课页逻辑一致）
        for (Course c : all) {
            if (c.isChosen()) {
                continue;
            }
            StringBuilder conflictNames = new StringBuilder();
            for (Course m : mine) {
                if (TimeUtil.isConflict(c.getSchedules(), m.getSchedules())) {
                    c.setConflict(true);
                    if (conflictNames.length() > 0) {
                        conflictNames.append("、");
                    }
                    conflictNames.append(m.getCourseName());
                }
            }
            if (conflictNames.length() > 0) {
                c.setConflictWith(conflictNames.toString());
            }
        }

        StringBuilder sb = new StringBuilder(512);
        sb.append("\"myCount\":").append(mine.size())
          .append(",\"myCredits\":").append(electiveDao.sumCredits(username))
          .append(",\"rows\":[");
        boolean first = true;
        for (Course c : all) {
            if (!first) {
                sb.append(',');
            }
            first = false;
            sb.append("{\"id\":\"").append(escape(c.getCourseId())).append('"')
              .append(",\"chosen\":").append(c.isChosen())
              .append(",\"conflict\":").append(c.isConflict())
              .append(",\"conflictWith\":\"").append(escape(c.getConflictWith())).append('"')
              .append(",\"sel\":").append(c.getSelectedCount())
              .append(",\"limit\":").append(c.getLimited())
              .append(",\"full\":").append(c.isFull())
              .append(",\"tight\":").append(c.isTight())
              .append('}');
        }
        sb.append(']');
        return sb.toString();
    }

    /** JSON 字符串转义：课程名可能含引号或反斜杠，避免破坏 JSON 结构 */
    private static String escape(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("\n", "\\n").replace("\r", "\\r").replace("\t", "\\t")
                .replace("<", "\\u003c").replace(">", "\\u003e");
    }

    /** 判断是否为 AJAX 请求（前端 fetch 带 X-Requested-With 头） */
    public static boolean isAjax(javax.servlet.http.HttpServletRequest request) {
        return "XMLHttpRequest".equals(request.getHeader("X-Requested-With"));
    }
}
