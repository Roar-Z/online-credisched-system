package com.course.servlet;

import com.course.dao.NoticeDao;
import com.course.entity.Notice;
import com.course.entity.User;
import com.course.util.ApiUtil;
import com.course.util.Constants;
import com.course.util.LogUtil;

import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 顶部铃铛通知面板数据接口（仅学生 / 教师，管理员端不展示铃铛）。
 * <p>
 * GET  /notices/bell?page=1：分页返回当前账号可见通知（每页 5 条）、未读数、已读可清空数与分页信息；
 * POST /notices/bell action=delete&id=..：删除单条通知——收到的通知仅对当前账号隐藏（notice_delete），
 *      教师本人发送的班级通知则彻底删除（学生端与各通知页面同步消失）；
 * POST /notices/bell action=clearRead：一键清空全部已读的收到通知（不含教师本人发布的班级通知）。
 * 所有删除 / 清空都会落库，消息中心与通知公告页（NoticeDao.findVisible）同步不再展示。
 */
@WebServlet(urlPatterns = "/notices/bell", name = "NoticeBellServlet")
public class NoticeBellServlet extends HttpServlet {

    private static final int PAGE_SIZE = 5;

    private final NoticeDao noticeDao = new NoticeDao();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        handle(request, response, false);
    }

    @Override
    protected void doPost(HttpServletRequest request, HttpServletResponse response) throws IOException {
        request.setCharacterEncoding("UTF-8");
        handle(request, response, true);
    }

    private void handle(HttpServletRequest request, HttpServletResponse response, boolean post) throws IOException {
        response.setHeader("X-Content-Type-Options", "nosniff");

        User me = (User) request.getSession().getAttribute(Constants.SESSION_USER);
        if (me == null) {
            ApiUtil.write(response, ApiUtil.UNAUTHORIZED, "登录已失效，请重新登录", null);
            return;
        }
        // 管理员端不展示已读未读，也不展示铃铛，正常页面不会请求该接口
        if (me.isAdmin()) {
            ApiUtil.write(response, ApiUtil.FORBIDDEN, "当前账号不支持通知铃铛", null);
            return;
        }

        int page = parseInt(request.getParameter("page"), 1);
        try {
            if (post) {
                String action = trim(request.getParameter("action"));
                if ("delete".equals(action)) {
                    handleDelete(request, response, me, page);
                    return;
                }
                if ("clearRead".equals(action)) {
                    handleClearRead(response, me);
                    return;
                }
                ApiUtil.write(response, ApiUtil.BAD_REQUEST, "不支持的操作", null);
                return;
            }
            ApiUtil.write(response, ApiUtil.SUCCESS, "", buildStateData(me, page, null));
        } catch (Exception e) {
            e.printStackTrace();
            ApiUtil.write(response, ApiUtil.SERVER_ERROR, "服务暂时不可用，请稍后重试", null);
        }
    }

    /** 删除单条通知：收到的通知按账号隐藏；教师本人发布的班级通知彻底删除 */
    private void handleDelete(HttpServletRequest request, HttpServletResponse response, User me, int page)
            throws IOException {
        long id = parseLong(request.getParameter("id"), -1L);
        if (id <= 0) {
            ApiUtil.write(response, ApiUtil.BAD_REQUEST, "通知参数不正确", null);
            return;
        }
        // 仅在当前账号可见范围内查找，防止拼参数删除他人通知
        List<Notice> visible = noticeDao.findVisible(me);
        Notice target = null;
        for (Notice n : visible) {
            if (n.getId() == id) {
                target = n;
                break;
            }
        }
        if (target == null) {
            ApiUtil.write(response, ApiUtil.NOT_FOUND, "通知不存在或已删除", null);
            return;
        }
        boolean teacher = "1".equals(me.getRole());
        boolean own = teacher && !target.isSystem() && me.getUsername().equals(target.getPublisherUsername());
        if (own) {
            // 教师本人发布的班级通知：彻底删除（学生端、消息中心、通知公告同步消失）
            if (!noticeDao.delete(id)) {
                ApiUtil.write(response, ApiUtil.SERVER_ERROR, "删除失败，请稍后重试", null);
                return;
            }
            LogUtil.record(me, Constants.LOG_DELETE_NOTICE, target.getTitle(),
                    "从通知铃铛删除本人发送的班级通知", request);
        } else {
            // 收到的通知：写入 notice_delete 仅对当前账号隐藏，不影响其他账号与原通知
            if (!noticeDao.hideForUser(id, me.getUsername())) {
                ApiUtil.write(response, ApiUtil.SERVER_ERROR, "删除失败，请稍后重试", null);
                return;
            }
        }
        List<Long> removedIds = new ArrayList<Long>();
        removedIds.add(id);
        ApiUtil.write(response, ApiUtil.SUCCESS, "已删除通知", buildStateData(me, page, removedIds));
    }

    /** 一键清空全部已读的收到通知（教师本人发布的班级通知不计入、不删除） */
    private void handleClearRead(HttpServletResponse response, User me) throws IOException {
        List<Notice> visible = noticeDao.findVisible(me);
        Set<Long> reads = noticeDao.findReadIds(me.getUsername());
        boolean teacher = "1".equals(me.getRole());
        List<Long> clearedIds = new ArrayList<Long>();
        for (Notice n : visible) {
            boolean own = teacher && !n.isSystem() && me.getUsername().equals(n.getPublisherUsername());
            if (own || !reads.contains(n.getId())) {
                continue;
            }
            if (noticeDao.hideForUser(n.getId(), me.getUsername())) {
                clearedIds.add(n.getId());
            }
        }
        String msg = clearedIds.isEmpty() ? "没有已读通知可清空" : "已清空 " + clearedIds.size() + " 条已读通知";
        ApiUtil.write(response, ApiUtil.SUCCESS, msg, buildStateData(me, 1, clearedIds));
    }

    /**
     * 组装面板状态数据（作为统一响应里 data 字段的 JSON 片段）。
     *
     * @param removedIds 本次操作从列表中移除的通知编号（用于同步页面上的通知卡片），无则省略
     */
    private String buildStateData(User me, int page, List<Long> removedIds) {
        boolean teacher = "1".equals(me.getRole());
        List<Notice> visible = noticeDao.findVisible(me);
        // 铃铛只展示「收到」的通知：教师本人发布的班级通知不在铃铛内展示（在消息中心 / 通知公告查看与管理）
        List<Notice> all = new ArrayList<Notice>();
        for (Notice n : visible) {
            boolean own = teacher && !n.isSystem() && me.getUsername().equals(n.getPublisherUsername());
            if (own) {
                continue;
            }
            all.add(n);
        }
        Set<Long> reads = noticeDao.findReadIds(me.getUsername());

        int unread = 0;
        int readCount = 0;
        for (Notice n : all) {
            boolean read = reads.contains(n.getId());
            if (read) {
                readCount++;
            } else if (!n.isExpired() && !n.isRecalled()) {
                unread++;
            }
        }

        int total = all.size();
        int totalPages = Math.max(1, (total + PAGE_SIZE - 1) / PAGE_SIZE);
        if (page < 1) {
            page = 1;
        }
        if (page > totalPages) {
            page = totalPages;
        }
        int from = (page - 1) * PAGE_SIZE;
        int to = Math.min(total, from + PAGE_SIZE);

        StringBuilder sb = new StringBuilder(512);
        sb.append('{');
        if (removedIds != null) {
            sb.append("\"removedIds\":[");
            for (int i = 0; i < removedIds.size(); i++) {
                if (i > 0) {
                    sb.append(',');
                }
                sb.append(removedIds.get(i).longValue());
            }
            sb.append("],");
        }
        sb.append("\"page\":").append(page)
          .append(",\"size\":").append(PAGE_SIZE)
          .append(",\"total\":").append(total)
          .append(",\"totalPages\":").append(totalPages)
          .append(",\"unread\":").append(unread)
          .append(",\"readCount\":").append(readCount)
          .append(",\"teacher\":").append(teacher)
          .append(",\"items\":[");

        for (int i = from; i < to; i++) {
            if (i > from) {
                sb.append(',');
            }
            Notice n = all.get(i);
            boolean read = reads.contains(n.getId());
            String ct = n.getCreateTime();
            String time = ct == null ? "" : (ct.length() >= 16 ? ct.substring(5, 16) : ct);
            sb.append("{\"id\":").append(n.getId())
              .append(",\"title\":").append(json(n.getTitle()))
              .append(",\"content\":").append(json(n.getContent()))
              .append(",\"publisher\":").append(json(n.getPublisher()))
              .append(",\"time\":").append(json(time))
              .append(",\"audienceLabel\":").append(json(n.getAudienceLabel()))
              .append(",\"read\":").append(read)
              .append(",\"own\":false")
              .append(",\"expired\":").append(n.isExpired())
              .append(",\"recalled\":").append(n.isRecalled())
              .append(",\"pinned\":").append(n.isPinned())
              .append('}');
        }
        sb.append("]}");
        return sb.toString();
    }

    /** 最小 JSON 字符串转义：引号 / 反斜杠 / 控制字符 */
    private String json(String s) {
        if (s == null) {
            return "\"\"";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
        sb.append('"');
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        sb.append('"');
        return sb.toString();
    }

    private int parseInt(String raw, int fallback) {
        try {
            return Integer.parseInt(raw == null ? "" : raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private long parseLong(String raw, long fallback) {
        try {
            return Long.parseLong(raw == null ? "" : raw.trim());
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private String trim(String s) {
        return s == null ? "" : s.trim();
    }
}
