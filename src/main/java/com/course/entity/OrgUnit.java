package com.course.entity;

import java.util.ArrayList;
import java.util.List;

/**
 * 组织单元实体 —— 对应 org_unit 表
 * type：1 院系、2 专业、3 班级；专业挂院系，班级挂专业。
 * depth / guideClasses 为页面树状图渲染用的派生字段，不落库。
 */
public class OrgUnit {
    private long id;
    private String name;
    private String type;
    private Long parentId;
    private String parentName;
    private int sort;
    private int childCount;
    private int userCount;
    private int courseCount;
    private int depth;
    private List<String> guideClasses = new ArrayList<>();

    public int getDepth() {
        return depth;
    }

    public void setDepth(int depth) {
        this.depth = depth;
    }

    public List<String> getGuideClasses() {
        return guideClasses;
    }

    public void setGuideClasses(List<String> guideClasses) {
        this.guideClasses = guideClasses;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public	String getTypeName() {
        if ("1".equals(type)) {
            return "院系";
        }
        return "2".equals(type) ? "专业" : "班级";
    }

    public Long getParentId() {
        return parentId;
    }

    public void setParentId(Long parentId) {
        this.parentId = parentId;
    }

    public String getParentName() {
        return parentName;
    }

    public void setParentName(String parentName) {
        this.parentName = parentName;
    }

    public int getSort() {
        return sort;
    }

    public void setSort(int sort) {
        this.sort = sort;
    }

    public int getChildCount() {
        return childCount;
    }

    public void setChildCount(int childCount) {
        this.childCount = childCount;
    }

    public int getUserCount() {
        return userCount;
    }

    public void setUserCount(int userCount) {
        this.userCount = userCount;
    }

    public int getCourseCount() {
        return courseCount;
    }

    public void setCourseCount(int courseCount) {
        this.courseCount = courseCount;
    }
}
