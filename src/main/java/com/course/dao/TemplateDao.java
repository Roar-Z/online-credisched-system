package com.course.dao;

import com.course.entity.NoticeTemplate;
import com.course.util.DBUtil;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/** 通知模板数据访问层（notice_template 表，新增表） */
public class TemplateDao {

    public List<NoticeTemplate> findAll() {
        String sql = "SELECT id, name, title, content, DATE_FORMAT(update_time, '%Y-%m-%d %H:%i') AS update_time " +
                "FROM notice_template ORDER BY id ASC";
        List<NoticeTemplate> list = new ArrayList<>();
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

    /** 查询同名模板编号（excludeId > 0 时排除自身），用于保存前去重提示 */
    public long findDuplicateId(String name, long excludeId) {
        String sql = "SELECT id FROM notice_template WHERE name = ? AND id <> ? LIMIT 1";
        Connection conn = null;
        PreparedStatement ps = null;
        ResultSet rs = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, name);
            ps.setLong(2, excludeId);
            rs = ps.executeQuery();
            return rs.next() ? rs.getLong(1) : 0L;
        } catch (SQLException e) {
            e.printStackTrace();
            return 0L;
        } finally {
            DBUtil.close(rs, ps, conn);
        }
    }

    public boolean add(String name, String title, String content) {
        String sql = "INSERT INTO notice_template (name, title, content) VALUES (?, ?, ?)";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, name);
            ps.setString(2, title);
            ps.setString(3, content);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    public boolean update(long id, String name, String title, String content) {
        String sql = "UPDATE notice_template SET name = ?, title = ?, content = ? WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setString(1, name);
            ps.setString(2, title);
            ps.setString(3, content);
            ps.setLong(4, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    public boolean delete(long id) {
        String sql = "DELETE FROM notice_template WHERE id = ?";
        Connection conn = null;
        PreparedStatement ps = null;
        try {
            conn = DBUtil.getConnection();
            ps = conn.prepareStatement(sql);
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        } finally {
            DBUtil.close(ps, conn);
        }
    }

    private NoticeTemplate map(ResultSet rs) throws SQLException {
        NoticeTemplate t = new NoticeTemplate();
        t.setId(rs.getLong("id"));
        t.setName(rs.getString("name"));
        t.setTitle(rs.getString("title"));
        t.setContent(rs.getString("content"));
        t.setUpdateTime(rs.getString("update_time"));
        return t;
    }
}
