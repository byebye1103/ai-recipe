package com.byebye0316.common.utils;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.AffineTransform;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.Base64;
import javax.imageio.ImageIO;

/** 生成简单图形验证码：4 位大写字母/数字 + 干扰线。 */
public final class CaptchaUtil {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;

    private CaptchaUtil() {
    }

    public static Captcha generate() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            text.append(CHARS.charAt(RANDOM.nextInt(CHARS.length())));
        }

        BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setColor(new Color(245, 247, 250));
        graphics.fillRect(0, 0, WIDTH, HEIGHT);

        for (int i = 0; i < 6; i++) {
            graphics.setColor(randomColor(120, 220));
            graphics.drawLine(
                    RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT),
                    RANDOM.nextInt(WIDTH), RANDOM.nextInt(HEIGHT)
            );
        }

        char[] chars = text.toString().toCharArray();
        for (int i = 0; i < chars.length; i++) {
            graphics.setColor(randomColor(20, 130));
            graphics.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 24));
            AffineTransform original = graphics.getTransform();
            graphics.rotate((RANDOM.nextDouble() - 0.5) * 0.35, 18 + i * 24, 24);
            graphics.drawString(String.valueOf(chars[i]), 14 + i * 25, 29);
            graphics.setTransform(original);
        }
        graphics.dispose();

        try (ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", output);
            return new Captcha(text.toString(), "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray()));
        } catch (IOException exception) {
            throw new IllegalStateException("生成验证码失败", exception);
        }
    }

    private static Color randomColor(int min, int max) {
        return new Color(
                min + RANDOM.nextInt(max - min),
                min + RANDOM.nextInt(max - min),
                min + RANDOM.nextInt(max - min)
        );
    }

    public record Captcha(String code, String image) {
    }
}
