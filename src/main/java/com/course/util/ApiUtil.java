package com.course.util;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.io.PrintWriter;

/**
 * 异步接口（AJAX / fetch）统一响应格式：{"code":200,"msg":"操作成功","data":{...}}。
 * <p>
 * 约定：
 * 1. HTTP 状态码统一 200，业务结果由 code 表达，前端只需解析一次 JSON；
 * 2. msg 始终是可直接展示给用户的中文提示，不包含 SQL、堆栈等内部信息；
 * 3. data 为业务数据（JSON 片段），无数据时为 null；
 * 4. code 取值：200 成功 / 400 参数或业务校验不通过 / 401 未登录或登录失效 /
 *    403 无权限 / 404 资源不存在 / 409 业务冲突（重复、冲突、已满等）/ 500 系统异常。
 * <p>
 * 页面表单提交（非 AJAX）仍沿用「Session 提示 + 重定向」或跳转 error.jsp 的方式。
 */
public final class ApiUtil {

    /** 成功 */
    public static final int SUCCESS = 200;
    /** 参数校验失败 / 业务规则不允许 */
    public static final int BAD_REQUEST = 400;
    /** 未登录或登录已失效 */
    public static final int UNAUTHORIZED = 401;
    /** 已登录但当前账号无权操作 */
    public static final int FORBIDDEN = 403;
    /** 目标资源不存在 */
    public static final int NOT_FOUND = 404;
    /** 业务冲突：重复、时间冲突、名额已满等 */
    public static final int CONFLICT = 409;
    /** 系统异常 */
    public static final int SERVER_ERROR = 500;

    private ApiUtil() {
    }

    /** 判断是否为异步请求（前端 fetch 统一带 X-Requested-With: XMLHttpRequest） */
    public static boolean isAjax(HttpServletRequest request) {
        return "XMLHttpRequest".equalsIgnoreCase(request.getHeader("X-Requested-With"));
    }

    /** 组装统一响应 JSON，dataJson 传 null 表示无业务数据 */
    public static String json(int code, String msg, String dataJson) {
        StringBuilder sb = new StringBuilder(96);
        sb.append("{\"code\":").append(code)
          .append(",\"msg\":\"").append(escape(msg)).append('"')
          .append(",\"data\":")
          .append(dataJson == null || dataJson.trim().isEmpty() ? "null" : dataJson.trim())
          .append('}');
        return sb.toString();
    }

    /** 直接向响应写入统一 JSON（Content-Type: application/json;charset=UTF-8） */
    public static void write(HttpServletResponse response, int code, String msg, String dataJson)
            throws IOException {
        response.setContentType("application/json;charset=UTF-8");
        response.setCharacterEncoding("UTF-8");
        response.setHeader("Cache-Control", "no-store");
        PrintWriter out = response.getWriter();
        out.write(json(code, msg, dataJson));
        out.flush();
    }

    /** JSON 字符串转义：引号、反斜杠、控制字符与尖括号 */
    public static String escape(String s) {
        if (s == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(s.length() + 16);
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
                case '<':
                    sb.append("\\u003c");
                    break;
                case '>':
                    sb.append("\\u003e");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
            }
        }
        return sb.toString();
    }
}
