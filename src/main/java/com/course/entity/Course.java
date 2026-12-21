package com.course.entity;

import java.util.ArrayList;
import java.util.List;

/**
 * 课程实体 —— 对应数据库 course 表
 * time_1 / time_2 为两位编码：十位周几(1~5)，个位时段(1~5)
 */
public class Course {
    private String courseId;    // 课程编号（主键）
    private String courseName;  // 课程名称
    private String teacher;     // 授课教师
    private int point;          // 学分
    private String time1;       // 第一次上课时间编码
    private String time2;       // 第二次上课时间编码
    private String location;    // 上课地点
    private int limited;        // 限选人数
    private long orgId;         // 开课院系 / 组织（扩展表 course_org）
    private String orgName;     // 开课院系名称
    private List<CourseSchedule> schedules = new ArrayList<CourseSchedule>(); // 每周上课安排（1~10 次）

    // 以下为派生属性
    private int selectedCount;  // 已选人数
    private boolean chosen;     // 当前登录学生是否已选该课程
    private boolean conflict;   // 未选课程是否与已选课程时间冲突
    private String conflictWith;// 与哪些已选课程时间冲突（课程名，多个用顿号连接）
    private int colorIndex;     // 课表配色索引(1~5)，同一课程稳定一致

    public Course() {
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }

    public String getCourseName() {
        return courseName;
    }

    public void setCourseName(String courseName) {
        this.courseName = courseName;
    }

    public String getTeacher() {
        return teacher;
    }

    public void setTeacher(String teacher) {
        this.teacher = teacher;
    }

    public int getPoint() {
        return point;
    }

    public void setPoint(int point) {
        this.point = point;
    }

    public String getTime1() {
        return time1;
    }

    public void setTime1(String time1) {
        this.time1 = time1;
    }

    public String getTime2() {
        return time2;
    }

    public void setTime2(String time2) {
        this.time2 = time2;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public int getLimited() {
        return limited;
    }

    public void setLimited(int limited) {
        this.limited = limited;
    }

    public long getOrgId() {
        return orgId;
    }

    public void setOrgId(long orgId) {
        this.orgId = orgId;
    }

    public String getOrgName() {
        return orgName;
    }

    public void setOrgName(String orgName) {
        this.orgName = orgName;
    }

    public int getSelectedCount() {
        return selectedCount;
    }

    public void setSelectedCount(int selectedCount) {
        this.selectedCount = selectedCount;
    }

    /** 当前学生是否已选该课程 */
    public boolean isChosen() {
        return chosen;
    }

    public void setChosen(boolean chosen) {
        this.chosen = chosen;
    }

    /** 未选课程是否与已选课程时间冲突 */
    public boolean isConflict() {
        return conflict;
    }

    public void setConflict(boolean conflict) {
        this.conflict = conflict;
    }

    /** 与哪些已选课程时间冲突（供页面给出具体提示） */
    public String getConflictWith() {
        return conflictWith;
    }

    public void setConflictWith(String conflictWith) {
        this.conflictWith = conflictWith;
    }

    /** 选课率（百分比数值，保留两位小数，如 3.33）；名额为 0 时返回 0.00 */
    public String getSelectRateText() {
        if (limited <= 0) {
            return "0.00";
        }
        return String.format("%.2f", selectedCount * 100.0 / limited);
    }

    /** 是否已满员 */
    public boolean isFull() {
        return selectedCount >= limited;
    }

    /** 剩余名额 */
    public int getRemain() {
        return Math.max(0, limited - selectedCount);
    }

    /** 名额紧张：剩余不多于 3 个、尚未满员，且已选过半（快满才算紧张，0 人课不紧张） */
    public boolean isTight() {
        int remain = limited - selectedCount;
        if (remain <= 0 || remain > 3 || limited <= 0) {
            return false;
        }
        return selectedCount * 2 >= limited;   // 已选达到名额一半以上
    }

    /** 上课安排列表（每次课：星期、起止时间、地点）；旧数据由 DAO 兜底生成 */
    public List<CourseSchedule> getSchedules() {
        return schedules;
    }

    public void setSchedules(List<CourseSchedule> schedules) {
        this.schedules = schedules == null ? new ArrayList<CourseSchedule>() : schedules;
    }

    /** 全部上课时间的完整描述，供列表/导出展示；多次课用 " / " 分隔 */
    public String getTimeText() {
        if (schedules != null && !schedules.isEmpty()) {
            return com.course.util.TimeUtil.formatSchedules(schedules);
        }
        return com.course.util.TimeUtil.formatBoth(time1, time2);
    }

    /** 上课地点汇总：多次课按次列出，重复教室只显示一次（如 教三-401、教三-402） */
    public String getLocationText() {
        if (schedules != null && !schedules.isEmpty()) {
            StringBuilder sb = new StringBuilder();
            List<String> seen = new ArrayList<String>();
            for (int i = 0; i < schedules.size(); i++) {
                String loc = schedules.get(i).getLocation();
                if (loc == null || loc.trim().isEmpty() || seen.contains(loc.trim())) {
                    continue;
                }
                seen.add(loc.trim());
                if (sb.length() > 0) {
                    sb.append("、");
                }
                sb.append(loc.trim());
            }
            return sb.length() == 0 ? (location == null ? "" : location) : sb.toString();
        }
        return location == null ? "" : location;
    }

    /** 每周上课次数（自定义 1~10 次） */
    public int getScheduleCount() {
        if (schedules != null && !schedules.isEmpty()) {
            return schedules.size();
        }
        return 2;
    }

    /** 每周折算课时数（每次按 45 分钟 1 节四舍五入，至少 1 节），供概览/统计使用 */
    public int getWeekPeriods() {
        if (schedules != null && !schedules.isEmpty()) {
            int total = 0;
            for (int i = 0; i < schedules.size(); i++) {
                CourseSchedule sc = schedules.get(i);
                total += com.course.util.TimeUtil.periodCount(sc.getStartTime(), sc.getEndTime());
            }
            return total;
        }
        return 4;
    }

    /** 第一次上课时间的中文描述，例如 "周一 08:05-09:50"（兼容旧页面） */
    public String getTime1Text() {
        return com.course.util.TimeUtil.format(time1);
    }

    /** 第二次上课时间的中文描述，例如 "周四 15:45-17:30"（兼容旧页面） */
    public String getTime2Text() {
        return com.course.util.TimeUtil.format(time2);
    }

    /** 上课的星期数字（1~5）拼接（同一天多次课只保留一个数字），供前端按星期筛选；无有效编码时返回空串 */
    public String getWeekdays() {
        boolean[] hasDay = new boolean[6];
        if (schedules != null && !schedules.isEmpty()) {
            for (int i = 0; i < schedules.size(); i++) {
                int d = schedules.get(i).getDayOfWeek();
                if (d >= 1 && d <= 5) {
                    hasDay[d] = true;
                }
            }
        } else {
            if (time1 != null && time1.length() == 2) {
                int d = Character.getNumericValue(time1.charAt(0));
                if (d >= 1 && d <= 5) { hasDay[d] = true; }
            }
            if (time2 != null && time2.length() == 2) {
                int d = Character.getNumericValue(time2.charAt(0));
                if (d >= 1 && d <= 5) { hasDay[d] = true; }
            }
        }
        StringBuilder sb = new StringBuilder();
        for (int d = 1; d <= 5; d++) {
            if (hasDay[d]) {
                sb.append(d);
            }
        }
        return sb.toString();
    }

    /** 课表配色索引(1~5)，由 Servlet 按课程稳定分配 */
    public int getColorIndex() {
        return colorIndex;
    }

    public void setColorIndex(int colorIndex) {
        this.colorIndex = colorIndex;
    }

    @Override
    public String toString() {
        return "Course{" +
                "courseId='" + courseId + '\'' +
                ", courseName='" + courseName + '\'' +
                ", teacher='" + teacher + '\'' +
                ", point=" + point +
                '}';
    }
}
