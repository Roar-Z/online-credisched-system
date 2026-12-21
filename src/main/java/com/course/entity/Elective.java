package com.course.entity;

/**
 * 选课实体 —— 对应数据库 elective 表（username + course_id 联合主键）
 */
public class Elective {
    private String username;   // 选课学生用户名
    private String courseId;   // 课程编号

    public Elective() {
    }

    public Elective(String username, String courseId) {
        this.username = username;
        this.courseId = courseId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getCourseId() {
        return courseId;
    }

    public void setCourseId(String courseId) {
        this.courseId = courseId;
    }
}
