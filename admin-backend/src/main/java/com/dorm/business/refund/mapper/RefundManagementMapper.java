package com.dorm.business.refund.mapper;

import com.dorm.business.refund.model.RefundManagementModels.*;
import org.apache.ibatis.annotations.*;
import java.util.List;

@Mapper
public interface RefundManagementMapper {
    String COLUMNS = "r.id,r.order_id,r.payment_id,p.payer_customer_id customer_id,r.requested_by_customer_id,r.source,r.reason,r.amount_cents,COALESCE(t.refunded_amount_cents,0) refunded_amount_cents,r.status,r.review_note,r.handled_by,r.reviewed_at,r.created_at,r.updated_at";
    String FROM = " FROM refund_requests r JOIN payments p ON p.id=r.payment_id LEFT JOIN (SELECT refund_request_id,SUM(amount_cents) refunded_amount_cents FROM refund_transactions WHERE status='succeeded' GROUP BY refund_request_id) t ON t.refund_request_id=r.id ";
    String FILTER = "<where><if test='q.id!=null'>r.id=#{q.id}</if><if test='q.orderId!=null'> AND r.order_id=#{q.orderId}</if><if test='q.customerId!=null'> AND p.payer_customer_id=#{q.customerId}</if><if test='q.source!=null'> AND r.source=#{q.source}</if><if test='q.status!=null'> AND r.status=#{q.status}</if><if test='q.createdFrom!=null'> AND r.created_at &gt;= #{q.createdFrom}</if><if test='q.createdTo!=null'> AND r.created_at &lt;= #{q.createdTo}</if></where>";
    @Select("<script>SELECT " + COLUMNS + FROM + FILTER + " ORDER BY r.created_at DESC,r.id DESC LIMIT #{q.pageSize} OFFSET #{offset}</script>")
    List<RefundRow> list(@Param("q") Query query, @Param("offset") long offset);
    @Select("<script>SELECT COUNT(*) FROM refund_requests r JOIN payments p ON p.id=r.payment_id " + FILTER + "</script>")
    long count(@Param("q") Query query);
    @Select("SELECT " + COLUMNS + FROM + " WHERE r.id=#{id}")
    RefundRow get(@Param("id") long id);
    @Select("SELECT lifecycle_status,d.status delivery_status,d.started_at,d.delivered_at,d.stopped_at FROM orders o LEFT JOIN deliveries d ON d.order_id=o.id WHERE o.id=#{id}")
    OrderFacts order(@Param("id") long id);
    @Select("SELECT id,merchant_refund_no,provider_refund_no,provider,initiated_by,amount_cents,status,failure_code,created_at,updated_at,succeeded_at FROM refund_transactions WHERE refund_request_id=#{id} ORDER BY id LIMIT 1000")
    List<TransactionRow> transactions(@Param("id") long requestId);
}
