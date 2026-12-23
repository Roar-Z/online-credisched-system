package com.course.dao;

import com.course.entity.OrgUnit;
import com.course.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 组织架构数据访问层（org_unit + user_org + course_org 扩展表，不改动原表）
 */
public class OrgDao {

    public List<OrgUnit> findAll() {
        String sql =
            "SELECT o.id, o.name, o.type, o.parent_id, IFNULL(p.name, '') AS parent_name, o.sort, " +
            "  (SELECT COUNT(*) FROM org_unit c WHERE c.parent_id = o.id) AS child_count, " +
            "  (SELECT COUNT(*) FROM user_org u WHERE u.org_id = o.id) AS user_count, " +
            "  (SELECT COUNT(*) FROM course_org c2 WHERE c2.org_id = o.id) AS course_count " +
            "FROM org_unit o LEFT JOIN org_unit p ON o.parent_id = p.id " +
            "ORDER BY o.type ASC, o.parent_id ASC, o.sort ASC, o.id ASC";
        List<OrgUnit> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                list.add(map(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    /** 仅返回院系（type=1），用于按院系统计与筛选（统计结果包含其下属专业的课程） */
    public List<OrgUnit> findColleges() {
        List<OrgUnit> all = findAll();
        List<OrgUnit> out = new ArrayList<OrgUnit>();
        for (OrgUnit u : all) {
            if ("1".equals(u.getType())) {
                out.add(u);
            }
        }
        return out;
    }

    /** 仅返回专业（type=2），用于课程的开课专业选择（课程归属专业，专业归属院系） */
    public List<OrgUnit> findMajors() {
        List<OrgUnit> all = findAll();
        List<OrgUnit> out = new ArrayList<OrgUnit>();
        for (OrgUnit u : all) {
            if ("2".equals(u.getType())) {
                out.add(u);
            }
        }
        return out;
    }

    /** 沿上级链找到该组织所属专业（type=2）的 id；本身是专业直接返回，找不到返回 0 */
    public long findMajorId(long orgId) {
        return findAncestorIdByType(orgId, "2");
    }

    /** 沿上级链找到该组织所属院系（type=1）的 id；本身是院系直接返回，找不到返回 0 */
    public long findCollegeId(long orgId) {
        return findAncestorIdByType(orgId, "1");
    }

    private long findAncestorIdByType(long orgId, String type) {
        if (orgId <= 0) {
            return 0;
        }
        List<OrgUnit> all = findAll();
        java.util.Map<Long, OrgUnit> byId = new java.util.HashMap<Long, OrgUnit>();
        for (OrgUnit u : all) {
            byId.put(u.getId(), u);
        }
        OrgUnit cur = byId.get(orgId);
        int guard = 0;
        while (cur != null && guard++ < 30) {
            if (type.equals(cur.getType())) {
                return cur.getId();
            }
            Long pid = cur.getParentId();
            cur = pid == null ? null : byId.get(pid);
        }
        return 0;
    }

    /** 各组织直接挂接的课程名单（org_id → 「编号 名称」列表），用于架构图节点悬停查看 */
    public java.util.Map<Long, List<String>> findCourseNamesByOrg() {
        String sql = "SELECT co.org_id, c.course_id, c.course_name FROM course_org co " +
                "JOIN course c ON c.course_id = co.course_id ORDER BY c.course_id ASC";
        java.util.Map<Long, List<String>> map = new java.util.LinkedHashMap<Long, List<String>>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Long oid = rs.getLong("org_id");
                List<String> list = map.get(oid);
                if (list == null) {
                    list = new ArrayList<String>();
                    map.put(oid, list);
                }
                list.add(rs.getString("course_id") + " " + rs.getString("course_name"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return map;
    }

    /** 各组织直接挂接的账号名单（org_id → 「姓名（账号）」列表），用于架构图节点悬停查看 */
    public java.util.Map<Long, List<String>> findUserNamesByOrg() {
        String sql = "SELECT uo.org_id, u.username, u.realname FROM user_org uo " +
                "JOIN user u ON u.username = uo.username " +
                "ORDER BY uo.org_id ASC, FIELD(u.role, '2', '1', '0') ASC, u.username ASC";
        java.util.Map<Long, List<String>> map = new java.util.LinkedHashMap<Long, List<String>>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                Long oid = rs.getLong("org_id");
                String username = rs.getString("username");
                String realname = rs.getString("realname");
                String label = (realname == null || realname.trim().isEmpty())
                        ? username : realname + "（" + username + "）";
                List<String> list = map.get(oid);
                if (list == null) {
                    list = new ArrayList<String>();
                    map.put(oid, list);
                }
                list.add(label);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return map;
    }

    public OrgUnit findById(long id) {
        String sql =
            "SELECT o.id, o.name, o.type, o.parent_id, IFNULL(p.name, '') AS parent_name, o.sort, " +
            "  (SELECT COUNT(*) FROM org_unit c WHERE c.parent_id = o.id) AS child_count, " +
            "  (SELECT COUNT(*) FROM user_org u WHERE u.org_id = o.id) AS user_count, " +
            "  (SELECT COUNT(*) FROM course_org c2 WHERE c2.org_id = o.id) AS course_count " +
            "FROM org_unit o LEFT JOIN org_unit p ON o.parent_id = p.id WHERE o.id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            rs = ps.executeQuery();
            if (rs.next()) {
                return map(rs);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return null;
    }

    /**
     * 同一上级、同一类型下是否已存在同名组织；存在返回已有 id，不存在返回 0。
     * excludeId 用于编辑/改名时排除自身。用于防止重复创建同名院系/专业/班级。
     */
    public long findDuplicateId(String name, String type, Long parentId, long excludeId) {
        if (name == null || name.trim().isEmpty()) {
            return 0;
        }
        String sql = "SELECT id FROM org_unit WHERE name = ? AND type = ? " +
                (parentId == null ? "AND parent_id IS NULL " : "AND parent_id = ? ") +
                "AND id <> ? ORDER BY id LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            int idx = 1;
            ps.setString(idx++, name.trim());
            ps.setString(idx++, type);
            if (parentId != null) {
                ps.setLong(idx++, parentId.longValue());
            }
            ps.setLong(idx, excludeId);
            rs = ps.executeQuery();
            if (rs.next()) {
                return rs.getLong(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return 0;
    }

    /** 新增组织单元：返回新组织 id，失败返回 -1 */
    public long addReturnId(String name, String type, Long parentId) {
        String sql = "INSERT INTO org_unit (name, type, parent_id, sort) VALUES (?, ?, ?, 0)";
        Connection conn = null;
        PreparedStatement ps = null;
        java.sql.Statement st = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql, java.sql.Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, name);
            ps.setString(2, type);
            if (parentId == null) {
                ps.setNull(3, java.sql.Types.BIGINT);
            } else {
                ps.setLong(3, parentId);
            }
            if (ps.executeUpdate() <= 0) {
                return -1;
            }
            rs = ps.getGeneratedKeys();
            if (rs.next()) {
                return rs.getLong(1);
            }
            return -1;
        } catch (SQLException e) {
            e.printStackTrace();
            return -1;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    /** 新增组织单元：type 1 院系 / 2 专业 / 3 班级，上级组织可为空或任意组织 */
    public boolean add(String name, String type, Long parentId) {
        return addReturnId(name, type, parentId) > 0;
    }

    /** 编辑组织：可自由修改名称、类型与上级组织（上级可为空） */
    public boolean update(long id, String name, String type, Long parentId) {
        String sql = "UPDATE org_unit SET name = ?, type = ?, parent_id = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, name);
            ps.setString(2, type);
            if (parentId == null) {
                ps.setNull(3, java.sql.Types.BIGINT);
            } else {
                ps.setLong(3, parentId);
            }
            ps.setLong(4, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    public boolean updateName(long id, String name) {
        String sql = "UPDATE org_unit SET name = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, name);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 删除组织：存在下级、关联账号或课程的不能删除，返回错误文案；成功返回 null */
    public String delete(long id) {
        OrgUnit unit = findById(id);
        if (unit == null) {
            return "组织不存在或已删除";
        }
        if (unit.getChildCount() > 0) {
            return "该组织下还有下级组织，请先删除下级";
        }
        if (unit.getUserCount() > 0) {
            return "该组织下还有 " + unit.getUserCount() + " 个账号，请先调整归属";
        }
        if (unit.getCourseCount() > 0) {
            return "该组织下还有 " + unit.getCourseCount() + " 门课程，请先调整开课院系";
        }
        String sql = "DELETE FROM org_unit WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            ps.executeUpdate();
            return null;
        } catch (SQLException e) {
            e.printStackTrace();
            return "删除失败，请稍后重试";
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 返回某组织及其全部下级的 id 列表，用于账号/课程按组织筛选 */
    public List<Long> findIdsWithDescendants(long id) {
        List<OrgUnit> all = findAll();
        List<Long> ids = new ArrayList<>();
        ids.add(id);
        boolean changed = true;
        while (changed) {
            changed = false;
            for (OrgUnit u : all) {
                if (u.getParentId() != null && ids.contains(u.getParentId()) && !ids.contains(u.getId())) {
                    ids.add(u.getId());
                    changed = true;
                }
            }
        }
        return ids;
    }

    private OrgUnit map(ResultSet rs) throws SQLException {
        OrgUnit u = new OrgUnit();
        u.setId(rs.getLong("id"));
        u.setName(rs.getString("name"));
        u.setType(rs.getString("type"));
        long pid = rs.getLong("parent_id");
        if (!rs.wasNull()) {
            u.setParentId(pid);
        }
        u.setParentName(rs.getString("parent_name"));
        u.setSort(rs.getInt("sort"));
        u.setChildCount(rs.getInt("child_count"));
        u.setUserCount(rs.getInt("user_count"));
        u.setCourseCount(rs.getInt("course_count"));
        return u;
    }
}
