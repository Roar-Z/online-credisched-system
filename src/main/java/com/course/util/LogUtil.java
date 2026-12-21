package com.course.util;

import com.course.dao.OperationLogDao;
import com.course.entity.User;

import javax.servlet.http.HttpServletRequest;

/**
 * 操作日志工具（公共模块）
 * 把"取登录人 + 取来源 IP + 写日志"收敛成一行调用，避免 Servlet 重复代码。
 */
public final class LogUtil {

    private static final OperationLogDao LOG_DAO = new OperationLogDao();

    private LogUtil() {
    }

    /** 记录一条教师敏感操作；未登录时不写日志 */
    public static void record(User user, String action, String target, String detail,
                              HttpServletRequest request) {
        if (user == null) {
            return;
        }
        LOG_DAO.write(user, action, target, detail, clientIp(request));
    }

    /** 获取来源 IP，兼容反向代理；取不到时回退到 RemoteAddr */
    public static String clientIp(HttpServletRequest request) {
        if (request == null) {
            return "";
        }
        String ip = request.getHeader("X-Forwarded-For");
        if (ip != null && !ip.trim().isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.split(",")[0].trim();
        }
        ip = request.getHeader("X-Real-IP");
        if (ip != null && !ip.trim().isEmpty() && !"unknown".equalsIgnoreCase(ip)) {
            return ip.trim();
        }
        return request.getRemoteAddr() == null ? "" : request.getRemoteAddr();
    }
}
