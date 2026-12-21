package com.dorm.business.error;

import java.util.List;
import java.util.Objects;

public class BusinessException extends RuntimeException {
    private final BusinessFailure reason;
    private final Object details;

    public BusinessException(BusinessFailure reason, String message) {
        this(reason, message, null);
    }

    public BusinessException(BusinessFailure reason, String message, Object details) {
        super(message);
        this.reason = Objects.requireNonNull(reason);
        this.details = details;
    }

    public BusinessFailure reason() {
        return reason;
    }

    public Object details() {
        return details;
    }

    public static BusinessException of(BusinessFailure reason) {
        return new BusinessException(
                reason,
                switch (reason) {
                    case INVALID_INPUT -> "请求参数不正确";
                    case INVALID_VERIFICATION_CODE -> "验证码错误或已失效，请重新获取";
                    case SESSION_EXPIRED -> "登录已失效，请重新登录";
                    case INVALID_CREDENTIALS -> "账号或密码错误";
                    case FORBIDDEN -> "当前账户无操作权限";
                    case NOT_FOUND -> "内容不存在或无权读取";
                    case CONFLICT -> "数据已变化，请刷新核对后重试";
                    case PRICE_CHANGED -> "价格或费用已变化，请重新确认";
                    case OUT_OF_STOCK -> "商品库存不足或已不可售";
                    case GROUP_CHANGED -> "拼单已变化，请刷新后确认";
                    case INVALID_ORDER_STATE -> "订单当前状态不允许此操作";
                    case PAYMENT_UNCONFIRMED -> "支付结果尚未确认，请稍后查看";
                    case REFUND_UNAVAILABLE -> "已有退款申请或无可退金额";
                    case USERNAME_TAKEN -> "登录账号已被使用";
                    case PHONE_TAKEN -> "手机号已绑定其他账户";
                    case ACCOUNT_ALREADY_CONFIGURED -> "账户已绑定手机号或已设置账号密码";
                    case RATE_LIMITED -> "操作过于频繁，请稍后重试";
                    case DEPENDENCY_UNAVAILABLE -> "服务暂不可用，请稍后重试";
                    case FEATURE_UNAVAILABLE -> "功能尚未配置或开放";
                    case INTERNAL_ERROR -> "服务暂时异常，请稍后重试";
                });
    }

    public static BusinessException field(String field, String message) {
        return new BusinessException(
                BusinessFailure.INVALID_INPUT,
                "请求参数不正确",
                new Fields(List.of(new Field(field, message))));
    }

    public record Field(String field, String message) {}

    public record Fields(List<Field> fields) {}
}
