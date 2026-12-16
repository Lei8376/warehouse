package com.warehouse.module.payment;

import com.baomidou.mybatisplus.core.MybatisConfiguration;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import org.apache.ibatis.builder.MapperBuilderAssistant;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.warehouse.common.BusinessException;
import com.warehouse.module.order.entity.PackOrder;
import com.warehouse.module.order.mapper.PackOrderMapper;
import com.wechat.pay.java.service.payments.model.Transaction;
import com.wechat.pay.java.service.payments.model.TransactionAmount;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.sql.ResultSet;
import java.util.List;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class WechatPaymentServiceTest {
    private final WechatNativeClient client = mock(WechatNativeClient.class);
    private final JdbcTemplate jdbc = mock(JdbcTemplate.class);
    private final TransactionTemplate transactions = mock(TransactionTemplate.class);
    private final PackOrderMapper orders = mock(PackOrderMapper.class);
    private final WechatPaymentService payments = new WechatPaymentService(client, jdbc, transactions, orders);
    private final Transaction providerReceipt = new Transaction();
    private final TransactionAmount amount = new TransactionAmount();
    private final PackOrder order = new PackOrder();

    @BeforeAll
    static void loadMapperMetadata() {
        TableInfoHelper.initTableInfo(new MapperBuilderAssistant(new MybatisConfiguration(), "wechat-payment-test"), PackOrder.class);
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() throws Exception {
        amount.setCurrency("CNY");
        amount.setTotal(3250);
        providerReceipt.setTradeState(Transaction.TradeStateEnum.SUCCESS);
        providerReceipt.setOutTradeNo("test-reference");
        providerReceipt.setTransactionId("test-transaction");
        providerReceipt.setSuccessTime("2026-12-10T12:30:00+08:00");
        providerReceipt.setAmount(amount);
        when(client.isOurTransaction(providerReceipt)).thenReturn(true);

        order.setId(11L);
        order.setStatus(PackOrder.Status.PENDING_PAY);
        order.setPayableAmount(new BigDecimal("32.50"));
        when(orders.selectOne(any(LambdaQueryWrapper.class))).thenReturn(order);
        doAnswer(call -> {
            Consumer<TransactionStatus> run = call.getArgument(0);
            run.accept(new SimpleTransactionStatus());
            return null;
        }).when(transactions).executeWithoutResult(any());

        ResultSet row = mock(ResultSet.class);
        when(row.getLong("order_id")).thenReturn(11L);
        when(row.getString("out_trade_no")).thenReturn("test-reference");
        when(row.getBigDecimal("amount")).thenReturn(new BigDecimal("32.50"));
        when(jdbc.query(anyString(), any(RowMapper.class), eq("test-reference"))).thenAnswer(call -> {
            RowMapper<?> mapper = call.getArgument(1);
            return List.of(mapper.mapRow(row, 0));
        });
    }

    @Test
    void queuesBookingOnlyForVerifiedHuomcOrders() {
        order.setHuomcShipmentDetails("{}");
        payments.accept(providerReceipt);
        verify(orders).update(isNull(), argThat((LambdaUpdateWrapper<PackOrder> update) ->
                update.getSqlSet().contains("booking_pending")
                        && update.getParamNameValuePairs().containsValue(Boolean.TRUE)));
    }

    @Test
    void rejectsVerifiedReceiptWithWrongCurrencyOrAmount() {
        amount.setTotal(3249);
        assertThrows(BusinessException.class, () -> payments.accept(providerReceipt));
        amount.setTotal(3250);
        amount.setCurrency("USD");
        assertThrows(BusinessException.class, () -> payments.accept(providerReceipt));
        verify(orders, never()).update(isNull(), any(LambdaUpdateWrapper.class));
    }

    @Test
    void recordsVerifiedPaymentExactlyOnceWhenReceiptIsRetried() throws Exception {
        payments.accept(providerReceipt);
        ResultSet paid = mock(ResultSet.class);
        when(paid.getLong("order_id")).thenReturn(11L);
        when(paid.getString("transaction_id")).thenReturn("test-transaction");
        when(paid.getString("out_trade_no")).thenReturn("test-reference");
        when(paid.getBigDecimal("amount")).thenReturn(new BigDecimal("32.50"));
        when(paid.getInt("status")).thenReturn(1);
        when(jdbc.query(anyString(), any(RowMapper.class), eq("test-reference"))).thenAnswer(call -> {
            RowMapper<?> mapper = call.getArgument(1);
            return List.of(mapper.mapRow(paid, 0));
        });
        order.setStatus(PackOrder.Status.PENDING_SHIP);
        payments.accept(providerReceipt);
        verify(orders, times(1)).update(isNull(), any(LambdaUpdateWrapper.class));
    }
}
