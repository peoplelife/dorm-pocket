package com.dorm.business.refund.mapper;

import com.dorm.business.refund.entity.*;
import com.dorm.business.refund.entity.NewRefundRequestEntity;
import com.dorm.business.refund.entity.NewRefundTransactionEntity;
import com.dorm.business.refund.entity.RefundRequestEntity;
import com.dorm.business.refund.entity.RefundTransactionEntity;
import com.dorm.business.refund.model.*;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface RefundMapper {
    String REQUEST_COLUMNS =
            "id,order_id AS orderId,payment_id AS paymentId,requested_by_customer_id AS requestedByCustomerId,"
                    + "source,reason,amount_cents AS amountCents,status,review_note AS reviewNote,reviewed_at AS reviewedAt,"
                    + "handled_by AS handledBy,created_at AS createdAt,updated_at AS updatedAt";
    String TRANSACTION_COLUMNS =
            "id,refund_request_id AS refundRequestId,merchant_refund_no AS merchantRefundNo,provider_refund_no AS providerRefundNo,"
                    + "provider,amount_cents AS amountCents,status,succeeded_at AS succeededAt,failure_code AS failureCode,created_at AS createdAt,updated_at AS updatedAt";

    @Select("SELECT " + REQUEST_COLUMNS + " FROM refund_requests WHERE id=#{id}")
    RefundRequestEntity request(long id);

    @Select("SELECT " + REQUEST_COLUMNS + " FROM refund_requests WHERE id=#{id} FOR UPDATE")
    RefundRequestEntity lockRequest(long id);

    @Select(
            "SELECT id FROM refund_requests WHERE payment_id=#{paymentId} AND status IN ('pending_review','approved','processing') LIMIT 1 FOR UPDATE")
    Long active(long paymentId);

    @Select(
            "SELECT COALESCE(SUM(t.amount_cents),0) FROM refund_transactions t JOIN refund_requests r ON r.id=t.refund_request_id WHERE r.payment_id=#{paymentId} AND t.status='succeeded'")
    long succeededForPayment(long paymentId);

    @Select(
            "SELECT COALESCE(SUM(amount_cents),0) FROM refund_transactions WHERE refund_request_id=#{requestId} AND status='succeeded'")
    long succeededForRequest(long requestId);

    @Select(
            "SELECT COALESCE(SUM(amount_cents),0) FROM refund_requests WHERE payment_id=#{paymentId} AND id<>#{excludedRequestId} AND status IN ('pending_review','approved','processing')")
    long reservedByOthers(
            @Param("paymentId") long paymentId, @Param("excludedRequestId") long excludedRequestId);

    @Insert(
            "INSERT INTO refund_requests(order_id,payment_id,requested_by_customer_id,source,reason,amount_cents,status,created_at,updated_at) "
                    + "VALUES(#{orderId},#{paymentId},#{customerId},'customer',#{reason},#{amountCents},'pending_review',#{now},#{now})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int create(NewRefundRequestEntity row);

    @Select(
            "SELECT "
                    + TRANSACTION_COLUMNS
                    + " FROM refund_transactions WHERE refund_request_id=#{requestId} ORDER BY id")
    List<RefundTransactionEntity> transactions(long requestId);

    @Select(
            "SELECT id FROM refund_requests WHERE status IN ('approved','processing') ORDER BY updated_at,id LIMIT 100")
    List<Long> reconcilable();

    @Select("SELECT " + TRANSACTION_COLUMNS + " FROM refund_transactions WHERE id=#{id}")
    RefundTransactionEntity transaction(long id);

    @Select("SELECT " + TRANSACTION_COLUMNS + " FROM refund_transactions WHERE id=#{id} FOR UPDATE")
    RefundTransactionEntity lockTransaction(long id);

    @Select(
            "SELECT "
                    + TRANSACTION_COLUMNS
                    + " FROM refund_transactions WHERE refund_request_id=#{requestId} AND status IN ('created','processing') ORDER BY id DESC LIMIT 1 FOR UPDATE")
    RefundTransactionEntity activeTransaction(long requestId);

    @Update(
            "UPDATE refund_requests SET status=#{status},review_note=#{note},reviewed_at=#{now},handled_by=#{handler},updated_at=#{now} WHERE id=#{id}")
    int review(
            @Param("id") long id,
            @Param("status") String status,
            @Param("note") String note,
            @Param("handler") String handler,
            @Param("now") LocalDateTime now);

    @Update("UPDATE refund_requests SET status=#{status},updated_at=#{now} WHERE id=#{id}")
    int requestStatus(
            @Param("id") long id, @Param("status") String status, @Param("now") LocalDateTime now);

    @Insert(
            "INSERT INTO refund_transactions(refund_request_id,merchant_refund_no,provider,initiated_by,amount_cents,status,created_at,updated_at) "
                    + "VALUES(#{refundRequestId},#{merchantRefundNo},#{provider},#{initiatedBy},#{amountCents},'created',#{now},#{now})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int createTransaction(NewRefundTransactionEntity row);

    @Update(
            "UPDATE refund_transactions SET status='processing',updated_at=#{now} WHERE id=#{id} AND status IN ('created','processing')")
    int transactionProcessing(@Param("id") long id, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE refund_transactions SET status=#{status},provider_refund_no=#{providerNo},succeeded_at=#{succeededAt},failure_code=#{failureCode},updated_at=#{now} "
                    + "WHERE id=#{id} AND status IN ('created','processing')")
    int finishTransaction(
            @Param("id") long id,
            @Param("status") String status,
            @Param("providerNo") String providerNo,
            @Param("succeededAt") LocalDateTime succeededAt,
            @Param("failureCode") String failureCode,
            @Param("now") LocalDateTime now);

    @Select(
            "SELECT id FROM refund_transactions WHERE provider=#{provider} AND provider_refund_no=#{providerNo}")
    Long byProvider(@Param("provider") String provider, @Param("providerNo") String providerNo);

    @Select(
            "SELECT id FROM refund_requests WHERE payment_id=#{paymentId} AND source='system' ORDER BY id LIMIT 1 FOR UPDATE")
    Long systemRefund(long paymentId);

    @Insert(
            "INSERT INTO refund_requests(order_id,payment_id,source,reason,amount_cents,status,reviewed_at,handled_by,created_at,updated_at) "
                    + "VALUES(#{orderId},#{paymentId},'system','异常收款原路退回',#{amount},'approved',#{now},'system',#{now},#{now})")
    int createSystemRefund(
            @Param("orderId") long orderId,
            @Param("paymentId") long paymentId,
            @Param("amount") int amount,
            @Param("now") LocalDateTime now);
}
