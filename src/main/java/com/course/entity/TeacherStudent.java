package com.course.entity;

import java.util.ArrayList;
import java.util.List;

/**
 * 教师端「学生管理」行数据：仅代表选修了当前教师课程的学生。
 * 班级、总学分等均由查询实时聚合，不落库。
 */
public class TeacherStudent {

    private String username;
    private String realname;
    /** 所属班级名称（多个班级以顿号连接） */
    private String className;
    /** 所属班级组织 ID（逗号分隔，用于拼装院系 / 专业 / 班级路径） */
    private String classIds;
    /** 院系 / 专业 / 班级完整路径（Servlet 计算） */
    private String classPath;
    /** 已选课程门数（全部课程） */
    private int totalCourses;
    /** 已选总学分（全部课程） */
    private int totalCredits;
    /** 选修本人课程门数 */
    private int myCourses;
    /** 选修本人课程学分合计 */
    private int myCredits;
    /** 总学分是否低于培养要求 */
    private boolean warning;
    /** 本人课程明细 */
    private List<Course> myCourseList = new ArrayList<Course>();

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getRealname() {
        return realname;
    }

    public void setRealname(String realname) {
        this.realname = realname;
    }

    public String getClassName() {
        return className;
    }

    public void setClassName(String className) {
        this.className = className;
    }

    public String getClassIds() {
        return classIds;
    }

    public void setClassIds(String classIds) {
        this.classIds = classIds;
    }

    public String getClassPath() {
        return classPath;
    }

    public void setClassPath(String classPath) {
        this.classPath = classPath;
    }

    public int getTotalCourses() {
        return totalCourses;
    }

    public void setTotalCourses(int totalCourses) {
        this.totalCourses = totalCourses;
    }

    public int getTotalCredits() {
        return totalCredits;
    }

    public void setTotalCredits(int totalCredits) {
        this.totalCredits = totalCredits;
    }

    public int getMyCourses() {
        return myCourses;
    }

    public void setMyCourses(int myCourses) {
        this.myCourses = myCourses;
    }

    public int getMyCredits() {
        return myCredits;
    }

    public void setMyCredits(int myCredits) {
        this.myCredits = myCredits;
    }

    public boolean isWarning() {
        return warning;
    }

    public void setWarning(boolean warning) {
        this.warning = warning;
    }

    public List<Course> getMyCourseList() {
        return myCourseList;
    }

    public void setMyCourseList(List<Course> myCourseList) {
        this.myCourseList = myCourseList;
    }
}
