package com.warehouse.module.payment;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.common.ErrorCode;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.wechat.pay.java.core.exception.WechatPayException;
import com.wechat.pay.java.service.payments.model.Transaction;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.time.temporal.ChronoUnit;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class WechatPaymentService {

    private static final ZoneOffset CN_TIME = ZoneOffset.ofHours(8);
    private final WechatNativeClient client;
    private final JdbcTemplate jdbc;
    private final TransactionTemplate transactions;
    private final PackOrderMapper orders;

    public record Checkout(String codeUrl, LocalDateTime expiresAt, boolean paid) {}
    private record Attempt(long orderId, String tradeNo, BigDecimal amount, int status,
                           LocalDateTime expiresAt, String codeUrl, String transactionId) {}

    public boolean isEnabled() {
        return client.isEnabled();
    }

    public Checkout start(long orderId, long userId) {
        client.requireEnabled();
        // Persist the attempt before calling WeChat. A lost response cannot reopen manual collection.
        transactions.executeWithoutResult(status -> {
            PackOrder order = ownedOrder(orderId, userId, true);
            if (isPaid(order)) return;
            requirePayable(order);
            if (pendingAttempt(orderId) == null) createAttempt(order);
        });
        try {
            return transactions.execute(status -> openCode(orderId, userId));
        } catch (WechatPayException e) {
            log.warn("微信预支付暂未确认，订单 {}，异常类型 {}", orderId, e.getClass().getSimpleName());
            throw new BusinessException("微信支付暂未确认，请稍后重新打开付款");
        }
    }

    private Checkout openCode(long orderId, long userId) {
        PackOrder order = ownedOrder(orderId, userId, true);
        if (isPaid(order)) return new Checkout(null, null, true);
        requirePayable(order);
        Attempt attempt = pendingAttempt(orderId);
        if (attempt == null) throw new BusinessException("付款已关闭，请重新打开付款");
        if (!attempt.expiresAt().isAfter(LocalDateTime.now(CN_TIME))) {
            Transaction remote = client.query(attempt.tradeNo());
            if (isSuccess(remote)) {
                complete(order, attempt, remote);
                return new Checkout(null, null, true);
            }
            client.close(attempt.tradeNo());
            closeAttempt(attempt);
            // Commit the new merchant reference before exposing it to WeChat on the next request.
            return new Checkout(null, null, false);
        }
        if (attempt.codeUrl() != null) return new Checkout(attempt.codeUrl(), attempt.expiresAt(), false);
        String url = client.prepay(attempt.tradeNo(), order.getOrderNo(), cents(attempt.amount()), attempt.expiresAt().atOffset(CN_TIME));
        if (url == null || !url.startsWith("weixin://wxpay/")) {
            throw new BusinessException("微信没有返回可用的付款码，请稍后重试");
        }
        jdbc.update("UPDATE payment_record SET code_url = ? WHERE out_trade_no = ?", url, attempt.tradeNo());
        return new Checkout(url, attempt.expiresAt(), false);
    }

    public boolean refresh(long orderId, long userId) {
        PackOrder order = ownedOrder(orderId, userId, false);
        if (isPaid(order)) return true;
        client.requireEnabled();
        Attempt attempt = pendingAttempt(orderId);
        if (attempt == null) return false;
        try {
            Transaction remote = client.query(attempt.tradeNo());
            if (!isSuccess(remote)) return false;
            accept(remote);
            return true;
        } catch (WechatPayException e) {
            log.warn("微信交易状态暂未确认，订单 {}，异常类型 {}", orderId, e.getClass().getSimpleName());
            throw new BusinessException("暂时无法核实微信到账，请稍后重试");
        }
    }

    public void accept(Transaction remote) {
        if (!isSuccess(remote) || !client.isOurTransaction(remote) || remote.getOutTradeNo() == null) {
            throw new BusinessException("微信支付交易校验失败");
        }
        Attempt candidate = findByTradeNo(remote.getOutTradeNo());
        if (candidate == null) throw new BusinessException("商户订单不存在");
        transactions.executeWithoutResult(status -> {
            PackOrder order = lockOrder(candidate.orderId());
            Attempt attempt = findByTradeNo(remote.getOutTradeNo());
            complete(order, attempt, remote);
        });
    }

    private void complete(PackOrder order, Attempt attempt, Transaction remote) {
        if (order == null || attempt == null || !client.isOurTransaction(remote)
                || !attempt.tradeNo().equals(remote.getOutTradeNo())
                || remote.getAmount() == null || remote.getAmount().getTotal() == null
                || !"CNY".equals(remote.getAmount().getCurrency())
                || remote.getAmount().getTotal() != cents(attempt.amount())
                || remote.getTransactionId() == null || remote.getSuccessTime() == null) {
            throw new BusinessException("支付订单或金额校验失败");
        }
        if (attempt.status() == 1 && remote.getTransactionId().equals(attempt.transactionId())) return;
        requirePayable(order);
        if (attempt.status() != 0 || order.getPayableAmount().compareTo(attempt.amount()) != 0) {
            throw new BusinessException("订单应付金额或付款状态已变化");
        }
        LocalDateTime paidAt = OffsetDateTime.parse(remote.getSuccessTime()).withOffsetSameInstant(CN_TIME).toLocalDateTime();
        jdbc.update("""
                UPDATE payment_record SET status = 1, transaction_id = ?, pay_time = ?, notify_time = CURRENT_TIMESTAMP
                WHERE out_trade_no = ? AND status = 0
                """, remote.getTransactionId(), paidAt, attempt.tradeNo());
        orders.update(null, new LambdaUpdateWrapper<PackOrder>().eq(PackOrder::getId, order.getId())
                .set(PackOrder::getPayStatus, PackOrder.PayStatus.PAID)
                .set(PackOrder::getPaymentStatus, 1).set(PackOrder::getPayTime, paidAt)
                .set(PackOrder::getPayTransactionId, remote.getTransactionId())
                .set(PackOrder::getPaidAmount, attempt.amount()).set(PackOrder::getBalanceAmount, BigDecimal.ZERO)
                .set(PackOrder::getBookingPending, order.getHuomcShipmentDetails() != null)
                .set(PackOrder::getStatus, PackOrder.Status.PENDING_SHIP));
    }

    // Callers hold the order row lock while switching to an offline payment or cancelling.
    public void requireNoPendingAttempt(long orderId) {
        if (pendingAttempt(orderId) != null) throw new BusinessException("该订单已发起微信支付，请先关闭微信付款");
    }

    public boolean closeCheckout(long orderId, long userId) {
        client.requireEnabled();
        try {
            return Boolean.TRUE.equals(transactions.execute(status -> {
                PackOrder order = ownedOrder(orderId, userId, true);
                if (isPaid(order)) return true;
                requirePayable(order);
                Attempt attempt = pendingAttempt(orderId);
                if (attempt == null) return false;
                Transaction remote = client.query(attempt.tradeNo());
                if (isSuccess(remote)) {
                    complete(order, attempt, remote);
                    return true;
                }
                client.close(attempt.tradeNo());
                closeAttempt(attempt);
                return false;
            }));
        } catch (WechatPayException e) {
            log.warn("微信关单暂未确认，订单 {}，异常类型 {}", orderId, e.getClass().getSimpleName());
            throw new BusinessException("微信付款暂未确认关闭，请刷新核对到账状态后再试");
        }
    }

    private void closeAttempt(Attempt attempt) {
        jdbc.update("UPDATE payment_record SET status = 2 WHERE out_trade_no = ? AND status = 0", attempt.tradeNo());
    }

    private void createAttempt(PackOrder order) {
        LocalDateTime expiry = LocalDateTime.now(CN_TIME).plusMinutes(30).truncatedTo(ChronoUnit.SECONDS);
        String reference = "W" + UUID.randomUUID().toString().replace("-", "").substring(0, 31);
        jdbc.update("""
                INSERT INTO payment_record(order_id, user_id, pay_channel, out_trade_no, amount, status, expires_at)
                VALUES (?, ?, 'WECHAT', ?, ?, 0, ?)
                """, order.getId(), order.getUserId(), reference, order.getPayableAmount(), expiry);
    }

    private Attempt pendingAttempt(long orderId) {
        return lookup("order_id = ? AND pay_channel = 'WECHAT' AND status = 0", orderId);
    }

    private Attempt findByTradeNo(String tradeNo) {
        return lookup("out_trade_no = ? AND pay_channel = 'WECHAT'", tradeNo);
    }

    private Attempt lookup(String condition, Object key) {
        return jdbc.query("""
                SELECT order_id, out_trade_no, amount, status, expires_at, code_url, transaction_id
                FROM payment_record WHERE
                """ + condition + " ORDER BY id DESC LIMIT 1",
                (r, n) -> new Attempt(r.getLong("order_id"), r.getString("out_trade_no"), r.getBigDecimal("amount"),
                        r.getInt("status"), r.getObject("expires_at", LocalDateTime.class), r.getString("code_url"),
                        r.getString("transaction_id")), key).stream().findFirst().orElse(null);
    }

    private PackOrder ownedOrder(long orderId, long userId, boolean lock) {
        PackOrder order = lock ? lockOrder(orderId) : orders.selectById(orderId);
        if (order == null || !Long.valueOf(userId).equals(order.getUserId())) throw new BusinessException(ErrorCode.ORDER_NOT_FOUND);
        return order;
    }

    private PackOrder lockOrder(long orderId) {
        return orders.selectOne(new LambdaQueryWrapper<PackOrder>().eq(PackOrder::getId, orderId).last("FOR UPDATE"));
    }

    private void requirePayable(PackOrder order) {
        if (order.getStatus() != PackOrder.Status.PENDING_PAY || order.getPayableAmount() == null
                || order.getPayableAmount().signum() <= 0) throw new BusinessException("当前订单不能发起付款");
        cents(order.getPayableAmount());
    }

    private int cents(BigDecimal amount) {
        try {
            return amount.movePointRight(2).intValueExact();
        } catch (ArithmeticException e) {
            throw new BusinessException("支付金额格式不正确，请联系仓库");
        }
    }

    private boolean isPaid(PackOrder order) {
        return Integer.valueOf(PackOrder.PayStatus.PAID).equals(order.getPayStatus())
                && order.getStatus() != PackOrder.Status.PENDING_CONFIRM;
    }

    private boolean isSuccess(Transaction transaction) {
        return transaction != null && Transaction.TradeStateEnum.SUCCESS.equals(transaction.getTradeState());
    }
}
