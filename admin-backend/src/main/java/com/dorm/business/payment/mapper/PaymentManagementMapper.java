package com.dorm.business.payment.mapper;

import com.dorm.business.payment.model.PaymentManagementModels.*;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface PaymentManagementMapper {
    String COLUMNS = "p.id,p.order_id,p.payer_customer_id,p.merchant_payment_no,p.provider,p.scene,p.status,p.requested_amount_cents,p.received_amount_cents,CASE WHEN o.accepted_payment_id=p.id THEN TRUE ELSE FALSE END accepted,COALESCE(rt.refunded_amount_cents,0) refunded_amount_cents,COALESCE(rt.in_flight_refund_amount_cents,0) in_flight_refund_amount_cents,p.funding_source,p.provider_transaction_no,p.expires_at,p.succeeded_at,p.closed_at,p.created_at,p.updated_at";
    String FROM = " FROM payments p JOIN orders o ON o.id=p.order_id LEFT JOIN (SELECT r.payment_id,SUM(CASE WHEN t.status='succeeded' THEN t.amount_cents ELSE 0 END) refunded_amount_cents,SUM(CASE WHEN t.status IN ('created','processing') THEN t.amount_cents ELSE 0 END) in_flight_refund_amount_cents FROM refund_requests r JOIN refund_transactions t ON t.refund_request_id=r.id GROUP BY r.payment_id) rt ON rt.payment_id=p.id ";
    String FILTER = "<where><if test='q.orderId!=null'>p.order_id=#{q.orderId}</if><if test='q.merchantPaymentNo!=null'> AND p.merchant_payment_no=#{q.merchantPaymentNo}</if><if test='q.provider!=null'> AND p.provider=#{q.provider}</if><if test='q.status!=null'> AND p.status=#{q.status}</if><if test='q.fundingSource!=null'> AND p.funding_source=#{q.fundingSource}</if><if test='q.createdFrom!=null'> AND p.created_at &gt;= #{q.createdFrom}</if><if test='q.createdTo!=null'> AND p.created_at &lt;= #{q.createdTo}</if></where>";
    @Select("<script>SELECT " + COLUMNS + FROM + FILTER + " ORDER BY p.created_at DESC,p.id DESC LIMIT #{q.pageSize} OFFSET #{offset}</script>")
    List<PaymentRow> list(@Param("q") Query query, @Param("offset") long offset);
    @Select("<script>SELECT COUNT(*) FROM payments p " + FILTER + "</script>")
    long count(@Param("q") Query query);
    @Select("SELECT " + COLUMNS + FROM + " WHERE p.id=#{id}")
    PaymentRow get(@Param("id") long id);
    @Select("SELECT id,source,status,amount_cents,created_at FROM refund_requests WHERE payment_id=#{id} ORDER BY created_at DESC,id DESC LIMIT 100")
    List<RefundBrief> refunds(@Param("id") long paymentId);
}
