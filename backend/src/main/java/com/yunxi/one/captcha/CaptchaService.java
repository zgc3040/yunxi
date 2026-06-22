package com.yunxi.one.captcha;

import com.yunxi.one.common.security.RateLimitService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.GeneralPath;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import javax.imageio.ImageIO;

@Service
public class CaptchaService {

    private static final Logger log = LoggerFactory.getLogger(CaptchaService.class);
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String REDIS_PREFIX = "yunxi:captcha:";
    private static final String FAIL_PREFIX = "yunxi:captcha-fail:";
    private static final long CAPTCHA_TTL_SECONDS = 120;
    private static final int MAX_FAIL_ATTEMPTS = 8;
    private static final Duration FAIL_WINDOW = Duration.ofMinutes(10);
    private static final int TOLERANCE = 5;

    // Image dimensions
    private static final int BG_WIDTH = 320;
    private static final int BG_HEIGHT = 160;
    private static final int PIECE_W = 42;
    private static final int PIECE_H = 42;
    private static final int TAB_RADIUS = 10;

    private final StringRedisTemplate redisTemplate;
    private final RateLimitService rateLimitService;

    public CaptchaService(StringRedisTemplate redisTemplate, RateLimitService rateLimitService) {
        this.redisTemplate = redisTemplate;
        this.rateLimitService = rateLimitService;
    }

    public SliderCaptchaResult generate() throws IOException {
        // Random position for the puzzle piece (keep away from edges)
        int x = PIECE_W + RANDOM.nextInt(BG_WIDTH - PIECE_W * 3) + PIECE_W;
        int y = TAB_RADIUS + RANDOM.nextInt(BG_HEIGHT - PIECE_H - TAB_RADIUS * 2);

        // Generate background with random pattern
        BufferedImage bgImage = createBackground();
        // Create the puzzle piece shape
        GeneralPath pieceShape = createPieceShape(x, y);

        // Cut out the piece from background (make it transparent)
        BufferedImage bgWithHole = deepCopy(bgImage);
        Graphics2D gHole = bgWithHole.createGraphics();
        gHole.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        gHole.setComposite(AlphaComposite.Clear);
        gHole.fill(pieceShape);
        gHole.dispose();

        // Extract the puzzle piece image
        BufferedImage pieceImage = new BufferedImage(PIECE_W + TAB_RADIUS * 2, PIECE_H + TAB_RADIUS * 2,
                BufferedImage.TYPE_4BYTE_ABGR);
        Graphics2D gPiece = pieceImage.createGraphics();
        gPiece.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        // Clip to piece shape
        gPiece.translate(-(x - TAB_RADIUS), -(y - TAB_RADIUS));
        gPiece.setClip(pieceShape);
        gPiece.drawImage(bgImage, 0, 0, null);
        // Add slight darkening to distinguish piece
        gPiece.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, 0.2f));
        gPiece.setColor(new Color(0, 0, 0));
        gPiece.fillRect(x - TAB_RADIUS, y - TAB_RADIUS, PIECE_W + TAB_RADIUS * 2, PIECE_H + TAB_RADIUS * 2);
        // Draw piece border
        gPiece.setComposite(AlphaComposite.SrcOver);
        gPiece.setClip(null);
        gPiece.setStroke(new BasicStroke(1.5f));
        gPiece.setColor(new Color(255, 255, 255, 180));
        gPiece.draw(pieceShape);
        gPiece.dispose();

        // Store answer in Redis
        String captchaId = UUID.randomUUID().toString().replace("-", "");
        try {
            redisTemplate.opsForValue().set(REDIS_PREFIX + captchaId, String.valueOf(x),
                    CAPTCHA_TTL_SECONDS, TimeUnit.SECONDS);
        } catch (RuntimeException e) {
            log.warn("Redis unavailable for captcha storage");
        }

        // Encode images to base64
        String bgBase64 = "data:image/png;base64," + Base64.getEncoder().encodeToString(toPngBytes(bgWithHole));
        String pieceBase64 = "data:image/png;base64," + Base64.getEncoder().encodeToString(toPngBytes(pieceImage));

        return new SliderCaptchaResult(captchaId, bgBase64, pieceBase64, x, y);
    }

    public boolean verify(String captchaId, int userX, String clientIp) {
        if (captchaId == null) return false;

        if (clientIp != null && rateLimitService.isBlocked(FAIL_PREFIX + clientIp, MAX_FAIL_ATTEMPTS)) {
            return false;
        }

        String stored = null;
        try {
            stored = redisTemplate.opsForValue().get(REDIS_PREFIX + captchaId);
            redisTemplate.delete(REDIS_PREFIX + captchaId);
        } catch (RuntimeException e) {
            return false;
        }

        if (stored == null) return false;

        try {
            int correctX = Integer.parseInt(stored);
            boolean correct = Math.abs(userX - correctX) <= TOLERANCE;
            if (!correct && clientIp != null) {
                rateLimitService.tryAcquire(FAIL_PREFIX + clientIp, MAX_FAIL_ATTEMPTS, FAIL_WINDOW);
            }
            return correct;
        } catch (NumberFormatException e) {
            return false;
        }
    }

    public boolean isIpBlocked(String clientIp) {
        if (clientIp == null) return false;
        return rateLimitService.isBlocked(FAIL_PREFIX + clientIp, MAX_FAIL_ATTEMPTS);
    }

    public static boolean isMobileDevice(String userAgent) {
        if (userAgent == null) return false;
        String ua = userAgent.toLowerCase();
        return ua.contains("mobile") || ua.contains("android") || ua.contains("iphone")
                || ua.contains("ipad") || ua.contains("ipod") || ua.contains("webos")
                || ua.contains("blackberry") || ua.contains("windows phone");
    }

    private BufferedImage createBackground() {
        BufferedImage img = new BufferedImage(BG_WIDTH, BG_HEIGHT, BufferedImage.TYPE_3BYTE_BGR);
        Graphics2D g = img.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Random gradient background
        Color c1 = new Color(80 + RANDOM.nextInt(80), 100 + RANDOM.nextInt(80), 120 + RANDOM.nextInt(80));
        Color c2 = new Color(120 + RANDOM.nextInt(80), 140 + RANDOM.nextInt(80), 160 + RANDOM.nextInt(80));
        for (int i = 0; i < BG_HEIGHT; i++) {
            float ratio = (float) i / BG_HEIGHT;
            int r = (int) (c1.getRed() * (1 - ratio) + c2.getRed() * ratio);
            int gr = (int) (c1.getGreen() * (1 - ratio) + c2.getGreen() * ratio);
            int b = (int) (c1.getBlue() * (1 - ratio) + c2.getBlue() * ratio);
            g.setColor(new Color(r, gr, b));
            g.drawLine(0, i, BG_WIDTH, i);
        }

        // Draw random shapes for visual complexity
        for (int i = 0; i < 12; i++) {
            int rx = RANDOM.nextInt(BG_WIDTH);
            int ry = RANDOM.nextInt(BG_HEIGHT);
            int rw = 30 + RANDOM.nextInt(60);
            int rh = 20 + RANDOM.nextInt(40);
            g.setColor(new Color(RANDOM.nextInt(256), RANDOM.nextInt(256), RANDOM.nextInt(256),
                    30 + RANDOM.nextInt(60)));
            if (RANDOM.nextBoolean()) {
                g.fillOval(rx, ry, rw, rh);
            } else {
                g.fillRect(rx, ry, rw, rh);
            }
        }

        // Draw some lines
        for (int i = 0; i < 5; i++) {
            g.setColor(new Color(RANDOM.nextInt(256), RANDOM.nextInt(256), RANDOM.nextInt(256), 40 + RANDOM.nextInt(40)));
            g.setStroke(new BasicStroke(1 + RANDOM.nextFloat() * 2));
            g.drawLine(RANDOM.nextInt(BG_WIDTH), RANDOM.nextInt(BG_HEIGHT),
                    RANDOM.nextInt(BG_WIDTH), RANDOM.nextInt(BG_HEIGHT));
        }

        g.dispose();
        return img;
    }

    /**
     * Create a jigsaw puzzle piece shape (square with a circular tab on the right).
     */
    private GeneralPath createPieceShape(int x, int y) {
        GeneralPath path = new GeneralPath();
        // Start at top-left
        path.moveTo(x, y);
        // Top edge
        path.lineTo(x + PIECE_W, y);
        // Right tab (circle bulging out)
        path.curveTo(
                x + PIECE_W + TAB_RADIUS * 0.5f, y,
                x + PIECE_W + TAB_RADIUS * 1.5f, y + PIECE_H * 0.3f,
                x + PIECE_W + TAB_RADIUS, y + PIECE_H * 0.5f
        );
        path.curveTo(
                x + PIECE_W + TAB_RADIUS * 1.5f, y + PIECE_H * 0.7f,
                x + PIECE_W + TAB_RADIUS * 0.5f, y + PIECE_H,
                x + PIECE_W, y + PIECE_H
        );
        // Bottom edge
        path.lineTo(x, y + PIECE_H);
        // Left edge back to start
        path.closePath();
        return path;
    }

    private BufferedImage deepCopy(BufferedImage src) {
        BufferedImage copy = new BufferedImage(src.getWidth(), src.getHeight(), src.getType());
        Graphics2D g = copy.createGraphics();
        g.drawImage(src, 0, 0, null);
        g.dispose();
        return copy;
    }

    private byte[] toPngBytes(BufferedImage image) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        ImageIO.write(image, "png", baos);
        return baos.toByteArray();
    }

    public record SliderCaptchaResult(String captchaId, String bgImage, String pieceImage, int x, int y) {}
}
