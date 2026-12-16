package com.warehouse.module.notice;

import com.fasterxml.jackson.databind.JsonNode;
import com.warehouse.common.BusinessException;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.math.BigDecimal;
import java.net.URI;
import java.time.Instant;
import java.util.Map;

@Component
@EnableConfigurationProperties(WechatOfficialAccount.Settings.class)
class WechatOfficialAccount {
    @ConfigurationProperties(prefix = "warehouse.wechat.official")
    public record Settings(String appId, String secret, String notificationPage, String templateId,
                           String orderField, String amountField) {}

    private final Settings settings;
    private final RestClient web;
    private String token;
    private Instant tokenExpires = Instant.EPOCH;

    WechatOfficialAccount(Settings settings) {
        this.settings = settings;
        var factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(3_000);
        factory.setReadTimeout(5_000);
        this.web = RestClient.builder().requestFactory(factory).baseUrl("https://api.weixin.qq.com").build();
    }

    boolean isEnabled() {
        return StringUtils.hasText(settings.appId()) && StringUtils.hasText(settings.secret())
                && StringUtils.hasText(settings.templateId()) && StringUtils.hasText(settings.orderField())
                && StringUtils.hasText(settings.amountField()) && !settings.orderField().equals(settings.amountField())
                && StringUtils.hasText(settings.notificationPage()) && validNotificationPage();
    }

    private boolean validNotificationPage() {
        URI uri = URI.create(settings.notificationPage());
        return "https".equals(uri.getScheme()) && uri.getHost() != null
                && uri.getRawQuery() == null && uri.getRawFragment() == null
                && uri.getPath().endsWith("/user/notifications");
    }

    String authorizationUrl(String state) {
        return UriComponentsBuilder.fromUriString("https://open.weixin.qq.com/connect/oauth2/authorize")
                .queryParam("appid", settings.appId()).queryParam("redirect_uri", "{redirect}")
                .queryParam("response_type", "code").queryParam("scope", "snsapi_base")
                .queryParam("state", state).fragment("wechat_redirect")
                .encode().buildAndExpand(settings.notificationPage()).toUriString();
    }

    String exchangeCode(String code) {
        JsonNode result = web.get().uri("/sns/oauth2/access_token?appid={id}&secret={secret}&code={code}&grant_type=authorization_code",
                settings.appId(), settings.secret(), code).retrieve().body(JsonNode.class);
        String openId = result == null ? "" : result.path("openid").asText();
        if (!StringUtils.hasText(openId)) throw new BusinessException("微信授权无效或已使用，请重新绑定");
        return openId;
    }

    int sendQuote(String openId, String orderNo, BigDecimal amount) {
        JsonNode result = web.post().uri("/cgi-bin/message/template/send?access_token={token}", accessToken())
                .body(Map.of("touser", openId, "template_id", settings.templateId(), "url", settings.notificationPage(),
                        "data", Map.of(settings.orderField(), Map.of("value", orderNo),
                                settings.amountField(), Map.of("value", amount.toPlainString()))))
                .retrieve().body(JsonNode.class);
        if (result == null || !result.has("errcode")) throw new IllegalStateException("微信消息结果无法确认");
        int code = result.path("errcode").asInt(-1);
        if (code == 40001 || code == 42001) clearToken();
        return code;
    }

    private synchronized String accessToken() {
        if (tokenExpires.isAfter(Instant.now())) return token;
        JsonNode result = web.post().uri("/cgi-bin/stable_token")
                .body(Map.of("grant_type", "client_credential", "appid", settings.appId(), "secret", settings.secret()))
                .retrieve().body(JsonNode.class);
        if (result == null || !StringUtils.hasText(result.path("access_token").asText())) {
            throw new IllegalStateException("微信公众号访问令牌获取失败");
        }
        token = result.path("access_token").asText();
        tokenExpires = Instant.now().plusSeconds(Math.max(0, result.path("expires_in").asInt(0) - 120));
        return token;
    }

    private synchronized void clearToken() {
        tokenExpires = Instant.EPOCH;
    }
}
