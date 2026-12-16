package com.warehouse.module.payment;

import com.wechat.pay.java.core.exception.ValidationException;
import com.wechat.pay.java.core.notification.RequestParam;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

@Slf4j
@RestController
@RequiredArgsConstructor
public class WechatPaymentCallbackController {
    private final WechatNativeClient client;
    private final WechatPaymentService payments;

    @PostMapping("/payment/wechat/notify")
    public ResponseEntity<Void> notifyPayment(@RequestBody String body,
            @RequestHeader("Wechatpay-Serial") String serial, @RequestHeader("Wechatpay-Nonce") String nonce,
            @RequestHeader("Wechatpay-Signature") String signature, @RequestHeader("Wechatpay-Timestamp") String timestamp) {
        if (!client.isEnabled()) return ResponseEntity.status(503).build();
        var input = new RequestParam.Builder().serialNumber(serial).nonce(nonce).signature(signature)
                .timestamp(timestamp).body(body).build();
        try {
            payments.accept(client.parse(input));
            return ResponseEntity.noContent().build();
        } catch (ValidationException e) {
            return ResponseEntity.status(401).build();
        } catch (RuntimeException e) {
            log.warn("微信支付回调处理未完成：{}", e.getClass().getSimpleName());
            return ResponseEntity.internalServerError().build();
        }
    }
}
