package com.yunxi.one.auth;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "app")
public class AuthProperties {

    private final Auth auth = new Auth();
    private final Sms sms = new Sms();
    private final Quota quota = new Quota();
    private final Bind bind = new Bind();
    private final WechatILink wechatIlink = new WechatILink();
    private final AiModel aiModel = new AiModel();
    private final ActiveMessage activeMessage = new ActiveMessage();
    private final Environment environment = new Environment();

    public Auth getAuth() {
        return auth;
    }

    public Sms getSms() {
        return sms;
    }

    public Quota getQuota() {
        return quota;
    }

    public Bind getBind() {
        return bind;
    }

    public WechatILink getWechatIlink() {
        return wechatIlink;
    }

    public AiModel getAiModel() {
        return aiModel;
    }

    public ActiveMessage getActiveMessage() {
        return activeMessage;
    }

    public Environment getEnvironment() {
        return environment;
    }

    public static class Auth {
        private int tokenExpireSeconds = 604800;
        private String adminUsername = "admin";
        private String adminPassword = "";

        public int getTokenExpireSeconds() {
            return tokenExpireSeconds;
        }

        public void setTokenExpireSeconds(int tokenExpireSeconds) {
            this.tokenExpireSeconds = tokenExpireSeconds;
        }

        public String getAdminUsername() {
            return adminUsername;
        }

        public void setAdminUsername(String adminUsername) {
            this.adminUsername = adminUsername;
        }

        public String getAdminPassword() {
            return adminPassword;
        }

        public void setAdminPassword(String adminPassword) {
            this.adminPassword = adminPassword;
        }
    }

    public static class Sms {
        private int codeExpireSeconds = 300;
        private int resendIntervalSeconds = 60;
        private int dailySendLimit = 10;
        private String provider = "aliyun";

        public int getCodeExpireSeconds() {
            return codeExpireSeconds;
        }

        public void setCodeExpireSeconds(int codeExpireSeconds) {
            this.codeExpireSeconds = codeExpireSeconds;
        }

        public int getResendIntervalSeconds() {
            return resendIntervalSeconds;
        }

        public void setResendIntervalSeconds(int resendIntervalSeconds) {
            this.resendIntervalSeconds = resendIntervalSeconds;
        }

        public int getDailySendLimit() {
            return dailySendLimit;
        }

        public void setDailySendLimit(int dailySendLimit) {
            this.dailySendLimit = dailySendLimit;
        }

        public String getProvider() {
            return provider;
        }

        public void setProvider(String provider) {
            this.provider = provider;
        }
    }

    public static class Quota {
        private int defaultTotal = 100000;

        public int getDefaultTotal() {
            return defaultTotal;
        }

        public void setDefaultTotal(int defaultTotal) {
            this.defaultTotal = defaultTotal;
        }
    }

    public static class Bind {
        private int sceneExpireSeconds = 300;
        private int pollIntervalSeconds = 2;

        public int getSceneExpireSeconds() {
            return sceneExpireSeconds;
        }

        public void setSceneExpireSeconds(int sceneExpireSeconds) {
            this.sceneExpireSeconds = sceneExpireSeconds;
        }

        public int getPollIntervalSeconds() {
            return pollIntervalSeconds;
        }

        public void setPollIntervalSeconds(int pollIntervalSeconds) {
            this.pollIntervalSeconds = pollIntervalSeconds;
        }
    }

    public static class WechatILink {
        private String baseUrl = "https://ilinkai.weixin.qq.com";
        private String botType = "3";
        private String appId = "";
        private int appClientVersion = 132100;
        private String botAgent = "YunxiOne/0.1.0";
        private String proxyHost;
        private Integer proxyPort;
        private int connectTimeoutSeconds = 15;
        private int requestTimeoutSeconds = 15;
        private int longPollTimeoutSeconds = 35;
        private int messageDedupTtlSeconds = 86400;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getBotType() {
            return botType;
        }

        public void setBotType(String botType) {
            this.botType = botType;
        }

        public String getAppId() {
            return appId;
        }

        public void setAppId(String appId) {
            this.appId = appId;
        }

        public int getAppClientVersion() {
            return appClientVersion;
        }

        public void setAppClientVersion(int appClientVersion) {
            this.appClientVersion = appClientVersion;
        }

        public String getBotAgent() {
            return botAgent;
        }

        public void setBotAgent(String botAgent) {
            this.botAgent = botAgent;
        }

        public String getProxyHost() {
            return proxyHost;
        }

        public void setProxyHost(String proxyHost) {
            this.proxyHost = proxyHost;
        }

        public Integer getProxyPort() {
            return proxyPort;
        }

        public void setProxyPort(Integer proxyPort) {
            this.proxyPort = proxyPort;
        }

        public int getConnectTimeoutSeconds() {
            return connectTimeoutSeconds;
        }

        public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
            this.connectTimeoutSeconds = connectTimeoutSeconds;
        }

        public int getRequestTimeoutSeconds() {
            return requestTimeoutSeconds;
        }

        public void setRequestTimeoutSeconds(int requestTimeoutSeconds) {
            this.requestTimeoutSeconds = requestTimeoutSeconds;
        }

        public int getLongPollTimeoutSeconds() {
            return longPollTimeoutSeconds;
        }

        public void setLongPollTimeoutSeconds(int longPollTimeoutSeconds) {
            this.longPollTimeoutSeconds = longPollTimeoutSeconds;
        }

        public int getMessageDedupTtlSeconds() {
            return messageDedupTtlSeconds;
        }

        public void setMessageDedupTtlSeconds(int messageDedupTtlSeconds) {
            this.messageDedupTtlSeconds = messageDedupTtlSeconds;
        }
    }

    public static class AiModel {
        private String baseUrl = "https://api.openai.com";
        private String apiKey = "";
        private String extraApiKeys = "";
        private String defaultModel = "gpt-4o-mini";
        private String embeddingModel = "text-embedding-3-small";
        private int connectTimeoutSeconds = 10;
        private int readTimeoutSeconds = 45;
        private int circuitOpenSeconds = 30;
        private int maxPromptChars = 20000;
        private int maxContextTurns = 40;
        private int contextExpireHours = 720;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getExtraApiKeys() {
            return extraApiKeys;
        }

        public void setExtraApiKeys(String extraApiKeys) {
            this.extraApiKeys = extraApiKeys;
        }

        public String getDefaultModel() {
            return defaultModel;
        }

        public void setDefaultModel(String defaultModel) {
            this.defaultModel = defaultModel;
        }

        public String getEmbeddingModel() {
            return embeddingModel;
        }

        public void setEmbeddingModel(String embeddingModel) {
            this.embeddingModel = embeddingModel;
        }

        public int getConnectTimeoutSeconds() {
            return connectTimeoutSeconds;
        }

        public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
            this.connectTimeoutSeconds = connectTimeoutSeconds;
        }

        public int getReadTimeoutSeconds() {
            return readTimeoutSeconds;
        }

        public void setReadTimeoutSeconds(int readTimeoutSeconds) {
            this.readTimeoutSeconds = readTimeoutSeconds;
        }

        public int getCircuitOpenSeconds() {
            return circuitOpenSeconds;
        }

        public void setCircuitOpenSeconds(int circuitOpenSeconds) {
            this.circuitOpenSeconds = circuitOpenSeconds;
        }

        public int getMaxPromptChars() {
            return maxPromptChars;
        }

        public void setMaxPromptChars(int maxPromptChars) {
            this.maxPromptChars = maxPromptChars;
        }

        public int getMaxContextTurns() {
            return maxContextTurns;
        }

        public void setMaxContextTurns(int maxContextTurns) {
            this.maxContextTurns = maxContextTurns;
        }

        public int getContextExpireHours() {
            return contextExpireHours;
        }

        public void setContextExpireHours(int contextExpireHours) {
            this.contextExpireHours = contextExpireHours;
        }
    }

    public static class ActiveMessage {
        private boolean enabled = true;
        private int scanIntervalSeconds = 60;
        private int inactivityMinutes = 360;
        private int cooldownMinutesMin = 300;
        private int cooldownMinutesMax = 420;

        public boolean isEnabled() {
            return enabled;
        }

        public void setEnabled(boolean enabled) {
            this.enabled = enabled;
        }

        public int getScanIntervalSeconds() {
            return scanIntervalSeconds;
        }

        public void setScanIntervalSeconds(int scanIntervalSeconds) {
            this.scanIntervalSeconds = scanIntervalSeconds;
        }

        public int getInactivityMinutes() {
            return inactivityMinutes;
        }

        public void setInactivityMinutes(int inactivityMinutes) {
            this.inactivityMinutes = inactivityMinutes;
        }

        public int getCooldownMinutesMin() {
            return cooldownMinutesMin;
        }

        public void setCooldownMinutesMin(int cooldownMinutesMin) {
            this.cooldownMinutesMin = cooldownMinutesMin;
        }

        public int getCooldownMinutesMax() {
            return cooldownMinutesMax;
        }

        public void setCooldownMinutesMax(int cooldownMinutesMax) {
            this.cooldownMinutesMax = cooldownMinutesMax;
        }
    }

    public static class Environment {
        private String timezone = "Asia/Shanghai";

        public String getTimezone() {
            return timezone;
        }

        public void setTimezone(String timezone) {
            this.timezone = timezone;
        }
    }
}
