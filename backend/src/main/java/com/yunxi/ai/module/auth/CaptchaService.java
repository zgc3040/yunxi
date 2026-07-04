package com.yunxi.ai.module.auth;

import com.yunxi.ai.module.auth.dto.CaptchaResponse;
import com.yunxi.ai.module.auth.store.CaptchaStore;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.UUID;

@Service
public class CaptchaService {

    private static final String CHARS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int WIDTH = 120;
    private static final int HEIGHT = 40;
    private static final long CAPTCHA_TTL_MILLIS = 5 * 60 * 1000L;

    private final SecureRandom random = new SecureRandom();
    private final CaptchaStore captchaStore;

    public CaptchaService(CaptchaStore captchaStore) {
        this.captchaStore = captchaStore;
    }

    public CaptchaResponse createCaptcha() {
        String code = randomCode();
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        captchaStore.save(captchaId, code, CAPTCHA_TTL_MILLIS);
        return new CaptchaResponse(captchaId, "data:image/png;base64," + renderBase64(code));
    }

    private String randomCode() {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < 4; i++) {
            builder.append(CHARS.charAt(random.nextInt(CHARS.length())));
        }
        return builder.toString();
    }

    private String renderBase64(String code) {
        try {
            BufferedImage image = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = image.createGraphics();
            graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            graphics.setColor(new Color(245, 247, 250));
            graphics.fillRect(0, 0, WIDTH, HEIGHT);

            for (int i = 0; i < 16; i++) {
                graphics.setColor(randomSoftColor());
                int x1 = random.nextInt(WIDTH);
                int y1 = random.nextInt(HEIGHT);
                int x2 = random.nextInt(WIDTH);
                int y2 = random.nextInt(HEIGHT);
                graphics.drawLine(x1, y1, x2, y2);
            }

            graphics.setFont(new Font("Arial", Font.BOLD, 28));
            for (int i = 0; i < code.length(); i++) {
                graphics.setColor(randomTextColor());
                int x = 16 + i * 24;
                int y = 29 + random.nextInt(5);
                graphics.drawString(String.valueOf(code.charAt(i)), x, y);
            }

            graphics.dispose();
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            ImageIO.write(image, "png", outputStream);
            return Base64.getEncoder().encodeToString(outputStream.toByteArray());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to render captcha", ex);
        }
    }

    private Color randomSoftColor() {
        return new Color(160 + random.nextInt(80), 160 + random.nextInt(80), 160 + random.nextInt(80));
    }

    private Color randomTextColor() {
        return new Color(40 + random.nextInt(90), 50 + random.nextInt(90), 80 + random.nextInt(90));
    }
}
