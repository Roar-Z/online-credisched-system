package com.course.entity;

/**
 * 系统设置实体 —— 对应 system_setting 单行配置表
 * 控制选课开关、学期起止日期、学分上下限与每学期选课门数上限。
 */
public class SystemSetting {
    private boolean electiveOpen;
    private String termStart;
    private String termEnd;
    private int minCredits;
    private int maxCredits;
    private int maxCourses;
    private String updatedBy;
    private String updateTime;

    public boolean isElectiveOpen() {
        return electiveOpen;
    }

    public void setElectiveOpen(boolean electiveOpen) {
        this.electiveOpen = electiveOpen;
    }

    public String getTermStart() {
        return termStart;
    }

    public void setTermStart(String termStart) {
        this.termStart = termStart;
    }

    public String getTermEnd() {
        return termEnd;
    }

    public void setTermEnd(String termEnd) {
        this.termEnd = termEnd;
    }

    public int getMinCredits() {
        return minCredits;
    }

    public void setMinCredits(int minCredits) {
        this.minCredits = minCredits;
    }

    public int getMaxCredits() {
        return maxCredits;
    }

    public void setMaxCredits(int maxCredits) {
        this.maxCredits = maxCredits;
    }

    public int getMaxCourses() {
        return maxCourses;
    }

    public void setMaxCourses(int maxCourses) {
        this.maxCourses = maxCourses;
    }

    public String getUpdatedBy() {
        return updatedBy;
    }

    public void setUpdatedBy(String updatedBy) {
        this.updatedBy = updatedBy;
    }

    public String getUpdateTime() {
        return updateTime;
    }

    public void setUpdateTime(String updateTime) {
        this.updateTime = updateTime;
    }
}
