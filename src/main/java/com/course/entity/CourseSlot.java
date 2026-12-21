package com.course.entity;

/**
 * 学生课表网格中的一格内容：某门课在同一大节内的上课安排。
 * 同一门课在同一大节有多次课（如 10:15-11:00 与 11:00-12:00）时合并为一个格子条目，
 * 地点去重后拼接展示，避免课表里出现看起来重复的课程卡片。
 */
public class CourseSlot {

    private Course course;
    private CourseSchedule schedule;
    /** 合并后的地点展示文本（多次课同一教室只显示一次） */
    private String locationText;

    public CourseSlot() {
    }

    public CourseSlot(Course course, CourseSchedule schedule) {
        this.course = course;
        this.schedule = schedule;
        this.locationText = schedule == null || schedule.getLocation() == null ? "" : schedule.getLocation().trim();
    }

    public Course getCourse() {
        return course;
    }

    public void setCourse(Course course) {
        this.course = course;
    }

    public CourseSchedule getSchedule() {
        return schedule;
    }

    public void setSchedule(CourseSchedule schedule) {
        this.schedule = schedule;
    }

    /** 课表格子里展示的地点：同一格多次课在不同教室时去重后以「、」连接 */
    public String getLocationText() {
        if (locationText != null && !locationText.isEmpty()) {
            return locationText;
        }
        return schedule == null || schedule.getLocation() == null ? "" : schedule.getLocation().trim();
    }

    /** 合并同一门课在同一大节的另一次安排地点（去重） */
    public void appendLocation(String loc) {
        if (loc == null || loc.trim().isEmpty()) {
            return;
        }
        String v = loc.trim();
        String cur = getLocationText();
        if (cur.isEmpty()) {
            locationText = v;
            return;
        }
        String[] parts = cur.split("、");
        for (String p : parts) {
            if (v.equals(p)) {
                return;
            }
        }
        locationText = cur + "、" + v;
    }
}
