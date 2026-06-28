package com.yunxi.one.bind;

import com.yunxi.one.bind.domain.BindScene;
import com.yunxi.one.bind.domain.BindStatus;
import com.yunxi.one.bind.domain.UserWechatBind;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import static com.yunxi.one.common.util.DateTimeUtils.toOffsetDateTime;

import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Component
public class BindStore {

    private final JdbcTemplate jdbcTemplate;
    private final RowMapper<BindScene> sceneRowMapper = (rs, rowNum) -> {
        BindScene scene = new BindScene(rs.getString("scene_id"), rs.getLong("user_id"), rs.getLong("role_id"),
                toOffsetDateTime(rs.getTimestamp("created_at")), toOffsetDateTime(rs.getTimestamp("expires_at")));
        scene.setStatus(BindStatus.valueOf(rs.getString("status")));
        scene.setWechatOpenid(rs.getString("wechat_openid"));
        scene.setBoundAt(toOffsetDateTime(rs.getTimestamp("bound_at")));
        scene.setMessage(rs.getString("message"));
        return scene;
    };
    private final RowMapper<UserWechatBind> bindRowMapper = (rs, rowNum) -> new UserWechatBind(
            rs.getLong("user_id"), rs.getString("wechat_openid"), rs.getLong("role_id"),
            rs.getString("bind_scene_id"), toOffsetDateTime(rs.getTimestamp("bound_at")));
    private final RowMapper<WechatILinkAccount> ilinkAccountRowMapper = (rs, rowNum) -> new WechatILinkAccount(
            rs.getLong("user_id"), rs.getLong("role_id"), rs.getString("account_id"),
            rs.getString("ilink_user_id"), rs.getString("bot_token"), rs.getString("base_url"),
            rs.getString("qrcode_ticket"), rs.getString("bind_scene_id"), toOffsetDateTime(rs.getTimestamp("bound_at")));

    public BindStore(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<BindScene> findScene(String sceneId) {
        return jdbcTemplate.query("SELECT * FROM bind_scene WHERE scene_id = ? LIMIT 1", sceneRowMapper, sceneId)
                .stream()
                .findFirst();
    }

    public Optional<BindScene> findLatestScene(Long userId) {
        return jdbcTemplate.query("""
                        SELECT * FROM bind_scene
                        WHERE user_id = ?
                        ORDER BY created_at DESC
                        LIMIT 1
                        """, sceneRowMapper, userId)
                .stream()
                .findFirst();
    }

    public void saveScene(BindScene scene) {
        jdbcTemplate.update("""
                INSERT INTO bind_scene(scene_id, user_id, role_id, status, wechat_openid, message,
                    created_at, expires_at, bound_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                ON DUPLICATE KEY UPDATE
                    status = VALUES(status),
                    wechat_openid = VALUES(wechat_openid),
                    message = VALUES(message),
                    expires_at = VALUES(expires_at),
                    bound_at = VALUES(bound_at)
                """, scene.getSceneId(), scene.getUserId(), scene.getRoleId(), scene.getStatus().name(),
                scene.getWechatOpenid(), scene.getMessage(), toTimestamp(scene.getCreatedAt()),
                toTimestamp(scene.getExpiresAt()), toTimestamp(scene.getBoundAt()));
        recordBindLog(scene);
    }

    public void saveBind(UserWechatBind bind) {
        jdbcTemplate.update("UPDATE user_wechat_bind SET status = 0 WHERE user_id = ? OR wechat_openid = ?",
                bind.getUserId(), bind.getWechatOpenid());
        jdbcTemplate.update("""
                INSERT INTO user_wechat_bind(user_id, wechat_openid, role_id, bind_scene_id, status, bound_at)
                VALUES (?, ?, ?, ?, 1, ?)
                ON DUPLICATE KEY UPDATE
                    user_id = VALUES(user_id),
                    wechat_openid = VALUES(wechat_openid),
                    role_id = VALUES(role_id),
                    status = 1,
                    bound_at = VALUES(bound_at)
                """, bind.getUserId(), bind.getWechatOpenid(), bind.getRoleId(), bind.getSceneId(),
                toTimestamp(bind.getBoundAt()));
    }

    public void saveWechatILinkAccount(Long userId, Long roleId, String accountId, String ilinkUserId,
                                       String botToken, String baseUrl, String qrcodeTicket, String sceneId,
                                       OffsetDateTime boundAt) {
        jdbcTemplate.update("UPDATE user_wechat_ilink_account SET status = 0 WHERE user_id = ? OR account_id = ?",
                userId, accountId);
        jdbcTemplate.update("""
                INSERT INTO user_wechat_ilink_account(user_id, role_id, account_id, ilink_user_id, bot_token,
                    base_url, qrcode_ticket, bind_scene_id, status, bound_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, ?)
                ON DUPLICATE KEY UPDATE
                    user_id = VALUES(user_id),
                    role_id = VALUES(role_id),
                    ilink_user_id = VALUES(ilink_user_id),
                    bot_token = VALUES(bot_token),
                    base_url = VALUES(base_url),
                    qrcode_ticket = VALUES(qrcode_ticket),
                    bind_scene_id = VALUES(bind_scene_id),
                    status = 1,
                    bound_at = VALUES(bound_at)
                """, userId, roleId, accountId, ilinkUserId, botToken, baseUrl, qrcodeTicket, sceneId,
                toTimestamp(boundAt));
    }

    @Transactional
    public void saveConfirmedBinding(BindScene scene, String accountId, String ilinkUserId,
                                     String botToken, String baseUrl, String qrcodeTicket,
                                     OffsetDateTime boundAt) {
        saveBind(new UserWechatBind(scene.getUserId(), accountId, scene.getRoleId(), scene.getSceneId(), boundAt));
        saveWechatILinkAccount(scene.getUserId(), scene.getRoleId(), accountId, ilinkUserId,
                botToken, baseUrl, qrcodeTicket, scene.getSceneId(), boundAt);
    }

    public Optional<UserWechatBind> findBindByWechatOpenid(String wechatOpenid) {
        return jdbcTemplate.query("""
                        SELECT * FROM user_wechat_bind
                        WHERE wechat_openid = ? AND status = 1
                        ORDER BY id DESC
                        LIMIT 1
                        """, bindRowMapper, wechatOpenid)
                .stream()
                .findFirst();
    }

    public Optional<UserWechatBind> findBindByUserId(Long userId) {
        return jdbcTemplate.query("""
                        SELECT * FROM user_wechat_bind
                        WHERE user_id = ? AND status = 1
                        ORDER BY id DESC
                        LIMIT 1
                        """, bindRowMapper, userId)
                .stream()
                .findFirst();
    }

    /**
     * Check if user has ever bound a specific role (active or inactive).
     * Returns: "ACTIVE" if currently bound, "INACTIVE" if previously bound but unbound, null if never bound.
     */
    public String findBindStatusForUserRole(Long userId, Long roleId) {
        // Check active binding first
        Integer activeCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_wechat_bind WHERE user_id = ? AND role_id = ? AND status = 1",
                Integer.class, userId, roleId);
        if (activeCount != null && activeCount > 0) return "ACTIVE";
        // Check inactive (previously bound)
        Integer inactiveCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM user_wechat_bind WHERE user_id = ? AND role_id = ? AND status = 0",
                Integer.class, userId, roleId);
        if (inactiveCount != null && inactiveCount > 0) return "INACTIVE";
        return null;
    }

    public Optional<WechatILinkAccount> findWechatILinkAccount(String accountId) {
        return jdbcTemplate.query("""
                        SELECT * FROM user_wechat_ilink_account
                        WHERE account_id = ? AND status = 1
                        ORDER BY id DESC
                        LIMIT 1
                        """, ilinkAccountRowMapper, accountId)
                .stream()
                .findFirst();
    }

    public List<WechatILinkAccount> listActiveWechatILinkAccounts() {
        return jdbcTemplate.query("""
                        SELECT * FROM user_wechat_ilink_account
                        WHERE status = 1
                        ORDER BY id ASC
                        """, ilinkAccountRowMapper);
    }

    @Transactional
    public void unbind(Long userId) {
        // Deactivate all binds for this user
        jdbcTemplate.update("UPDATE user_wechat_bind SET status = 0 WHERE user_id = ? AND status = 1", userId);
        // Deactivate all iLink accounts for this user
        jdbcTemplate.update("UPDATE user_wechat_ilink_account SET status = 0 WHERE user_id = ? AND status = 1", userId);
    }

    public List<WechatILinkAccount> findActiveAccountsByUserId(Long userId) {
        return jdbcTemplate.query("""
                        SELECT * FROM user_wechat_ilink_account
                        WHERE user_id = ? AND status = 1
                        ORDER BY id ASC
                        """, ilinkAccountRowMapper, userId);
    }

    private void recordBindLog(BindScene scene) {
        jdbcTemplate.update("""
                INSERT INTO bind_log(scene_id, user_id, wechat_openid, role_id, status, message)
                VALUES (?, ?, ?, ?, ?, ?)
                """, scene.getSceneId(), scene.getUserId(), scene.getWechatOpenid(), scene.getRoleId(),
                scene.getStatus().name(), scene.getMessage());
    }

    private static Timestamp toTimestamp(OffsetDateTime dateTime) {
        return dateTime == null ? null : Timestamp.from(dateTime.toInstant());
    }

    public record WechatILinkAccount(Long userId, Long roleId, String accountId, String ilinkUserId, String botToken,
                                     String baseUrl, String qrcodeTicket, String sceneId, OffsetDateTime boundAt) {
    }
}
