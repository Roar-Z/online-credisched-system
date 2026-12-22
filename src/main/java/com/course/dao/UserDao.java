package com.course.dao;

import com.course.entity.User;
import com.course.util.Constants;
import com.course.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 用户数据访问层
 */
public class UserDao {

    /** 统一查询片段：通过扩展表 user_org / org_unit 带出所属组织，不改动 user 表结构。
     *  一个账号可有多个组织，按 username 聚合成一行：org_id 取最小（兼容旧逻辑），
     *  org_name 用顿号连接展示，org_ids_csv 逗号分隔供多选回显。 */
    private static final String BASE_SELECT =
        "SELECT u.username, u.password, u.realname, u.role, " +
        "       IFNULL(MIN(uo.org_id), 0) AS org_id, " +
        "       IFNULL(GROUP_CONCAT(DISTINCT o.name ORDER BY uo.org_id SEPARATOR '、'), '') AS org_name, " +
        "       IFNULL(GROUP_CONCAT(DISTINCT uo.org_id ORDER BY uo.org_id SEPARATOR ','), '') AS org_ids_csv " +
        "FROM `user` u " +
        "LEFT JOIN user_org uo ON u.username = uo.username " +
        "LEFT JOIN org_unit o ON uo.org_id = o.id ";

    /** 多组织聚合分组：拼在 WHERE 之后、ORDER BY 之前 */
    private static final String GROUP_SQL =
        " GROUP BY u.username, u.password, u.realname, u.role ";

    /**
     * 登录校验：用户名 + 密码 + 角色三者都匹配才算成功
     * 对应文档：登录时填写用户名、密码，并选择访问者角色
     */
    public User login(String username, String password, String role) {
        String sql = BASE_SELECT + "WHERE u.username = ? AND u.password = ? AND u.role = ?" + GROUP_SQL;
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        Logger log = Logger.getLogger(UserDao.class.getName());
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, role);
            rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            log.log(Level.SEVERE, "数据库查询出错", e);
            return null;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 根据用户名查询用户（用于判断是否已存在） */
    public User findByUsername(String username) {
        String sql = BASE_SELECT + "WHERE u.username = ?" + GROUP_SQL;
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            if (rs.next()) {
                return mapRow(rs);
            }
            return null;
        } catch (SQLException e) {
            e.printStackTrace();
            return null;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 查询全部教师账号姓名，供管理员添加课程时选择授课教师 */
    public List<String> findTeacherNames() {
        String sql = "SELECT realname FROM `user` WHERE role = ? ORDER BY username";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<String> names = new ArrayList<String>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, Constants.ROLE_TEACHER);
            rs = ps.executeQuery();
            while (rs.next()) {
                String name = rs.getString(1);
                if (name != null && !name.trim().isEmpty() && !names.contains(name.trim())) {
                    names.add(name.trim());
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return names;
    }

    /** 校验授课教师是否为系统内已开通的教师账号（role = 1），防止管理员录入不存在的教师 */
    public boolean existsTeacherName(String realname) {
        String sql = "SELECT 1 FROM `user` WHERE role = ? AND realname = ? LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, Constants.ROLE_TEACHER);
            ps.setString(2, realname);
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 修改密码：必须同时匹配用户名和当前密码，避免并发下旧密码覆盖新密码。
     * 不改动数据库结构，password 列沿用现有明文存储方式（与登录校验保持一致）。
     */
    public boolean updatePassword(String username, String oldPassword, String newPassword) {
        String sql = "UPDATE `user` SET password = ? WHERE username = ? AND password = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, newPassword);
            ps.setString(2, username);
            ps.setString(3, oldPassword);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 账号管理列表：按角色与关键字筛选（账号或姓名模糊匹配），管理员在前、教师次之、学生最后。
     * role 为空表示全部角色；关键字为空表示不筛选。
     */
    public List<User> findUsers(String role, String keyword) {
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1 = 1");
        List<String> params = new ArrayList<String>();
        if (role != null && !role.trim().isEmpty()) {
            sql.append(" AND u.role = ?");
            params.add(role.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (u.username LIKE ? OR u.realname LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        sql.append(GROUP_SQL);
        sql.append(" ORDER BY u.role DESC, u.username ASC");

        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        List<User> list = new ArrayList<User>();
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setString(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 按角色统计账号数；role 为空表示全部 */
    public int countUsers(String role) {
        String sql = (role == null || role.trim().isEmpty())
                ? "SELECT COUNT(*) FROM `user`"
                : "SELECT COUNT(*) FROM `user` WHERE role = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (role != null && !role.trim().isEmpty()) {
                ps.setString(1, role.trim());
            }
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /**
     * 管理员新增账号（role：1 教师 / 0 学生，初始密码由调用方传入），工号或学号重复时返回 false。
     * 只写入现有 user 表字段，不新增表结构。
     */
    public boolean addAccount(String username, String password, String realname, String role) {
        return addAccount(username, password, realname, role, 0L);
    }

    /** 新增账号 + 单个组织（兼容旧调用） */
    public boolean addAccount(String username, String password, String realname, String role, long orgId) {
        java.util.List<Long> ids = new java.util.ArrayList<Long>();
        if (orgId > 0) { ids.add(orgId); }
        return addAccount(username, password, realname, role, ids);
    }

    /** 新增账号 + 多个组织归属（事务），不改动 user 表结构 */
    public boolean addAccount(String username, String password, String realname, String role,
                              java.util.List<Long> orgIds) {
        String sql = "INSERT INTO `user` (username, password, realname, role) VALUES (?, ?, ?, ?)";
        String orgSql = "INSERT INTO user_org (username, org_id) VALUES (?, ?) " +
                "ON DUPLICATE KEY UPDATE org_id = VALUES(org_id)";
        Connection conn = null;
        PreparedStatement ps = null;
        PreparedStatement psOrg = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            ps.setString(2, password);
            ps.setString(3, realname);
            ps.setString(4, role);
            int rows = ps.executeUpdate();
            if (rows > 0 && orgIds != null && !orgIds.isEmpty()) {
                psOrg = conn.prepareStatement(orgSql);
                for (Long id : orgIds) {
                    if (id == null || id <= 0) { continue; }
                    psOrg.setString(1, username);
                    psOrg.setLong(2, id);
                    psOrg.executeUpdate();
                }
            }
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ignored) {
            }
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps);
            DBUtil.close(psOrg, conn);
        }
    }

    /** 编辑教师姓名时校验：是否已有其他教师使用同一姓名（课程按姓名归属教师，重名会导致归属不清） */
    public boolean existsOtherTeacherName(String realname, String excludeUsername) {
        String sql = "SELECT 1 FROM `user` WHERE role = ? AND realname = ? AND username <> ? LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, Constants.ROLE_TEACHER);
            ps.setString(2, realname);
            ps.setString(3, excludeUsername);
            rs = ps.executeQuery();
            return rs.next();
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /**
     * 管理员编辑账号信息（事务）：可修改登录账号、姓名、密码。
     * 关联数据同步：
     * - 学生/教师登录账号变更时，同步 elective.username（外键引用 user.username）；
     * - 教师姓名变更时，同步 course.teacher（课程按教师姓名归属，否则课程会“失联”）。
     */
    public boolean updateAccount(String oldUsername, String oldRealname, String role,
                                 String newUsername, String newRealname, String newPassword,
                                 java.util.List<Long> orgIds, boolean replaceOrg) {
        Connection conn = null;
        PreparedStatement psCopy = null;
        PreparedStatement psDelOld = null;
        PreparedStatement psElective = null;
        PreparedStatement psCourse = null;
        PreparedStatement psUser = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);

            boolean renamed = !oldUsername.equals(newUsername);
            if (renamed) {
                // elective.username 外键引用 user.username：
                // 不能把选课记录直接改到尚未存在的用户名，也不能在选课记录仍引用旧用户名时删除旧账号。
                // 因此先在事务内复制出新账号行，再迁移选课记录与扩展表，最后删除旧账号行。
                psCopy = conn.prepareStatement(
                        "INSERT INTO `user` (username, password, realname, role) " +
                        "SELECT ?, password, realname, role FROM `user` WHERE username = ?");
                psCopy.setString(1, newUsername);
                psCopy.setString(2, oldUsername);
                if (psCopy.executeUpdate() == 0) {
                    conn.rollback();
                    return false;
                }
                psElective = conn.prepareStatement("UPDATE elective SET username = ? WHERE username = ?");
                psElective.setString(1, newUsername);
                psElective.setString(2, oldUsername);
                psElective.executeUpdate();

                // 扩展表中以 username 关联的记录同步改名（已读/隐藏通知、选课时间），
                // 采用 UPDATE IGNORE + 清理旧行，避免新旧用户名同时存在同主键记录时报冲突
                syncUsername(conn, "elective_time", newUsername, oldUsername);
                syncUsername(conn, "notice_read", newUsername, oldUsername);
                syncUsername(conn, "notice_delete", newUsername, oldUsername);

                // 通知发布人账号同步，避免改名后原发布的通知无法在"我发布"中查看/编辑
                try (PreparedStatement psNotice = conn.prepareStatement(
                        "UPDATE notice SET publisher_username = ? WHERE publisher_username = ?")) {
                    psNotice.setString(1, newUsername);
                    psNotice.setString(2, oldUsername);
                    psNotice.executeUpdate();
                }
            }

            if (Constants.ROLE_TEACHER.equals(role) && !oldRealname.equals(newRealname)) {
                psCourse = conn.prepareStatement("UPDATE course SET teacher = ? WHERE teacher = ?");
                psCourse.setString(1, newRealname);
                psCourse.setString(2, oldRealname);
                psCourse.executeUpdate();
            }

            if (renamed) {
                // 选课记录已迁走，删除旧账号行；新账号行已复制好，直接更新其资料
                psDelOld = conn.prepareStatement("DELETE FROM `user` WHERE username = ?");
                psDelOld.setString(1, oldUsername);
                psDelOld.executeUpdate();

                psUser = conn.prepareStatement(
                        "UPDATE `user` SET password = ?, realname = ?, role = ? WHERE username = ?");
                psUser.setString(1, newPassword);
                psUser.setString(2, newRealname);
                psUser.setString(3, role);
                psUser.setString(4, newUsername);
            } else {
                psUser = conn.prepareStatement(
                        "UPDATE `user` SET username = ?, password = ?, realname = ?, role = ? WHERE username = ?");
                psUser.setString(1, newUsername);
                psUser.setString(2, newPassword);
                psUser.setString(3, newRealname);
                psUser.setString(4, role);
                psUser.setString(5, oldUsername);
            }
            int rows = psUser.executeUpdate();

            // 通知发布人姓名同步，避免改名后页面仍显示旧姓名
            if (rows > 0 && !oldRealname.equals(newRealname)) {
                try (PreparedStatement psPub = conn.prepareStatement(
                        "UPDATE notice SET publisher = ? WHERE publisher_username = ?")) {
                    psPub.setString(1, newRealname);
                    psPub.setString(2, newUsername);
                    psPub.executeUpdate();
                }
            }

            if (rows > 0 && (replaceOrg || (orgIds != null && !orgIds.isEmpty()))) {
                // 账号改名时旧归属挂的是旧用户名，先按旧、新两个用户名清理
                PreparedStatement psDel = conn.prepareStatement("DELETE FROM user_org WHERE username = ?");
                psDel.setString(1, oldUsername);
                psDel.executeUpdate();
                if (renamed) {
                    psDel.setString(1, newUsername);
                    psDel.executeUpdate();
                }
                DBUtil.close(psDel);
                if (orgIds != null && !orgIds.isEmpty()) {
                    PreparedStatement psOrg = conn.prepareStatement(
                        "INSERT INTO user_org (username, org_id) VALUES (?, ?) " +
                        "ON DUPLICATE KEY UPDATE org_id = VALUES(org_id)");
                    for (Long id : orgIds) {
                        if (id == null || id <= 0) { continue; }
                        psOrg.setString(1, newUsername);
                        psOrg.setLong(2, id);
                        psOrg.executeUpdate();
                    }
                    DBUtil.close(psOrg);
                }
            }

            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(psCopy);
            DBUtil.close(psDelOld);
            DBUtil.close(psElective);
            DBUtil.close(psCourse);
            DBUtil.close(psUser, conn);
        }
    }

    /**
     * 账号改名时同步扩展表中以 username 为关联键的记录。
     * 使用 UPDATE IGNORE 跳过与既有新用户名主键冲突的行，再清理旧用户名残留行；
     * 扩展表可能未创建（旧库），异常时忽略，不影响账号改名主流程。
     */
    private void syncUsername(Connection conn, String table, String newUsername, String oldUsername) {
        PreparedStatement ps = null;
        try {
            ps = conn.prepareStatement("UPDATE IGNORE " + table + " SET username = ? WHERE username = ?");
            ps.setString(1, newUsername);
            ps.setString(2, oldUsername);
            ps.executeUpdate();
            DBUtil.close(ps);
            ps = conn.prepareStatement("DELETE FROM " + table + " WHERE username = ?");
            ps.setString(1, oldUsername);
            ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(ps);
        }
    }

    /**
     * 账号列表（分页 + 排序 + 组织筛选）：role 为空全部；orgIds 为空不筛组织；
     * sort 白名单：role / username / realname / org；dir：asc / desc。
     */
    public List<User> findUsersPage(String role, String keyword, List<Long> orgIds,
                                    String sort, String dir, int offset, int size) {
        StringBuilder sql = new StringBuilder(BASE_SELECT + "WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        appendUserFilters(sql, params, role, keyword, orgIds);
        String orderCol;
        if ("username".equals(sort)) {
            orderCol = "u.username";
        } else if ("realname".equals(sort)) {
            orderCol = "u.realname";
        } else if ("org".equals(sort)) {
            orderCol = "org_name";
        } else {
            orderCol = "u.role";
        }
        String orderDir = "desc".equalsIgnoreCase(dir) ? "DESC" : "ASC";
        sql.append(GROUP_SQL);
        sql.append(" ORDER BY ").append(orderCol).append(' ').append(orderDir)
           .append(", u.username ASC LIMIT ?, ?");
        params.add(offset);
        params.add(size);

        List<User> list = new ArrayList<User>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql.toString());
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(mapRow(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 账号列表总数（与 findUsersPage 使用同一套筛选条件） */
    public int countUsersFiltered(String role, String keyword, List<Long> orgIds) {
        StringBuilder sql = new StringBuilder(
            "SELECT COUNT(DISTINCT u.username) FROM `user` u " +
            "LEFT JOIN user_org uo ON u.username = uo.username " +
            "LEFT JOIN org_unit o ON uo.org_id = o.id WHERE 1 = 1");
        List<Object> params = new ArrayList<Object>();
        appendUserFilters(sql, params, role, keyword, orgIds);
        return countQuery(sql.toString(), params);
    }

    /** 组织下各角色人数统计（组织管理页使用） */
    public int countUsersByOrg(long orgId) {
        String sql = "SELECT COUNT(*) FROM user_org WHERE org_id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, orgId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    private void appendUserFilters(StringBuilder sql, List<Object> params,
                                   String role, String keyword, List<Long> orgIds) {
        if (role != null && !role.trim().isEmpty()) {
            sql.append(" AND u.role = ?");
            params.add(role.trim());
        }
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (u.username LIKE ? OR u.realname LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            params.add(like);
            params.add(like);
        }
        if (orgIds != null && !orgIds.isEmpty()) {
            sql.append(" AND uo.org_id IN (");
            for (int i = 0; i < orgIds.size(); i++) {
                if (i > 0) {
                    sql.append(',');
                }
                sql.append('?');
                params.add(orgIds.get(i));
            }
            sql.append(')');
        }
    }

    private int countQuery(String sql, List<Object> params) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 0; i < params.size(); i++) {
                ps.setObject(i + 1, params.get(i));
            }
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /**
     * 管理员移除学生账号（事务）：仅允许移除学生（role = '0'）。
     * 同步清理该生的选课记录、选课时间、班级归属、通知已读 / 删除记录后再删除账号，
     * 避免外键约束失败与残留脏数据；任何一步失败整体回滚。
     */
    /** 教师名下承担的课程数（course.teacher 存教师真实姓名，用于移除前拦截） */
    public int countCoursesByTeacher(String realname) {
        String sql = "SELECT COUNT(*) FROM course WHERE teacher = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, realname);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /**
     * 移除教师账号（管理员专属，仅在没有承担课程时调用）。
     * 事务清理：账号本身、院系/专业/班级归属、通知已读 / 隐藏 / 定向收件记录。
     * 教师发布的公告作为历史记录保留，不删除 notice 主表。
     */
    public boolean deleteTeacher(String username) {
        String delUserOrg = "DELETE FROM user_org WHERE username = ?";
        String delRead = "DELETE FROM notice_read WHERE username = ?";
        String delHide = "DELETE FROM notice_delete WHERE username = ?";
        String delTarget = "DELETE FROM notice_target WHERE username = ?";
        String delUser = "DELETE FROM `user` WHERE username = ? AND role = '1'";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            String[] sqls = {delUserOrg, delRead, delHide, delTarget, delUser};
            int rows = 0;
            for (String sql : sqls) {
                ps = conn.prepareStatement(sql);
                ps.setString(1, username);
                rows = ps.executeUpdate();
                DBUtil.close(ps);
                ps = null;
                if (sql.equals(delUser)) {
                    if (rows == 0) {
                        conn.rollback();
                        return false;
                    }
                }
            }
            conn.commit();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ignored) {
            }
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    public boolean deleteStudent(String username) {
        Connection conn = null;
        PreparedStatement psUser = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            String[] related = {
                "DELETE FROM elective_time WHERE username = ?",
                "DELETE FROM elective WHERE username = ?",
                "DELETE FROM user_org WHERE username = ?",
                "DELETE FROM notice_delete WHERE username = ?",
                "DELETE FROM notice_read WHERE username = ?",
                "DELETE FROM notice_target WHERE username = ?"
            };
            for (String sql : related) {
                PreparedStatement ps = conn.prepareStatement(sql);
                try {
                    ps.setString(1, username);
                    ps.executeUpdate();
                } finally {
                    DBUtil.close(ps);
                }
            }
            psUser = conn.prepareStatement("DELETE FROM `user` WHERE username = ? AND role = ?");
            psUser.setString(1, username);
            psUser.setString(2, Constants.ROLE_STUDENT);
            int rows = psUser.executeUpdate();
            conn.commit();
            return rows > 0;
        } catch (SQLException e) {
            if (conn != null) {
                try {
                    conn.rollback();
                } catch (SQLException ignored) {
                }
            }
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(psUser, conn);
        }
    }

    /** 管理员重置密码：只允许重置教师或学生账号，管理员账号不允许在此重置 */
    public boolean resetPassword(String username, String newPassword) {
        String sql = "UPDATE `user` SET password = ? WHERE username = ? AND role IN (?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, newPassword);
            ps.setString(2, username);
            ps.setString(3, Constants.ROLE_STUDENT);
            ps.setString(4, Constants.ROLE_TEACHER);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    private User mapRow(ResultSet rs) throws SQLException {
        User u = new User();
        u.setUsername(rs.getString("username"));
        u.setPassword(rs.getString("password"));
        u.setRealname(rs.getString("realname"));
        u.setRole(rs.getString("role"));
        u.setOrgId(rs.getLong("org_id"));
        u.setOrgName(rs.getString("org_name"));
        u.setOrgIdsCsv(rs.getString("org_ids_csv"));
        return u;
    }
}
