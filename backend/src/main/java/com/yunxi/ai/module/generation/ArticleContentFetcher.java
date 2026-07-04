package com.yunxi.ai.module.generation;

import com.yunxi.ai.common.api.ErrorCode;
import com.yunxi.ai.common.exception.BusinessException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.InetAddress;
import java.net.URL;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ArticleContentFetcher {

    private static final int MAX_HTML_LENGTH = 2_000_000;
    private static final int MAX_CONTENT_LENGTH = 12000;
    private static final Pattern URL_PATTERN = Pattern.compile("https?://[^\\s，。；、]+", Pattern.CASE_INSENSITIVE);

    public String firstUrl(Object value) {
        if (value == null) {
            return "";
        }
        Matcher matcher = URL_PATTERN.matcher(String.valueOf(value));
        return matcher.find() ? trimUrlTail(matcher.group()) : "";
    }

    public FetchedArticle fetch(String urlValue) {
        String url = normalizeUrl(urlValue);
        if (!StringUtils.hasText(url)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "请填写有效文章链接");
        }
        try {
            String html = requestHtml(url);
            FetchedArticle article = articleFromHtml(url, html);
            if (article != null) {
                return article;
            }

            String renderedHtml = renderHtmlWithBrowser(url);
            article = articleFromHtml(url, renderedHtml);
            if (article != null) {
                return article;
            }

            throw new BusinessException(ErrorCode.BAD_REQUEST, "暂时无法读取该链接正文，请直接粘贴文章正文后再生成");
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "暂时无法访问该链接，请稍后重试或直接粘贴文章正文");
        }
    }

    private String normalizeUrl(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String url = trimUrlTail(value.trim());
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return "";
        }
        // 安全修复：SSRF 防护 - 拒绝私网/回环/链路本地地址，防止服务端被用作内网扫描器
        if (!isPublicHttpUrl(url)) {
            return "";
        }
        return url;
    }

    /**
     * 安全修复：校验 URL 仅使用 http/https 协议且目标主机为公网地址。
     * ponytail: DNS 解析后再校验，可挡住直接写 IP 的私网地址；
     * 不防 DNS rebinding（同一域名两次解析返回不同 IP），升级路径是用自定义 SocketFactory 强制二次解析。
     */
    private boolean isPublicHttpUrl(String urlValue) {
        try {
            URL url = new URL(urlValue);
            String protocol = url.getProtocol();
            if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
                return false;
            }
            String host = url.getHost();
            if (!StringUtils.hasText(host)) {
                return false;
            }
            InetAddress[] addresses = InetAddress.getAllByName(host);
            for (InetAddress addr : addresses) {
                if (addr.isLoopbackAddress()
                        || addr.isAnyLocalAddress()
                        || addr.isLinkLocalAddress()
                        || addr.isSiteLocalAddress()
                        || addr.isMulticastAddress()) {
                    return false;
                }
            }
            return true;
        } catch (Exception ex) {
            return false;
        }
    }

    private String requestHtml(String urlValue) throws Exception {
        HttpURLConnection connection = (HttpURLConnection) new URL(urlValue).openConnection();
        connection.setInstanceFollowRedirects(true);
        connection.setConnectTimeout(8000);
        connection.setReadTimeout(12000);
        connection.setRequestMethod("GET");
        connection.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/124.0 Safari/537.36");
        connection.setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8");
        connection.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9,en;q=0.7");
        int code = connection.getResponseCode();
        if (code >= 400) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "文章链接访问失败，请检查链接是否有效");
        }
        Charset charset = charsetFromContentType(connection.getContentType());
        InputStream stream = connection.getInputStream();
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(stream, charset));
            StringBuilder html = new StringBuilder();
            char[] buffer = new char[4096];
            int read;
            while ((read = reader.read(buffer)) != -1 && html.length() < MAX_HTML_LENGTH) {
                html.append(buffer, 0, read);
            }
            return html.toString();
        } finally {
            stream.close();
            connection.disconnect();
        }
    }

    private FetchedArticle articleFromHtml(String url, String html) {
        String title = extractTitle(html);
        String content = extractContent(html);
        if (!StringUtils.hasText(content) || content.length() < 80 || looksLikeAntiBot(content)) {
            return null;
        }
        return new FetchedArticle(url, title, limit(content, MAX_CONTENT_LENGTH));
    }

    private String renderHtmlWithBrowser(String urlValue) throws Exception {
        File browser = findBrowserExecutable();
        if (browser == null) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "未找到 Chrome 或 Edge，无法渲染读取该链接");
        }
        File userDataDir = new File(System.getProperty("java.io.tmpdir"), "yunxi-browser-" + UUID.randomUUID().toString().replace("-", ""));
        userDataDir.mkdirs();
        List<String> command = new ArrayList<String>();
        command.add(browser.getAbsolutePath());
        command.add("--headless=new");
        command.add("--disable-gpu");
        command.add("--no-sandbox");
        command.add("--disable-dev-shm-usage");
        command.add("--disable-extensions");
        command.add("--disable-background-networking");
        command.add("--window-size=1365,900");
        command.add("--user-data-dir=" + userDataDir.getAbsolutePath());
        command.add("--virtual-time-budget=12000");
        command.add("--run-all-compositor-stages-before-draw");
        command.add("--dump-dom");
        command.add(urlValue);

        Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
        String output;
        try {
            output = readProcessOutput(process.getInputStream());
            boolean finished = process.waitFor(20, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new BusinessException(ErrorCode.BAD_REQUEST, "浏览器渲染超时，请直接粘贴文章正文后再生成");
            }
        } finally {
            deleteQuietly(userDataDir);
        }
        return output;
    }

    private String readProcessOutput(InputStream stream) throws Exception {
        BufferedReader reader = new BufferedReader(new InputStreamReader(stream, StandardCharsets.UTF_8));
        StringBuilder output = new StringBuilder();
        char[] buffer = new char[4096];
        int read;
        while ((read = reader.read(buffer)) != -1 && output.length() < MAX_HTML_LENGTH) {
            output.append(buffer, 0, read);
        }
        return output.toString();
    }

    private File findBrowserExecutable() {
        String[] paths = new String[]{
                "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
                "C:\\Program Files (x86)\\Google\\Chrome\\Application\\chrome.exe",
                "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe",
                "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe"
        };
        for (String path : paths) {
            File file = new File(path);
            if (file.isFile()) {
                return file;
            }
        }
        return null;
    }

    private Charset charsetFromContentType(String contentType) {
        if (contentType != null) {
            Matcher matcher = Pattern.compile("charset=([^;]+)", Pattern.CASE_INSENSITIVE).matcher(contentType);
            if (matcher.find()) {
                try {
                    return Charset.forName(matcher.group(1).trim());
                } catch (Exception ignored) {
                    return StandardCharsets.UTF_8;
                }
            }
        }
        return StandardCharsets.UTF_8;
    }

    private String extractTitle(String html) {
        String title = matchFirst(html, "<meta[^>]+property=[\"']og:title[\"'][^>]+content=[\"']([^\"']+)[\"'][^>]*>");
        if (!StringUtils.hasText(title)) {
            title = matchFirst(html, "<title[^>]*>(.*?)</title>");
        }
        return cleanText(title);
    }

    private String extractContent(String html) {
        String article = matchFirst(html, "(<article[\\s\\S]*?</article>)");
        if (!StringUtils.hasText(article)) {
            article = extractToutiaoContent(html);
        }
        if (!StringUtils.hasText(article)) {
            article = matchFirst(html, "<div[^>]+class=[\"'][^\"']*(article-content|articleContent|syl-page-article)[^\"']*[\"'][^>]*>([\\s\\S]*?)</div>\\s*</div>");
        }
        if (!StringUtils.hasText(article)) {
            article = matchFirst(html, "(<main[\\s\\S]*?</main>)");
        }
        if (!StringUtils.hasText(article)) {
            article = matchFirst(html, "(<body[\\s\\S]*?</body>)");
        }
        return cleanText(article);
    }

    private String extractToutiaoContent(String html) {
        String content = matchFirst(html, "\"content\"\\s*:\\s*\"([\\s\\S]*?)\"\\s*,\\s*\"source\"");
        if (!StringUtils.hasText(content)) {
            content = matchFirst(html, "\"articleContent\"\\s*:\\s*\"([\\s\\S]*?)\"");
        }
        return unescapeJson(content);
    }

    private String cleanText(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        String text = value
                .replaceAll("(?is)<script[\\s\\S]*?</script>", " ")
                .replaceAll("(?is)<style[\\s\\S]*?</style>", " ")
                .replaceAll("(?is)<br\\s*/?>", "\n")
                .replaceAll("(?is)</p>", "\n")
                .replaceAll("(?is)<[^>]+>", " ");
        text = htmlUnescape(text);
        text = text.replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll("\\n\\s+", "\n")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
        return text;
    }

    private boolean looksLikeAntiBot(String value) {
        String text = value == null ? "" : value;
        return text.contains("byted_acrawler")
                || text.contains("__ac_signature")
                || text.contains("window.location.reload")
                || text.contains("error magic number");
    }

    private String htmlUnescape(String value) {
        return value
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'");
    }

    private String unescapeJson(String value) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        return value
                .replace("\\u003C", "<")
                .replace("\\u003E", ">")
                .replace("\\u002F", "/")
                .replace("\\\"", "\"")
                .replace("\\n", "\n")
                .replace("\\t", " ");
    }

    private String matchFirst(String value, String regex) {
        if (!StringUtils.hasText(value)) {
            return "";
        }
        Matcher matcher = Pattern.compile(regex, Pattern.CASE_INSENSITIVE).matcher(value);
        if (!matcher.find()) {
            return "";
        }
        return matcher.groupCount() >= 2 && StringUtils.hasText(matcher.group(2)) ? matcher.group(2) : matcher.group(1);
    }

    private String limit(String value, int maxLength) {
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    private String trimUrlTail(String url) {
        return url.replaceAll("[）)\\]】,，。；;]+$", "");
    }

    private void deleteQuietly(File file) {
        if (file == null || !file.exists()) {
            return;
        }
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    deleteQuietly(child);
                }
            }
        }
        file.delete();
    }
}
