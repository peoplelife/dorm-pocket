package com.dorm.business.order.mapper;

import com.dorm.business.order.entity.OrderEntity;
import com.dorm.business.order.model.OrderManagementModels.Filter;
import com.dorm.business.order.model.OrderManagementModels.PaymentBrief;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrderManagementMapper {
    String FILTER = "<where>"
            + "<if test='filter.orderNo != null'> AND LOCATE(#{filter.orderNo},o.order_no)&gt;0</if>"
            + "<if test='filter.payerCustomerId != null'> AND o.payer_customer_id=#{filter.payerCustomerId}</if>"
            + "<if test='filter.type == &quot;single&quot;'> AND o.group_id IS NULL</if>"
            + "<if test='filter.type == &quot;group&quot;'> AND o.group_id IS NOT NULL</if>"
            + "<if test='filter.lifecycleStatus != null'> AND o.lifecycle_status=#{filter.lifecycleStatus}</if>"
            + "<if test='filter.deliveryStatus == &quot;none&quot;'> AND NOT EXISTS(SELECT 1 FROM deliveries d WHERE d.order_id=o.id)</if>"
            + "<if test='filter.deliveryStatus != null and filter.deliveryStatus != &quot;none&quot;'> AND EXISTS(SELECT 1 FROM deliveries d WHERE d.order_id=o.id AND d.status=#{filter.deliveryStatus})</if>"
            + "<if test='filter.paymentStatus == &quot;none&quot;'> AND NOT EXISTS(SELECT 1 FROM payments p WHERE p.order_id=o.id)</if>"
            + "<if test='filter.paymentStatus != null and filter.paymentStatus != &quot;none&quot;'> AND EXISTS(SELECT 1 FROM payments p WHERE p.order_id=o.id AND p.status=#{filter.paymentStatus})</if>"
            + "<if test='filter.refundStatus == &quot;none&quot;'> AND NOT EXISTS(SELECT 1 FROM refund_requests r WHERE r.order_id=o.id)</if>"
            + "<if test='filter.refundStatus != null and filter.refundStatus != &quot;none&quot;'> AND EXISTS(SELECT 1 FROM refund_requests r WHERE r.order_id=o.id AND r.status=#{filter.refundStatus})</if>"
            + "<if test='filter.createdFrom != null'> AND o.created_at&gt;=#{filter.createdFrom}</if>"
            + "<if test='filter.createdTo != null'> AND o.created_at&lt;=#{filter.createdTo}</if>"
            + "</where>";

    @Select("<script>SELECT o.* FROM orders o " + FILTER + " ORDER BY o.created_at DESC,o.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<OrderEntity> page(@Param("filter") Filter filter, @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) FROM orders o " + FILTER + "</script>")
    long count(@Param("filter") Filter filter);

    @Select("SELECT p.id,p.status,p.provider,p.scene,p.requested_amount_cents,p.received_amount_cents,"
            + "COALESCE((SELECT SUM(t.amount_cents) FROM refund_requests r JOIN refund_transactions t ON t.refund_request_id=r.id AND t.status='succeeded' WHERE r.payment_id=p.id),0) refunded_amount_cents,"
            + "p.created_at,p.succeeded_at,p.closed_at FROM payments p WHERE p.order_id=#{orderId} ORDER BY p.id DESC")
    List<PaymentBrief> payments(@Param("orderId") long orderId);
}
