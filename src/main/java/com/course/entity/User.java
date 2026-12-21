package com.course.entity;

/**
 * 用户实体 —— 对应数据库 user 表
 * role: '0' 学生，'1' 教师，'2' 管理员（教师端与管理员端共用后台，按角色权限校验）
 */
public class User {
    private String username;   // 用户名（主键）
    private String password;   // 密码
    private String realname;   // 真实姓名
    private String role;       // 角色：0学生 1教师 2管理员
    private long orgId;        // 主组织（兼容旧逻辑：多组织时取最小 id）
    private String orgName;    // 组织名称（多组织用顿号连接）
    private String orgIdsCsv;  // 全部组织 id，逗号分隔（如 "1,5,9"），供多选回显

    public User() {
    }

    public User(String username, String password, String realname, String role) {
        this.username = username;
        this.password = password;
        this.realname = realname;
        this.role = role;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRealname() {
        return realname;
    }

    public void setRealname(String realname) {
        this.realname = realname;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    /** 是否管理员：EL 中可用 ${me.admin} 判断，前端按权限展示操作入口 */
    public boolean isAdmin() {
        return "2".equals(role);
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

    public String getOrgIdsCsv() {
        return orgIdsCsv;
    }

    public void setOrgIdsCsv(String orgIdsCsv) {
        this.orgIdsCsv = orgIdsCsv;
    }

    /** 便于页面上显示角色中文名 */
    public String getRoleName() {
        if ("2".equals(role)) {
            return "管理员";
        }
        return "1".equals(role) ? "教师" : "学生";
    }

    @Override
    public String toString() {
        return "User{" +
                "username='" + username + '\'' +
                ", realname='" + realname + '\'' +
                ", role='" + role + '\'' +
                '}';
    }
}
