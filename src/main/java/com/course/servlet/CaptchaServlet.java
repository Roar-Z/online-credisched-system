package com.course.servlet;

import com.course.util.Constants;

import javax.imageio.ImageIO;
import javax.servlet.ServletException;
import javax.servlet.annotation.WebServlet;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.geom.QuadCurve2D;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.security.SecureRandom;

/**
 * 图形验证码 Servlet（纯 JDK 实现）
 * <p>
 * 用 BufferedImage + Graphics2D + ImageIO 直接输出 PNG，不引入任何第三方库。
 * 生成四位数字验证码，文本写入 Session；学生端与教师端共用同一个登录页，
 * 因此一次校验覆盖两种身份，不分成两个验证码。
 * <p>
 * 每次请求都由 SecureRandom 重新生成：数字内容、字体大小、旋转/倾斜角度、
 * 横向位置、字符颜色、背景纹理、曲线干扰线与噪点全部随机，刷新一次换一张。
 */
@WebServlet(urlPatterns = "/captcha", name = "CaptchaServlet")
public class CaptchaServlet extends HttpServlet {

    static {
        // 服务器端绘图不需要显示设备，避免部分无 GUI 环境报错
        System.setProperty("java.awt.headless", "true");
    }

    private static final int WIDTH = 112;
    private static final int HEIGHT = 38;
    private static final char[] DIGITS = "0123456789".toCharArray();

    /* 深色系字符颜色：保证可读的同时让每一位的颜色都不同、更自然 */
    private static final Color[] INK_COLORS = {
            new Color(0x1A, 0x54, 0x90),  // 主题蓝
            new Color(0x8E, 0x44, 0xAD),  // 紫
            new Color(0xB0, 0x4A, 0x2B),  // 赭红
            new Color(0x1F, 0x6B, 0x52),  // 墨绿
            new Color(0x2B, 0x3A, 0x4A)   // 深蓝灰
    };

    /* 少量淡彩噪点：让背景不再只有灰阶，又不抢数字 */
    private static final int[][] NOISE_COLORS = {
            {214, 228, 240}, {226, 238, 228}, {240, 228, 218}, {232, 224, 242}
    };

    private final SecureRandom random = new SecureRandom();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws ServletException, IOException {
        // 验证码图片禁止缓存，点击刷新时浏览器不会拿到旧图
        response.setContentType("image/png");
        response.setHeader("Cache-Control", "no-store, no-cache, must-revalidate");
        response.setHeader("Pragma", "no-cache");
        response.setDateHeader("Expires", 0);

        StringBuilder code = new StringBuilder(4);
        BufferedImage image = render(code);

        HttpSession session = request.getSession();
        session.setAttribute(Constants.CAPTCHA_CODE, code.toString());

        ImageIO.write(image, "png", response.getOutputStream());
    }

    /** 按当前规则绘制验证码图，并把生成的文本写回 code；同时用于本地预览 */
    BufferedImage render(StringBuilder code) {
        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // 浅灰渐变底 + 淡斜纹：比纯白更像真实验证码，但仍和登录页克制风格协调
        GradientPaint bg = new GradientPaint(0, 0, new Color(250, 251, 253),
                                             WIDTH, HEIGHT, new Color(240, 244, 248));
        g.setPaint(bg);
        g.fillRect(0, 0, WIDTH, HEIGHT);

        g.setStroke(new BasicStroke(1f));
        int stripeCount = 4 + random.nextInt(3);
        for (int i = 0; i < stripeCount; i++) {
            int x = random.nextInt(WIDTH);
            g.setColor(new Color(226, 232, 238));
            g.drawLine(x, 0, x - 12, HEIGHT);
        }
        g.setColor(new Color(228, 233, 238));
        g.drawRect(0, 0, WIDTH - 1, HEIGHT - 1);

        // 干扰线：直线 + 曲线混合，数量增加，部分穿过字符区
        int lineCount = 6 + random.nextInt(4);
        for (int i = 0; i < lineCount; i++) {
            g.setStroke(new BasicStroke(0.7f + random.nextFloat() * 0.6f));
            g.setColor(randomColor(155, 210));
            int x1 = random.nextInt(WIDTH);
            int y1 = random.nextInt(HEIGHT);
            int x2 = random.nextInt(WIDTH);
            int y2 = random.nextInt(HEIGHT);
            if (random.nextBoolean()) {
                int cx = (x1 + x2) / 2 + random.nextInt(21) - 10;
                int cy = (y1 + y2) / 2 + random.nextInt(17) - 8;
                g.draw(new QuadCurve2D.Double(x1, y1, cx, cy, x2, y2));
            } else {
                g.drawLine(x1, y1, x2, y2);
            }
        }

        // 四位数字：内容、字体、旋转/倾斜、位置、颜色全部随机
        int step = 23;              // 字符基准间距
        int startX = 13;            // 起始横坐标
        for (int i = 0; i < 4; i++) {
            char ch = DIGITS[random.nextInt(DIGITS.length)];
            code.append(ch);

            g.setColor(INK_COLORS[random.nextInt(INK_COLORS.length)]);
            int fontSize = 19 + random.nextInt(5);
            g.setFont(new Font("Arial", Font.BOLD, fontSize));

            // 每位单独旋转 -16° ~ 16°，再加轻微剪切倾斜，避免模板感
            double angle = (random.nextDouble() - 0.5) * 32;
            double shear = (random.nextDouble() - 0.5) * 0.18;
            int x = startX + i * step + random.nextInt(4);
            int y = 27 + random.nextInt(5);
            AffineTransform old = g.getTransform();
            AffineTransform at = new AffineTransform();
            at.translate(x, y);
            at.rotate(Math.toRadians(angle));
            at.shear(shear, 0);
            at.translate(-x, -y);
            g.setTransform(at);
            g.drawString(String.valueOf(ch), x, y);
            g.setTransform(old);
        }

        // 前景噪点：灰点为主，少量淡彩点；密度提高但数字仍清晰可读
        int dotCount = 55 + random.nextInt(26);
        for (int i = 0; i < dotCount; i++) {
            g.setColor(randomNoiseColor());
            int size = random.nextInt(3) == 0 ? 2 : 1;
            g.fillRect(random.nextInt(WIDTH), random.nextInt(HEIGHT), size, size);
        }

        // 1～2 条浅色前景短线压在字符上，增强干扰观感但不遮挡识别
        int fgLines = 1 + random.nextInt(2);
        g.setStroke(new BasicStroke(0.8f));
        for (int i = 0; i < fgLines; i++) {
            g.setColor(randomColor(180, 220));
            g.drawLine(random.nextInt(WIDTH), 12 + random.nextInt(18),
                       random.nextInt(WIDTH), 12 + random.nextInt(18));
        }
        g.dispose();
        return image;
    }

    /** 噪点颜色：大部分是灰色，少量淡彩，避免背景只有灰阶 */
    private Color randomNoiseColor() {
        if (random.nextInt(6) == 0) {
            int[] c = NOISE_COLORS[random.nextInt(NOISE_COLORS.length)];
            return new Color(c[0], c[1], c[2]);
        }
        return randomColor(150, 215);
    }

    /** 生成指定明度区间内的灰色，用于干扰线与噪点 */
    private Color randomColor(int min, int max) {
        int range = max - min;
        int v = min + random.nextInt(range);
        return new Color(v, v, v);
    }
}
