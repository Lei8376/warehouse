package com.warehouse.module.payment;

import com.warehouse.common.BusinessException;
import com.wechat.pay.java.core.RSAPublicKeyConfig;
import com.wechat.pay.java.core.exception.ServiceException;
import com.wechat.pay.java.core.notification.NotificationParser;
import com.wechat.pay.java.core.notification.RequestParam;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.wechat.pay.java.service.payments.nativepay.NativePayService;
import com.wechat.pay.java.service.payments.nativepay.model.Amount;
import com.wechat.pay.java.service.payments.nativepay.model.CloseOrderRequest;
import com.wechat.pay.java.service.payments.nativepay.model.PrepayRequest;
import com.wechat.pay.java.service.payments.nativepay.model.QueryOrderByOutTradeNoRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.stream.Stream;

@Component
@EnableConfigurationProperties(WechatNativeClient.Settings.class)
public class WechatNativeClient {
    @ConfigurationProperties(prefix = "warehouse.wechat.pay")
    public record Settings(String appId, String merchantId, String merchantSerial, String privateKeyPath,
                           String publicKeyPath, String publicKeyId, String apiV3Key, String notifyUrl) {}

    private final Settings settings;
    private final NativePayService service;
    private final NotificationParser parser;

    public WechatNativeClient(Settings settings, @Value("${WAREHOUSE_JWT_SECRET:}") String jwtSecret) {
        this.settings = settings;
        var values = Stream.of(settings.appId(), settings.merchantId(), settings.merchantSerial(),
                settings.privateKeyPath(), settings.publicKeyPath(), settings.publicKeyId(), settings.apiV3Key(),
                settings.notifyUrl()).toList();
        if (values.stream().noneMatch(StringUtils::hasText)) {
            service = null;
            parser = null;
            return;
        }
        if (!values.stream().allMatch(StringUtils::hasText)
                || !hasHttpsCallback(settings.notifyUrl())) {
            throw new IllegalStateException("微信支付配置不完整，或回调地址不是 HTTPS");
        }
        if (jwtSecret.length() < 32) {
            throw new IllegalStateException("启用真实微信收款前必须配置部署环境的独立会话签名密钥");
        }
        var configuration = new RSAPublicKeyConfig.Builder().merchantId(settings.merchantId())
                .merchantSerialNumber(settings.merchantSerial()).privateKeyFromPath(settings.privateKeyPath())
                .publicKeyFromPath(settings.publicKeyPath()).publicKeyId(settings.publicKeyId())
                .apiV3Key(settings.apiV3Key()).build();
        service = new NativePayService.Builder().config(configuration).build();
        parser = new NotificationParser(configuration);
    }

    private boolean hasHttpsCallback(String url) {
        URI uri = URI.create(url);
        return "https".equals(uri.getScheme()) && uri.getHost() != null && uri.getRawQuery() == null
                && uri.getRawFragment() == null && uri.getPath().endsWith("/payment/wechat/notify");
    }

    boolean isEnabled() {
        return service != null;
    }

    void requireEnabled() {
        if (!isEnabled()) throw new BusinessException("微信支付尚未启用，请联系仓库确认付款方式");
    }

    boolean isOurTransaction(Transaction transaction) {
        return settings.appId().equals(transaction.getAppid()) && settings.merchantId().equals(transaction.getMchid());
    }

    String prepay(String tradeNo, String orderNo, int cents, OffsetDateTime expires) {
        PrepayRequest request = new PrepayRequest();
        request.setAppid(settings.appId());
        request.setMchid(settings.merchantId());
        request.setNotifyUrl(settings.notifyUrl());
        request.setOutTradeNo(tradeNo);
        request.setDescription("集运费用 " + orderNo);
        request.setTimeExpire(expires.toString());
        Amount amount = new Amount();
        amount.setCurrency("CNY");
        amount.setTotal(cents);
        request.setAmount(amount);
        return service.prepay(request).getCodeUrl();
    }

    Transaction query(String tradeNo) {
        QueryOrderByOutTradeNoRequest request = new QueryOrderByOutTradeNoRequest();
        request.setMchid(settings.merchantId());
        request.setOutTradeNo(tradeNo);
        try {
            return service.queryOrderByOutTradeNo(request);
        } catch (ServiceException e) {
            if ("ORDER_NOT_EXIST".equals(e.getErrorCode()) || "ORDER_NOT_EXISTS".equals(e.getErrorCode())) return null;
            throw e;
        }
    }

    void close(String tradeNo) {
        CloseOrderRequest request = new CloseOrderRequest();
        request.setMchid(settings.merchantId());
        request.setOutTradeNo(tradeNo);
        try {
            service.closeOrder(request);
        } catch (ServiceException e) {
            if (!List.of("ORDER_NOT_EXIST", "ORDER_NOT_EXISTS", "ORDERCLOSED", "ORDER_CLOSED").contains(e.getErrorCode())) throw e;
        }
    }

    Transaction parse(RequestParam request) {
        requireEnabled();
        return parser.parse(request, Transaction.class);
    }
}
