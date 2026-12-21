package com.course.entity;

/**
 * 课程单次上课安排（对应 course_schedule 表）
 * 一门课每周可安排 1~10 次，每次有独立的星期、起止时间与上课地点（可以是不同教室）。
 */
public class CourseSchedule {

    private int seq;          // 第几次课（从 1 开始，仅用于显示顺序）
    private int dayOfWeek;    // 星期：1=周一 ... 5=周五
    private String startTime; // 开始时间 HH:mm
    private String endTime;   // 结束时间 HH:mm
    private String location;  // 本次上课地点

    public CourseSchedule() {
    }

    public CourseSchedule(int seq, int dayOfWeek, String startTime, String endTime, String location) {
        this.seq = seq;
        this.dayOfWeek = dayOfWeek;
        this.startTime = startTime;
        this.endTime = endTime;
        this.location = location;
    }

    public int getSeq() {
        return seq;
    }

    public void setSeq(int seq) {
        this.seq = seq;
    }

    public int getDayOfWeek() {
        return dayOfWeek;
    }

    public void setDayOfWeek(int dayOfWeek) {
        this.dayOfWeek = dayOfWeek;
    }

    public String getStartTime() {
        return startTime;
    }

    public void setStartTime(String startTime) {
        this.startTime = startTime;
    }

    public String getEndTime() {
        return endTime;
    }

    public void setEndTime(String endTime) {
        this.endTime = endTime;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    /** 星期中文，例如 "周一" */
    public String getDayText() {
        return com.course.util.TimeUtil.dayText(dayOfWeek);
    }

    /** 起止时间，例如 "08:05-09:50" */
    public String getTimeRange() {
        return (startTime == null ? "" : startTime) + "-" + (endTime == null ? "" : endTime);
    }

    /** 完整时间描述，例如 "周一 08:05-09:50" */
    public String getText() {
        return getDayText() + " " + getTimeRange();
    }

    /** 时间 + 地点，例如 "周一 08:05-09:50 · 教三-401" */
    public String getFullText() {
        return getText() + (location == null || location.trim().isEmpty() ? "" : " · " + location);
    }
}
