package com.dorm.business.payment.mapper;

import com.dorm.business.payment.entity.*;
import com.dorm.business.payment.entity.NewPaymentEntity;
import com.dorm.business.payment.entity.PaymentEntity;
import com.dorm.business.payment.model.*;
import com.dorm.business.payment.model.PaymentOrderRow;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface PaymentMapper {
    String PAYMENT_COLUMNS =
            "id,order_id AS orderId,payer_customer_id AS payerCustomerId,merchant_payment_no AS merchantPaymentNo,"
                    + "scene,status,requested_amount_cents AS requestedAmountCents,received_amount_cents AS receivedAmountCents,"
                    + "provider_transaction_no AS providerTransactionNo,provider,expires_at AS expiresAt,succeeded_at AS succeededAt,"
                    + "closed_at AS closedAt,created_at AS createdAt,updated_at AS updatedAt";
    String ORDER_COLUMNS =
            "id,group_id AS groupId,payer_customer_id AS payerCustomerId,lifecycle_status AS lifecycleStatus,"
                    + "inventory_status AS inventoryStatus,accepted_payment_id AS acceptedPaymentId,total_cents AS totalCents,"
                    + "payment_expires_at AS paymentExpiresAt";

    @Select("SELECT " + ORDER_COLUMNS + " FROM orders WHERE id=#{id}")
    PaymentOrderRow order(long id);

    @Select("SELECT " + ORDER_COLUMNS + " FROM orders WHERE id=#{id} FOR UPDATE")
    @Options(flushCache = Options.FlushCachePolicy.TRUE)
    PaymentOrderRow lockOrder(long id);

    @Select("SELECT id FROM shopping_groups WHERE id=#{id} FOR UPDATE")
    Long lockGroup(long id);

    @Select("SELECT " + PAYMENT_COLUMNS + " FROM payments WHERE id=#{id}")
    PaymentEntity payment(long id);

    @Select("SELECT " + PAYMENT_COLUMNS + " FROM payments WHERE id=#{id} FOR UPDATE")
    PaymentEntity lockPayment(long id);

    @Select(
            "SELECT "
                    + PAYMENT_COLUMNS
                    + " FROM payments WHERE order_id=#{orderId} AND status IN ('created','processing') ORDER BY id DESC LIMIT 1 FOR UPDATE")
    PaymentEntity lockUnresolved(long orderId);

    @Select(
            "SELECT "
                    + PAYMENT_COLUMNS
                    + " FROM payments WHERE order_id=#{orderId} AND status IN ('created','processing') ORDER BY id")
    List<PaymentEntity> unresolved(long orderId);

    @Select(
            "SELECT id FROM payments WHERE status IN ('created','processing') ORDER BY updated_at,id LIMIT 100")
    List<Long> reconcilable();

    @Insert(
            "INSERT INTO payments(order_id,payer_customer_id,merchant_payment_no,scene,status,requested_amount_cents,provider,funding_source,expires_at,created_at,updated_at) "
                    + "VALUES(#{orderId},#{payerCustomerId},#{merchantPaymentNo},#{scene},'created',#{amountCents},#{provider},#{fundingSource},#{expiresAt},#{now},#{now})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(NewPaymentEntity row);

    @Update(
            "UPDATE payments SET status='processing',updated_at=#{now} WHERE id=#{id} AND status IN ('created','processing')")
    int processing(@Param("id") long id, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE payments SET status='created',updated_at=#{now} WHERE id=#{id} AND status IN ('created','processing')")
    int awaitingAuthorization(@Param("id") long id, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE payments SET status='closed',closed_at=#{now},updated_at=#{now} WHERE id=#{id} AND status IN ('created','processing')")
    int closed(@Param("id") long id, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE payments SET status='succeeded',received_amount_cents=#{amount},provider_transaction_no=#{transactionNo},"
                    + "succeeded_at=#{succeededAt},updated_at=#{now} WHERE id=#{id} AND status<>'succeeded'")
    int succeeded(
            @Param("id") long id,
            @Param("amount") int amount,
            @Param("transactionNo") String transactionNo,
            @Param("succeededAt") LocalDateTime succeededAt,
            @Param("now") LocalDateTime now);

    @Select(
            "SELECT id FROM payments WHERE provider=#{provider} AND provider_transaction_no=#{transactionNo}")
    Long paymentByProvider(
            @Param("provider") String provider, @Param("transactionNo") String transactionNo);
}
