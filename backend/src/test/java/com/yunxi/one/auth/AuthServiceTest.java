package com.yunxi.one.auth;

import com.yunxi.one.admin.platform.AdminPlatformConfigService;
import com.yunxi.one.auth.domain.AuthSession;
import com.yunxi.one.auth.domain.SmsCodeEntry;
import com.yunxi.one.auth.domain.UserAccount;
import com.yunxi.one.auth.domain.UserQuota;
import com.yunxi.one.auth.dto.AdminLoginResponse;
import com.yunxi.one.auth.dto.LoginResponse;
import com.yunxi.one.auth.dto.SendSmsCodeResponse;
import com.yunxi.one.common.api.BusinessException;
import com.yunxi.one.common.security.UserRole;
import com.yunxi.one.common.security.RateLimitService;
import com.yunxi.one.invitation.InvitationService;
import com.yunxi.one.platform.MailService;
import com.yunxi.one.sms.SmsScene;
import com.yunxi.one.sms.SmsSendResult;
import com.yunxi.one.sms.SmsSender;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.reset;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    private static final String PHONE = "19912916510";

    @Mock
    private AuthStore store;
    @Mock
    private InvitationService invitationService;
    @Mock
    private AdminPlatformConfigService platformConfigService;
    @Mock
    private SmsSender smsSender;
    @Mock
    private RateLimitService rateLimitService;
    @Mock
    private MailService mailService;

    private AuthService authService;

    @BeforeEach
    void setUp() {
        AuthProperties properties = new AuthProperties();
        properties.getAuth().setAdminPassword("strong-admin-password");
        properties.getSms().setResendIntervalSeconds(60);
        properties.getSms().setDailySendLimit(10);
        properties.getQuota().setDefaultTotal(20);

        UserAccount admin = user(1L, null, "admin", UserRole.ADMIN, "Admin");
        when(store.ensureAdminUser(eq("admin"), anyString(), any(OffsetDateTime.class))).thenReturn(admin);
        lenient().when(platformConfigService.getIntConfig(eq("membership"), eq("freeTrialQuota"), anyInt()))
                .thenAnswer(invocation -> invocation.getArgument(2));
        lenient().when(rateLimitService.tryAcquire(anyString(), anyInt(), any())).thenReturn(true);

        authService = new AuthService(properties, store, invitationService, platformConfigService, smsSender,
                rateLimitService, mailService);
    }

    @Test
    void sendSmsCodePersistsMockCodeAndReturnsDebugCode() {
        when(store.findLastSmsSentAt(eq(PHONE), any())).thenReturn(Optional.empty());
        when(store.getDailySmsCount(eq(PHONE), any(LocalDate.class))).thenReturn(0);
        when(smsSender.codeExpireSeconds()).thenReturn(300);
        when(smsSender.isMockProvider()).thenReturn(true);
        when(smsSender.sendCode(anyString(), anyString(), any())).thenReturn(SmsSendResult.mock("123456"));

        SendSmsCodeResponse response = authService.sendSmsCode(PHONE);

        assertThat(response.getExpiresIn()).isEqualTo(300);
        assertThat(response.getRetryAfter()).isEqualTo(60);
        assertThat(response.getDebugCode()).isEqualTo("123456");
        ArgumentCaptor<SmsCodeEntry> codeCaptor = ArgumentCaptor.forClass(SmsCodeEntry.class);
        verify(store).saveSmsCode(codeCaptor.capture(), any(OffsetDateTime.class));
        assertThat(codeCaptor.getValue().getPhone()).isEqualTo(PHONE);
        assertThat(codeCaptor.getValue().getCode()).isEqualTo("123456");
    }

    @Test
    void sendSmsCodeRejectsFrequentRequest() {
        when(store.findLastSmsSentAt(eq(PHONE), any())).thenReturn(Optional.of(OffsetDateTime.now().minusSeconds(10)));

        assertThatThrownBy(() -> authService.sendSmsCode(PHONE))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(40013);
    }

    @Test
    void loginCreatesUserSessionAndQuotaForNewPhoneUser() {
        UserAccount user = user(2L, PHONE, null, UserRole.USER, "用户6510");
        UserQuota quota = new UserQuota(2L, 20, 0, 20);
        when(store.findSmsCode(eq(PHONE), any())).thenReturn(Optional.of(new SmsCodeEntry(PHONE, "123456",
                SmsScene.LOGIN_REGISTER, OffsetDateTime.now().plusMinutes(5))));
        when(store.findUserByPhone(PHONE)).thenReturn(Optional.empty());
        when(store.createPhoneUser(eq(PHONE), eq(20), any(OffsetDateTime.class))).thenReturn(user);
        when(store.ensureQuota(2L, 20)).thenReturn(quota);

        LoginResponse response = authService.login(PHONE, "123456", "");

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.isNewUser()).isTrue();
        assertThat(response.getUser().getId()).isEqualTo(2L);
        assertThat(response.getQuota().getRemainingQuota()).isEqualTo(20);
        verify(store).deleteSmsCode(eq(PHONE), any());
        verify(store).saveSession(any());
    }

    @Test
    void updateUserProfilePersistsNicknameForCurrentUser() {
        String token = "user-token";
        UserAccount currentUser = user(2L, PHONE, null, UserRole.USER, "旧昵称");
        UserAccount updatedUser = user(2L, PHONE, null, UserRole.USER, "新昵称");
        when(store.findSession(token)).thenReturn(Optional.of(new AuthSession(token, 2L,
                OffsetDateTime.now().plusMinutes(10))));
        when(store.findUserById(2L)).thenReturn(Optional.of(currentUser));
        when(store.updateUserProfile(eq(2L), eq(PHONE), eq("新昵称"), eq(1), any(OffsetDateTime.class)))
                .thenReturn(updatedUser);

        assertThat(authService.updateUserProfile(token, " 新昵称 ").getNickname()).isEqualTo("新昵称");
    }

    @Test
    void loginRejectsExpiredSmsCode() {
        when(store.findSmsCode(eq(PHONE), any())).thenReturn(Optional.of(new SmsCodeEntry(PHONE, "123456",
                SmsScene.LOGIN_REGISTER, OffsetDateTime.now().minusSeconds(1))));

        assertThatThrownBy(() -> authService.login(PHONE, "123456", ""))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(40012);
        verify(store).deleteSmsCode(eq(PHONE), any());
    }

    @Test
    void adminLoginAcceptsConfiguredPassword() {
        String hash = new BCryptPasswordEncoder().encode("admin-secret");
        UserAccount admin = user(1L, null, "admin", UserRole.ADMIN, "Admin", hash);
        when(store.findUserByUsername("admin")).thenReturn(Optional.of(admin));

        AdminLoginResponse response = authService.adminLogin("admin", "admin-secret");

        assertThat(response.getToken()).isNotBlank();
        assertThat(response.getUser().getRole()).isEqualTo("ADMIN");
        verify(store).saveSession(any());
    }

    @Test
    void adminLoginRejectsWrongPassword() {
        String hash = new BCryptPasswordEncoder().encode("admin-secret");
        UserAccount admin = user(1L, null, "admin", UserRole.ADMIN, "Admin", hash);
        when(store.findUserByUsername("admin")).thenReturn(Optional.of(admin));

        assertThatThrownBy(() -> authService.adminLogin("admin", "bad-password"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(40011);
    }

    @Test
    void adminLoginStopsCredentialChecksWhileAccountIsLocked() {
        when(rateLimitService.isBlocked("admin-login:account:admin", 5)).thenReturn(true);

        assertThatThrownBy(() -> authService.adminLogin("admin", "any-password"))
                .isInstanceOf(BusinessException.class)
                .extracting("code")
                .isEqualTo(40015);
        verify(store, never()).findUserByUsername("admin");
    }

    @Test
    void updatingAdminCredentialsRevokesEveryExistingSession() {
        String token = "admin-token";
        String oldHash = new BCryptPasswordEncoder().encode("old-password");
        UserAccount admin = user(1L, null, "admin", UserRole.ADMIN, "Admin", oldHash);
        UserAccount updated = user(1L, null, "renamed-admin", UserRole.ADMIN, "Admin",
                new BCryptPasswordEncoder().encode("new-password"));
        when(store.findSession(token)).thenReturn(Optional.of(new AuthSession(token, 1L,
                OffsetDateTime.now().plusMinutes(10))));
        when(store.findUserById(1L)).thenReturn(Optional.of(admin));
        when(store.findUserByUsername("renamed-admin")).thenReturn(Optional.empty());
        when(store.updateAdminCredentials(eq(1L), eq("renamed-admin"), anyString(),
                any(OffsetDateTime.class))).thenReturn(updated);

        authService.updateAdminAccountSecurity(token, "renamed-admin", "old-password",
                "new-password", "new-password");

        verify(store).deleteSessionsByUserId(1L);
    }

    @Test
    void existingAdminIsNotRecreatedWhenConfiguredUsernameChanged() {
        reset(store);
        UserAccount renamedAdmin = user(1L, null, "renamed-admin", UserRole.ADMIN, "Admin", "hash");
        when(store.findAnyAdmin()).thenReturn(Optional.of(renamedAdmin));
        AuthProperties properties = new AuthProperties();

        new AuthService(properties, store, invitationService, platformConfigService, smsSender, rateLimitService, mailService);

        verify(store, never()).ensureAdminUser(anyString(), anyString(), any(OffsetDateTime.class));
    }

    @Test
    void firstAdminRequiresExplicitStrongBootstrapPassword() {
        reset(store);
        when(store.findAnyAdmin()).thenReturn(Optional.empty());
        AuthProperties properties = new AuthProperties();

        assertThatThrownBy(() -> new AuthService(
                properties, store, invitationService, platformConfigService, smsSender, rateLimitService, mailService))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("ADMIN_PASSWORD");
    }

    private static UserAccount user(Long id, String phone, String username, UserRole role, String nickname) {
        return user(id, phone, username, role, nickname, null);
    }

    private static UserAccount user(Long id, String phone, String username, UserRole role, String nickname,
                                    String passwordHash) {
        return new UserAccount(id, phone, username, passwordHash, nickname, role,
                role == UserRole.ADMIN ? "ADMIN_CREATE" : "PHONE_SMS", 1, OffsetDateTime.now());
    }
}
