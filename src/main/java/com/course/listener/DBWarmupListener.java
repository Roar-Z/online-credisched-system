package com.course.listener;

import com.course.util.DBUtil;

import javax.servlet.ServletContextEvent;
import javax.servlet.ServletContextListener;
import java.sql.Connection;

/**
 * 应用启动预热监听器。
 * <p>
 * 背景：DBUtil 内部用静态块懒加载连接池，若不在启动时主动触发，
 * 第一次登录会同时承担"加载驱动 + 预建 initialSize 个物理连接"的开销，
 * 实测约 2 秒，用户会明显感到卡顿。
 * <p>
 * 做法：容器启动时取一个连接再归还，强制完成 DBUtil 静态初始化，
 * 把这部分耗时挪到 Tomcat 启动阶段。之后每次登录直接复用现成连接。
 */
public class DBWarmupListener implements ServletContextListener {

    @Override
    public void contextInitialized(ServletContextEvent sce) {
        long t0 = System.currentTimeMillis();
        try {
            Connection conn = DBUtil.getConnection();
            DBUtil.close(conn);
            System.out.println("[DBWarmup] connection pool ready in "
                    + (System.currentTimeMillis() - t0) + " ms");
        } catch (Exception e) {
            System.err.println("[DBWarmup] init failed: " + e.getMessage());
        }
    }

    @Override
    public void contextDestroyed(ServletContextEvent sce) {
        // 连接池随 Web 应用卸载由容器回收，无需额外处理
    }
}
