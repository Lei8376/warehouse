package com.warehouse.common;

import lombok.Getter;

@Getter
public enum ErrorCode {

    SUCCESS(200, "success"),
    BAD_REQUEST(400, "请求参数错误"),
    PARAM_ERROR(400, "参数错误"),
    UNAUTHORIZED(401, "未登录或登录已过期"),
    FORBIDDEN(403, "无权限访问"),
    NOT_FOUND(404, "资源不存在"),
    SYSTEM_ERROR(500, "系统内部错误"),

    // 认证相关
    USER_NOT_FOUND(1001, "用户不存在"),
    PASSWORD_ERROR(1002, "密码错误"),
    USER_DISABLED(1003, "账号已被禁用"),
    USERNAME_EXISTS(1004, "用户名已存在"),
    TOKEN_INVALID(1005, "Token无效或已过期"),
    TOKEN_EXPIRED(1006, "Token已过期，请重新登录"),

    // 包裹相关
    PARCEL_NOT_FOUND(2001, "包裹不存在"),
    PARCEL_TRACKING_EXISTS(2002, "快递单号已存在"),
    PARCEL_STATUS_ERROR(2003, "包裹状态异常，无法操作"),
    PARCEL_AGENT_MISMATCH(2004, "包裹不属于该货代"),

    // 订单相关
    ORDER_NOT_FOUND(3001, "订单不存在"),
    ORDER_STATUS_ERROR(3002, "订单状态异常"),
    ORDER_PAY_DUPLICATE(3003, "订单已支付，请勿重复操作"),

    // 货代相关
    AGENT_NOT_FOUND(4001, "货代不存在"),
    AGENT_DISABLED(4002, "货代账号已被停用"),
    AGENT_BIND_EXISTS(4003, "用户已绑定货代"),

    // 渠道相关
    CHANNEL_NOT_FOUND(5001, "物流渠道不存在"),
    CHANNEL_PRICE_NOT_CONFIGURED(5002, "渠道底价未配置"),
    AGENT_PRICE_BELOW_FLOOR(5003, "加价后价格低于底价，请重新设置"),

    // 财务相关
    FINANCE_BALANCE_INSUFFICIENT(6001, "余额不足"),
    WITHDRAW_AMOUNT_INVALID(6002, "提现金额无效"),

    // 异常件相关
    ABNORMAL_TICKET_EXISTS(7001, "该包裹已有未处理的异常工单"),
    ABNORMAL_TICKET_NOT_FOUND(7002, "异常件工单不存在"),
    ABNORMAL_TICKET_RESOLVED(7003, "工单已处理，不可重复操作"),

    // 轨迹相关
    TRACK_NO_HAWB_CODE(8001, "该订单未绑定货满舱客户参考号，无法同步轨迹"),

    // 对账相关
    RECONCILE_BILL_NOT_FOUND(9001, "对账账单不存在"),
    RECONCILE_ALREADY_DONE(9002, "账单已核对完毕");

    private final Integer code;
    private final String message;

    ErrorCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }
}
