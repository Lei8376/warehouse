package com.warehouse.module.notice;

import com.warehouse.common.BusinessException;
import com.warehouse.module.order.entity.PackOrder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class QuoteNoticeService {
    private final JdbcTemplate jdbc;
    private final WechatOfficialAccount officialAccount;
    private final TransactionTemplate transactions;

    public void create(PackOrder order, BigDecimal amount) {
        jdbc.update("INSERT INTO quote_notice(order_id, user_id, order_no, amount) VALUES (?, ?, ?, ?)",
                order.getId(), order.getUserId(), order.getOrderNo(), amount);
    }

    public record Notice(long id, long orderId, String orderNo, BigDecimal amount,
                         LocalDateTime createdAt, boolean read, boolean awaitingPayment) {}
    public record Inbox(List<Notice> notices, long unread, boolean more) {}
    public record Binding(boolean enabled, boolean bound) {}
    private record Delivery(long id, String openId, String orderNo, BigDecimal amount) {}

    Inbox inbox(long userId, long before) {
        List<Notice> rows = jdbc.query("""
                SELECT n.*, p.id IS NOT NULL AND p.status = 40 AS awaiting_payment
                FROM quote_notice n LEFT JOIN pack_order p ON p.id = n.order_id AND p.deleted = 0
                WHERE n.user_id = ? AND n.id < ? ORDER BY n.id DESC LIMIT 21
                """, (row, index) -> new Notice(row.getLong("id"), row.getLong("order_id"), row.getString("order_no"),
                row.getBigDecimal("amount"), row.getObject("created_at", LocalDateTime.class),
                row.getTimestamp("read_at") != null, row.getBoolean("awaiting_payment")), userId, before);
        return new Inbox(rows.stream().limit(20).toList(), unread(userId), rows.size() > 20);
    }

    long unread(long userId) {
        return jdbc.queryForObject("SELECT COUNT(*) FROM quote_notice WHERE user_id = ? AND read_at IS NULL", Long.class, userId);
    }

    void markRead(long userId, long noticeId) {
        jdbc.update("UPDATE quote_notice SET read_at = CURRENT_TIMESTAMP WHERE user_id = ? AND id = ? AND read_at IS NULL",
                userId, noticeId);
    }

    Binding binding(long userId) {
        Long count = jdbc.queryForObject("SELECT COUNT(*) FROM wechat_user_binding WHERE user_id = ? AND open_id IS NOT NULL",
                Long.class, userId);
        return new Binding(officialAccount.isEnabled(), count != null && count > 0);
    }

    String beginBinding(long userId) {
        requireOfficialAccount();
        String state = UUID.randomUUID().toString().replace("-", "");
        jdbc.update("""
                INSERT INTO wechat_user_binding(user_id, oauth_state, expires_at) VALUES (?, ?, DATE_ADD(NOW(), INTERVAL 10 MINUTE))
                ON DUPLICATE KEY UPDATE oauth_state = ?, expires_at = DATE_ADD(NOW(), INTERVAL 10 MINUTE)
                """, userId, state, state);
        return officialAccount.authorizationUrl(state);
    }

    void finishBinding(long userId, String code, String state) {
        requireOfficialAccount();
        int matched = jdbc.update("""
                UPDATE wechat_user_binding SET oauth_state = NULL, expires_at = NULL
                WHERE user_id = ? AND oauth_state = ? AND expires_at > NOW()
                """, userId, state);
        if (matched != 1) throw new BusinessException("微信绑定已失效，请重新授权");
        try {
            String openId = officialAccount.exchangeCode(code);
            transactions.executeWithoutResult(status -> {
                jdbc.update("UPDATE wechat_user_binding SET open_id = ? WHERE user_id = ?", openId, userId);
                jdbc.update("UPDATE quote_notice SET wechat_status = 'PENDING' WHERE user_id = ? AND wechat_status = 'UNSUBSCRIBED'", userId);
            });
        } catch (DuplicateKeyException e) {
            throw new BusinessException("该微信已绑定其他账号");
        } catch (org.springframework.web.client.RestClientException e) {
            throw new BusinessException("暂时无法完成微信授权，请重新绑定");
        }
    }

    private void requireOfficialAccount() {
        if (!officialAccount.isEnabled()) throw new BusinessException("公众号通知尚未启用");
    }

    @Scheduled(fixedDelay = 30_000)
    public void dispatchWechatNotices() {
        if (!officialAccount.isEnabled()) return;
        List<Delivery> pending = jdbc.query("""
                SELECT n.id, b.open_id, n.order_no, n.amount
                FROM quote_notice n JOIN wechat_user_binding b ON b.user_id = n.user_id
                JOIN pack_order p ON p.id = n.order_id AND p.status = 40 AND p.deleted = 0
                WHERE n.wechat_status = 'PENDING' AND b.open_id IS NOT NULL ORDER BY n.id LIMIT 25
                """, (row, index) -> new Delivery(row.getLong("id"), row.getString("open_id"),
                row.getString("order_no"), row.getBigDecimal("amount")));
        for (Delivery delivery : pending) dispatch(delivery);
    }

    private void dispatch(Delivery delivery) {
        int claimed = jdbc.update("""
                UPDATE quote_notice SET wechat_status = 'SENDING'
                WHERE id = ? AND wechat_status = 'PENDING'
                """, delivery.id());
        if (claimed == 0) return;
        String result;
        try {
            int code = officialAccount.sendQuote(delivery.openId(), delivery.orderNo(), delivery.amount());
            result = switch (code) {
                case 0 -> "SENT";
                case 43004 -> "UNSUBSCRIBED";
                case 40001, 42001 -> "PENDING";
                default -> "REJECTED";
            };
            if (code != 0) log.warn("微信报价通知未送达，通知 {}，微信错误码 {}", delivery.id(), code);
        } catch (RuntimeException e) {
            // If the request might have reached WeChat, avoid sending the same notification twice.
            result = "UNKNOWN";
            log.warn("微信报价通知结果未知，通知 {}，异常类型 {}", delivery.id(), e.getClass().getSimpleName());
        }
        jdbc.update("UPDATE quote_notice SET wechat_status = ? WHERE id = ?", result, delivery.id());
    }
}
