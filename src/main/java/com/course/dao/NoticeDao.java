package com.course.dao;

import com.course.entity.Notice;
import com.course.entity.OrgUnit;
import com.course.entity.User;
import com.course.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * 通知公告数据访问层（notice 主表 + notice_meta / notice_read 扩展表，不改动原表结构）
 * 扩展属性：草稿 / 置顶 / 可见范围（全体·仅学生·仅教师）/ 班级通知对象 / 过期时间 / 已读记录。
 * 可见规则：
 * - 管理员：管理端查看全部公告，不展示已读未读；
 * - 学生：可见「全体师生或仅学生」的教务公告，以及发给本班的班级通知；
 * - 教师：可见「全体师生或仅教师」的教务公告，以及本人发出的班级通知；
 * - 已过期通知仍对接收人可见（页面置灰并标注「已过期」，可查看详情），但不计入未读、不参与全部已读。
 */
public class NoticeDao {

    private static final String SELECT_COLS =
        "SELECT n.id, n.title, n.content, n.publisher_username, n.publisher, " +
        "       DATE_FORMAT(n.create_time, '%Y-%m-%d %H:%i') AS create_time, " +
        "       DATE_FORMAT(n.update_time, '%Y-%m-%d %H:%i') AS update_time, " +
        "       IFNULL(m.status, '1') AS status, IFNULL(m.pinned, 0) AS pinned, " +
        "       IFNULL(m.audience, 'all') AS audience, m.target_org_id AS target_org_id, " +
        "       o.name AS target_org_name, " +
        "       DATE_FORMAT(m.expire_at, '%Y-%m-%d %H:%i') AS expire_at, " +
        "       IFNULL(m.recalled, 0) AS recalled, " +
        "       DATE_FORMAT(m.recalled_at, '%Y-%m-%d %H:%i') AS recalled_at, " +
        "       IFNULL(m.notice_type, 'normal') AS notice_type ";

    private static final String FROM_JOIN =
        "FROM notice n " +
        "LEFT JOIN notice_meta m ON n.id = m.notice_id " +
        "LEFT JOIN org_unit o ON o.id = m.target_org_id ";

    /** 已发布公告（全部范围，管理员消息中心使用；排除系统自动通知） */
    public List<Notice> findPublished() {
        String sql = SELECT_COLS + FROM_JOIN +
                "WHERE IFNULL(m.status, '1') = '1' AND IFNULL(m.notice_type, 'normal') <> 'system' " +
                "ORDER BY IFNULL(m.pinned, 0) DESC, n.id DESC";
        return query(sql);
    }

    /** 管理员：可按状态筛选（空=全部、1=已发布且未过期未撤回、0=草稿、2=已过期、3=已撤回）；排除系统自动通知 */
    public List<Notice> findForAdmin(String status) {
        // 系统通知只在接收人端展示，不进入公告管理列表
        String base = "IFNULL(m.notice_type, 'normal') <> 'system'";
        String filter;
        if ("1".equals(status)) {
            filter = "WHERE " + base + " AND IFNULL(m.status, '1') = '1' AND IFNULL(m.recalled, 0) = 0 " +
                    "AND (m.expire_at IS NULL OR m.expire_at > NOW()) ";
        } else if ("0".equals(status)) {
            filter = "WHERE " + base + " AND IFNULL(m.status, '1') = '0' ";
        } else if ("2".equals(status)) {
            filter = "WHERE " + base + " AND IFNULL(m.status, '1') = '1' AND IFNULL(m.recalled, 0) = 0 " +
                    "AND m.expire_at IS NOT NULL AND m.expire_at <= NOW() ";
        } else if ("3".equals(status)) {
            filter = "WHERE " + base + " AND IFNULL(m.status, '1') = '1' AND IFNULL(m.recalled, 0) = 1 ";
        } else {
            filter = "WHERE " + base + " ";
        }
        String sql = SELECT_COLS + FROM_JOIN + filter +
                "ORDER BY IFNULL(m.pinned, 0) DESC, n.id DESC";
        List<Notice> list = new ArrayList<>();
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

    /** 兼容旧调用：返回已发布公告 */
    public List<Notice> findAll() {
        return findPublished();
    }

    /** 定向通知可见条件：notice_type='system' 且收件人表命中当前账号（系统变更提醒按账号精确推送） */
    private static final String TARGETED =
        "        OR (IFNULL(m.notice_type, 'normal') = 'system' " +
        "            AND EXISTS (SELECT 1 FROM notice_target t WHERE t.notice_id = n.id AND t.username = ?)) ";

    /** 当前账号可见的已发布公告：管理员全部；教师按受众/本人班级通知（本人已撤回的仍保留，便于重新发布）；学生按受众/本班通知；另含定向发给本人的系统通知；均排除已撤回与本人已删除（隐藏）的通知；已过期公告仍返回，由页面置灰展示 */
    public List<Notice> findVisible(User me) {
        List<Notice> list = new ArrayList<>();
        if (me == null) {
            return list;
        }
        if (me.isAdmin()) {
            return findPublished();
        }
        boolean teacher = "1".equals(me.getRole());
        String hidden = "  AND NOT EXISTS (SELECT 1 FROM notice_delete d WHERE d.notice_id = n.id AND d.username = ?) ";
        String sql;
        int usernameParams;
        if (teacher) {
            // 占位符顺序：1 hidden、2 本人班级通知发布人、3 定向收件人
            sql = SELECT_COLS + FROM_JOIN +
                "WHERE IFNULL(m.status, '1') = '1' " + hidden +
                "  AND ( (m.target_org_id IS NULL AND IFNULL(m.audience, 'all') IN ('all', 'teacher') AND IFNULL(m.recalled, 0) = 0) " +
                "        OR (m.target_org_id IS NOT NULL AND n.publisher_username = ?) " +
                TARGETED + " ) " +
                "ORDER BY IFNULL(m.pinned, 0) DESC, n.id DESC";
            usernameParams = 3;
        } else {
            // 占位符顺序：1 hidden、2 定向收件人、3 班级归属
            sql = SELECT_COLS + FROM_JOIN +
                "WHERE IFNULL(m.status, '1') = '1' " + hidden +
                "  AND ( (IFNULL(m.notice_type, 'normal') = 'system' " +
                "          AND EXISTS (SELECT 1 FROM notice_target t WHERE t.notice_id = n.id AND t.username = ?)) " +
                "        OR (IFNULL(m.recalled, 0) = 0 AND m.target_org_id IS NOT NULL " +
                "            AND EXISTS (SELECT 1 FROM user_org uo WHERE uo.username = ? AND uo.org_id = m.target_org_id)) " +
                "        OR (IFNULL(m.recalled, 0) = 0 AND m.target_org_id IS NULL " +
                "            AND IFNULL(m.audience, 'all') IN ('all', 'student')) ) " +
                "ORDER BY IFNULL(m.pinned, 0) DESC, n.id DESC";
            usernameParams = 3;
        }
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            for (int i = 1; i <= usernameParams; i++) {
                ps.setString(i, me.getUsername());
            }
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

    public int countPublished() {
        String sql = "SELECT COUNT(*) FROM notice n LEFT JOIN notice_meta m ON n.id = m.notice_id " +
                "WHERE IFNULL(m.status, '1') = '1'";
        return count(sql, null);
    }

    /** 当前账号未读公告数：管理员不统计；教师不计本人发出的班级通知；排除本人已删除（隐藏）的通知 */
    public int countUnread(User me) {
        if (me == null || me.isAdmin()) {
            return 0;
        }
        boolean teacher = "1".equals(me.getRole());
        String sql;
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            if (teacher) {
                // 占位符：1 read、2 delete、3 排除本人发布、4 本人班级、5 定向收件人
                sql = "SELECT COUNT(*) FROM notice n " +
                    "LEFT JOIN notice_meta m ON n.id = m.notice_id " +
                    "LEFT JOIN notice_read r ON r.notice_id = n.id AND r.username = ? " +
                    "WHERE IFNULL(m.status, '1') = '1' AND r.notice_id IS NULL " +
                    "  AND IFNULL(m.recalled, 0) = 0 " +
                    "  AND (m.expire_at IS NULL OR m.expire_at > NOW()) " +
                    "  AND NOT EXISTS (SELECT 1 FROM notice_delete d WHERE d.notice_id = n.id AND d.username = ?) " +
                    "  AND n.publisher_username <> ? " +
                    "  AND ( (m.target_org_id IS NULL AND IFNULL(m.audience, 'all') IN ('all', 'teacher')) " +
                    "        OR (m.target_org_id IS NOT NULL AND n.publisher_username = ?) " +
                    "        OR (IFNULL(m.notice_type, 'normal') = 'system' " +
                    "            AND EXISTS (SELECT 1 FROM notice_target t WHERE t.notice_id = n.id AND t.username = ?)) )";
                ps = conn.prepareStatement(sql);
                for (int i = 1; i <= 5; i++) {
                    ps.setString(i, me.getUsername());
                }
            } else {
                // 占位符：1 read、2 delete、3 定向收件人、4 班级归属
                sql = "SELECT COUNT(*) FROM notice n " +
                    "LEFT JOIN notice_meta m ON n.id = m.notice_id " +
                    "LEFT JOIN notice_read r ON r.notice_id = n.id AND r.username = ? " +
                    "WHERE IFNULL(m.status, '1') = '1' AND r.notice_id IS NULL " +
                    "  AND IFNULL(m.recalled, 0) = 0 " +
                    "  AND (m.expire_at IS NULL OR m.expire_at > NOW()) " +
                    "  AND NOT EXISTS (SELECT 1 FROM notice_delete d WHERE d.notice_id = n.id AND d.username = ?) " +
                    "  AND ( (IFNULL(m.notice_type, 'normal') = 'system' " +
                    "          AND EXISTS (SELECT 1 FROM notice_target t WHERE t.notice_id = n.id AND t.username = ?)) " +
                    "        OR (m.target_org_id IS NOT NULL AND EXISTS (SELECT 1 FROM user_org uo WHERE uo.username = ? AND uo.org_id = m.target_org_id)) " +
                    "        OR (m.target_org_id IS NULL AND IFNULL(m.audience, 'all') IN ('all', 'student')) )";
                ps = conn.prepareStatement(sql);
                for (int i = 1; i <= 4; i++) {
                    ps.setString(i, me.getUsername());
                }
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

    /** 某账号已读公告编号集合 */
    public Set<Long> findReadIds(String username) {
        Set<Long> ids = new HashSet<>();
        String sql = "SELECT notice_id FROM notice_read WHERE username = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            rs = ps.executeQuery();
            while (rs.next()) {
                ids.add(rs.getLong(1));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return ids;
    }

    /** 各公告已读人数（统计用） */
    public Map<Long, Integer> findReadCounts() {
        Map<Long, Integer> map = new HashMap<>();
        String sql = "SELECT notice_id, COUNT(*) AS cnt FROM notice_read GROUP BY notice_id";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            rs = ps.executeQuery();
            while (rs.next()) {
                map.put(rs.getLong("notice_id"), rs.getInt("cnt"));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return map;
    }

    /** 标记单条公告已读（重复标记忽略） */
    public boolean markRead(long noticeId, String username) {
        String sql = "INSERT IGNORE INTO notice_read (notice_id, username) VALUES (?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, noticeId);
            ps.setString(2, username);
            return ps.executeUpdate() >= 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 当前账号可见的已发布公告全部标为已读（教师不计本人发出的班级通知；排除本人已删除的通知） */
    public int markAllRead(User me) {
        if (me == null || me.isAdmin()) {
            return 0;
        }
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            if ("1".equals(me.getRole())) {
                // 占位符：1 SELECT本人、2 排除本人发布、3 delete、4 本人班级、5 定向收件人
                String sql =
                    "INSERT IGNORE INTO notice_read (notice_id, username) " +
                    "SELECT n.id, ? FROM notice n LEFT JOIN notice_meta m ON n.id = m.notice_id " +
                    "WHERE IFNULL(m.status, '1') = '1' AND n.publisher_username <> ? " +
                    "  AND IFNULL(m.recalled, 0) = 0 " +
                    "  AND (m.expire_at IS NULL OR m.expire_at > NOW()) " +
                    "  AND NOT EXISTS (SELECT 1 FROM notice_delete d WHERE d.notice_id = n.id AND d.username = ?) " +
                    "  AND ( (m.target_org_id IS NULL AND IFNULL(m.audience, 'all') IN ('all', 'teacher')) " +
                    "        OR (m.target_org_id IS NOT NULL AND n.publisher_username = ?) " +
                    "        OR (IFNULL(m.notice_type, 'normal') = 'system' " +
                    "            AND EXISTS (SELECT 1 FROM notice_target t WHERE t.notice_id = n.id AND t.username = ?)) )";
                ps = conn.prepareStatement(sql);
                for (int i = 1; i <= 5; i++) {
                    ps.setString(i, me.getUsername());
                }
            } else {
                // 占位符：1 SELECT本人、2 delete、3 定向收件人、4 班级归属
                String sql =
                    "INSERT IGNORE INTO notice_read (notice_id, username) " +
                    "SELECT n.id, ? FROM notice n LEFT JOIN notice_meta m ON n.id = m.notice_id " +
                    "WHERE IFNULL(m.status, '1') = '1' " +
                    "  AND IFNULL(m.recalled, 0) = 0 " +
                    "  AND (m.expire_at IS NULL OR m.expire_at > NOW()) " +
                    "  AND NOT EXISTS (SELECT 1 FROM notice_delete d WHERE d.notice_id = n.id AND d.username = ?) " +
                    "  AND ( (IFNULL(m.notice_type, 'normal') = 'system' " +
                    "          AND EXISTS (SELECT 1 FROM notice_target t WHERE t.notice_id = n.id AND t.username = ?)) " +
                    "        OR (m.target_org_id IS NOT NULL AND EXISTS (SELECT 1 FROM user_org uo WHERE uo.username = ? AND uo.org_id = m.target_org_id)) " +
                    "        OR (m.target_org_id IS NULL AND IFNULL(m.audience, 'all') IN ('all', 'student')) )";
                ps = conn.prepareStatement(sql);
                for (int i = 1; i <= 4; i++) {
                    ps.setString(i, me.getUsername());
                }
            }
            return ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 删除（隐藏）当前账号收到的一条通知：仅对该账号不可见，不影响其他账号 */
    public boolean hideForUser(long noticeId, String username) {
        String sql = "INSERT IGNORE INTO notice_delete (notice_id, username) VALUES (?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, noticeId);
            ps.setString(2, username);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 撤回通知：标记 recalled=1 并记录撤回时间。
     * 撤回后接收端（学生 / 教师 / 全体人员）不再展示、不计未读，发布端仍保留记录并显示「已撤回」。
     */
    public boolean recall(long noticeId) {
        String sql = "INSERT INTO notice_meta (notice_id, status, pinned, audience, recalled, recalled_at) " +
                "VALUES (?, '1', 0, 'all', 1, NOW()) " +
                "ON DUPLICATE KEY UPDATE recalled = 1, recalled_at = NOW()";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, noticeId);
            ps.executeUpdate();
            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /**
     * 重新发布已撤回的通知：取消撤回标记，并清空该通知的已读 / 隐藏记录，
     * 使接收端重新按未读展示（仅发布者本人或管理员可调用，由 Servlet 校验）。
     */
    public boolean restore(long noticeId) {
        Connection conn = null;
        PreparedStatement psMeta = null;
        PreparedStatement psRead = null;
        PreparedStatement psHide = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            psMeta = conn.prepareStatement("UPDATE notice_meta SET recalled = 0, recalled_at = NULL WHERE notice_id = ?");
            psMeta.setLong(1, noticeId);
            int rows = psMeta.executeUpdate();
            psRead = conn.prepareStatement("DELETE FROM notice_read WHERE notice_id = ?");
            psRead.setLong(1, noticeId);
            psRead.executeUpdate();
            psHide = conn.prepareStatement("DELETE FROM notice_delete WHERE notice_id = ?");
            psHide.setLong(1, noticeId);
            psHide.executeUpdate();
            conn.commit();
            return rows > 0;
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
            DBUtil.close(psMeta);
            DBUtil.close(psRead);
            DBUtil.close(psHide, conn);
        }
    }

    /** 发布公告：写入 notice 主表 + notice_meta 扩展表（同一事务） */
    public boolean add(String title, String content, User publisher, String status, boolean pinned) {
        return add(title, content, publisher, status, pinned, "all", null);
    }

    /** 发布公告（带可见范围 / 班级对象） */
    public boolean add(String title, String content, User publisher, String status, boolean pinned,
                       String audience, Long targetOrgId) {
        return add(title, content, publisher, status, pinned, audience, targetOrgId, null);
    }

    /** 发布公告（带可见范围 / 班级对象 / 过期时间，expireAt 为空表示长期有效） */
    public boolean add(String title, String content, User publisher, String status, boolean pinned,
                       String audience, Long targetOrgId, String expireAt) {
        String sqlNotice = "INSERT INTO notice (title, content, publisher_username, publisher) VALUES (?, ?, ?, ?)";
        String sqlMeta = "INSERT INTO notice_meta (notice_id, status, pinned, audience, target_org_id, expire_at) VALUES (?, ?, ?, ?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        PreparedStatement psMeta = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sqlNotice, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, title);
            ps.setString(2, content);
            ps.setString(3, publisher.getUsername());
            ps.setString(4, publisher.getRealname());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            long id = rs.next() ? rs.getLong(1) : 0;
            psMeta = conn.prepareStatement(sqlMeta);
            psMeta.setLong(1, id);
            psMeta.setString(2, status);
            psMeta.setInt(3, pinned ? 1 : 0);
            psMeta.setString(4, normalizeAudience(audience));
            if (targetOrgId == null) {
                psMeta.setNull(5, java.sql.Types.BIGINT);
            } else {
                psMeta.setLong(5, targetOrgId);
            }
            setExpire(psMeta, 6, expireAt);
            psMeta.executeUpdate();
            conn.commit();
            return id > 0;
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
            DBUtil.close(rs);
            DBUtil.close(ps);
            DBUtil.close(psMeta, conn);
        }
    }

    /**
     * 发送系统通知：给指定的一批账号精确推送一条站内提醒。
     * 与人工公告的区别：notice_type='system'，不进公告管理与「我发布的」，只出现在收件人的「收到的通知」与铃铛。
     * 事务写入 notice 主表 + notice_meta 扩展表 + notice_target 定向收件人表，三者同成同败。
     *
     * @param recipients 收件人账号列表（已由调用方去重、排除发布者本人）
     * @return 实际写入的收件人数；0 表示没有有效收件人或写入失败
     */
    public int addSystemNotice(String title, String content, User publisher, List<String> recipients) {
        if (recipients == null || recipients.isEmpty() || publisher == null) {
            return 0;
        }
        // 去重、去空，避免同一账号收到重复提醒
        List<String> targets = new ArrayList<String>();
        Set<String> seen = new HashSet<String>();
        for (String r : recipients) {
            if (r != null && !r.trim().isEmpty() && seen.add(r.trim())) {
                targets.add(r.trim());
            }
        }
        if (targets.isEmpty()) {
            return 0;
        }
        String sqlNotice = "INSERT INTO notice (title, content, publisher_username, publisher) VALUES (?, ?, ?, ?)";
        String sqlMeta = "INSERT INTO notice_meta (notice_id, status, pinned, audience, notice_type) VALUES (?, '1', 0, 'system', 'system')";
        String sqlTarget = "INSERT IGNORE INTO notice_target (notice_id, username) VALUES (?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        PreparedStatement psMeta = null;
        PreparedStatement psTarget = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sqlNotice, Statement.RETURN_GENERATED_KEYS);
            ps.setString(1, title);
            ps.setString(2, content);
            ps.setString(3, publisher.getUsername());
            ps.setString(4, publisher.getRealname() == null ? "系统" : publisher.getRealname());
            ps.executeUpdate();
            rs = ps.getGeneratedKeys();
            long id = rs.next() ? rs.getLong(1) : 0;
            if (id <= 0) {
                conn.rollback();
                return 0;
            }
            psMeta = conn.prepareStatement(sqlMeta);
            psMeta.setLong(1, id);
            psMeta.executeUpdate();
            psTarget = conn.prepareStatement(sqlTarget);
            int count = 0;
            for (String username : targets) {
                psTarget.setLong(1, id);
                psTarget.setString(2, username);
                count += psTarget.executeUpdate();
            }
            conn.commit();
            return count;
        } catch (SQLException e) {
            e.printStackTrace();
            try {
                if (conn != null) {
                    conn.rollback();
                }
            } catch (SQLException ignored) {
            }
            return 0;
        } finally {
            DBUtil.close(rs);
            DBUtil.close(ps);
            DBUtil.close(psMeta);
            DBUtil.close(psTarget, conn);
        }
    }

    /** 移除账号时清理其在系统通知收件人表中的记录（保留通知本身，不影响其他收件人） */
    public int removeNoticeTargetsForUser(String username) {
        String sql = "DELETE FROM notice_target WHERE username = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, username);
            return ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
            return 0;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    /** 修改公告标题、正文与扩展状态（旧签名，保持面向全体师生） */
    public boolean update(long id, String title, String content, String status, boolean pinned) {
        return update(id, title, content, status, pinned, "all", null);
    }

    /** 修改公告标题、正文与扩展状态（可见范围 / 班级对象，旧调用不带过期时间） */
    public boolean update(long id, String title, String content, String status, boolean pinned,
                          String audience, Long targetOrgId) {
        return update(id, title, content, status, pinned, audience, targetOrgId, null);
    }

    /** 修改公告标题、正文与扩展状态（可见范围 / 班级对象 / 过期时间，expireAt 为空表示长期有效） */
    public boolean update(long id, String title, String content, String status, boolean pinned,
                          String audience, Long targetOrgId, String expireAt) {
        String sqlNotice = "UPDATE notice SET title = ?, content = ? WHERE id = ?";
        String sqlMeta = "INSERT INTO notice_meta (notice_id, status, pinned, audience, target_org_id, expire_at) VALUES (?, ?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE status = VALUES(status), pinned = VALUES(pinned), " +
                "audience = VALUES(audience), target_org_id = VALUES(target_org_id), expire_at = VALUES(expire_at)";
        Connection conn = null;
        PreparedStatement ps = null;
        PreparedStatement psMeta = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            ps = conn.prepareStatement(sqlNotice);
            ps.setString(1, title);
            ps.setString(2, content);
            ps.setLong(3, id);
            int rows = ps.executeUpdate();
            psMeta = conn.prepareStatement(sqlMeta);
            psMeta.setLong(1, id);
            psMeta.setString(2, status);
            psMeta.setInt(3, pinned ? 1 : 0);
            psMeta.setString(4, normalizeAudience(audience));
            if (targetOrgId == null) {
                psMeta.setNull(5, java.sql.Types.BIGINT);
            } else {
                psMeta.setLong(5, targetOrgId);
            }
            setExpire(psMeta, 6, expireAt);
            psMeta.executeUpdate();
            conn.commit();
            return rows > 0;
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
            DBUtil.close(ps);
            DBUtil.close(psMeta, conn);
        }
    }

    /** 删除公告及其扩展记录（事务，不涉及原表结构） */
    public boolean delete(long id) {
        Connection conn = null;
        PreparedStatement psRead = null;
        PreparedStatement psTarget = null;
        PreparedStatement psMeta = null;
        PreparedStatement psNotice = null;
        try {
            conn = DBUtil.getConnection();
            conn.setAutoCommit(false);
            psRead = conn.prepareStatement("DELETE FROM notice_read WHERE notice_id = ?");
            psRead.setLong(1, id);
            psRead.executeUpdate();
            try (PreparedStatement psHide = conn.prepareStatement("DELETE FROM notice_delete WHERE notice_id = ?")) {
                psHide.setLong(1, id);
                psHide.executeUpdate();
            }
            psTarget = conn.prepareStatement("DELETE FROM notice_target WHERE notice_id = ?");
            psTarget.setLong(1, id);
            psTarget.executeUpdate();
            psMeta = conn.prepareStatement("DELETE FROM notice_meta WHERE notice_id = ?");
            psMeta.setLong(1, id);
            psMeta.executeUpdate();
            psNotice = conn.prepareStatement("DELETE FROM notice WHERE id = ?");
            psNotice.setLong(1, id);
            int rows = psNotice.executeUpdate();
            conn.commit();
            return rows > 0;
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
            DBUtil.close(psRead);
            DBUtil.close(psTarget);
            DBUtil.close(psMeta);
            DBUtil.close(psNotice, conn);
        }
    }

    public Notice findById(long id) {
        String sql = SELECT_COLS + FROM_JOIN + "WHERE n.id = ?";
        List<Notice> list = queryWithParam(sql, id);
        return list.isEmpty() ? null : list.get(0);
    }

    /** 教师本人授课的班级（依据已选其课程的学生所属班级聚合），用于班级通知对象选择 */
    public List<OrgUnit> findTeacherClasses(String teacherRealname) {
        List<OrgUnit> list = new ArrayList<>();
        if (teacherRealname == null || teacherRealname.trim().isEmpty()) {
            return list;
        }
        String sql =
            "SELECT o.id, o.name, COUNT(DISTINCT u.username) AS user_count " +
            "FROM course c " +
            "JOIN elective e ON e.course_id = c.course_id " +
            "JOIN `user` u ON u.username = e.username AND u.role = '0' " +
            "JOIN user_org uo ON uo.username = u.username " +
            "JOIN org_unit o ON o.id = uo.org_id AND o.type = '3' " +
            "WHERE c.teacher = ? " +
            "GROUP BY o.id, o.name " +
            "ORDER BY o.name";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, teacherRealname.trim());
            rs = ps.executeQuery();
            while (rs.next()) {
                OrgUnit o = new OrgUnit();
                o.setId(rs.getLong("id"));
                o.setName(rs.getString("name"));
                o.setType("3");
                o.setUserCount(rs.getInt("user_count"));
                list.add(o);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        } finally {
            DBUtil.close(rs, ps, conn);
        }
        return list;
    }

    private String normalizeAudience(String audience) {
        if ("student".equals(audience) || "teacher".equals(audience)) {
            return audience;
        }
        return "all";
    }

    private List<Notice> query(String sql) {
        List<Notice> list = new ArrayList<>();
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

    private List<Notice> queryWithParam(String sql, long id) {
        List<Notice> list = new ArrayList<>();
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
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

    private int count(String sql, String param) {
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            if (param != null) {
                ps.setString(1, param);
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

    private Notice map(ResultSet rs) throws SQLException {
        Notice n = new Notice();
        n.setId(rs.getLong("id"));
        n.setTitle(rs.getString("title"));
        n.setContent(rs.getString("content"));
        n.setPublisherUsername(rs.getString("publisher_username"));
        n.setPublisher(rs.getString("publisher"));
        n.setCreateTime(rs.getString("create_time"));
        n.setUpdateTime(rs.getString("update_time"));
        n.setStatus(rs.getString("status"));
        n.setPinned(rs.getInt("pinned") == 1);
        n.setAudience(rs.getString("audience"));
        long targetOrgId = rs.getLong("target_org_id");
        n.setTargetOrgId(rs.wasNull() ? null : targetOrgId);
        n.setTargetOrgName(rs.getString("target_org_name"));
        n.setExpireAt(rs.getString("expire_at"));
        n.setRecalled(rs.getInt("recalled") == 1);
        n.setRecalledAt(rs.getString("recalled_at"));
        n.setNoticeType(rs.getString("notice_type"));
        return n;
    }

    /** 绑定过期时间参数：为空写 NULL（长期有效），否则按 DATETIME 写入 */
    private void setExpire(PreparedStatement ps, int index, String expireAt) throws SQLException {
        if (expireAt == null || expireAt.trim().isEmpty()) {
            ps.setNull(index, java.sql.Types.TIMESTAMP);
        } else {
            String v = expireAt.trim();
            if (v.length() == 16) {
                v = v + ":00";
            }
            ps.setTimestamp(index, java.sql.Timestamp.valueOf(v));
        }
    }
}
