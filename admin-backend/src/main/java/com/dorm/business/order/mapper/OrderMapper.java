package com.dorm.business.order.mapper;

import com.dorm.business.order.entity.*;
import com.dorm.business.order.entity.NewOrderEntity;
import com.dorm.business.order.entity.OrderEntity;
import com.dorm.business.order.entity.OrderItemEntity;
import com.dorm.business.order.model.*;
import com.dorm.business.order.model.OrderAddressRow;
import com.dorm.business.order.model.OrderDeliveryRow;
import com.dorm.business.order.model.OrderGroupRow;
import com.dorm.business.order.model.OrderModels;
import com.dorm.business.order.model.OrderPaymentRow;
import com.dorm.business.order.model.OrderRefundRow;
import com.dorm.business.order.model.RefundedTotal;
import com.dorm.business.order.model.SelectedItem;
import com.dorm.business.order.model.VariantPricingRow;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface OrderMapper {

    @Select(
            "SELECT building_name,room,recipient_name,recipient_phone FROM customer_addresses WHERE id=#{id} AND customer_id=#{customer}")
    OrderAddressRow address(long id, long customer);

    @Select("SELECT nickname FROM customers WHERE id=#{id} AND status='active'")
    String nickname(long id);

    @Select(
            "SELECT id,host_customer_id,status,version,min_members,max_members,expires_at,building_name,room,recipient_name,recipient_phone FROM shopping_groups WHERE id=#{id}")
    OrderGroupRow group(long id);

    @Select(
            "SELECT id,host_customer_id,status,version,min_members,max_members,expires_at,building_name,room,recipient_name,recipient_phone FROM shopping_groups WHERE id=#{id} FOR UPDATE")
    OrderGroupRow lockGroup(long id);

    @Select(
            "SELECT COUNT(*) FROM shopping_group_members WHERE group_id=#{groupId} AND left_at IS NULL")
    int members(long groupId);

    @Select(
            "SELECT COUNT(*) FROM shopping_group_members WHERE group_id=#{groupId} AND customer_id=#{customer} AND left_at IS NULL")
    int membership(long groupId, long customer);

    @Select(
            "SELECT m.customer_id,c.nickname,i.variant_id,i.quantity FROM shopping_group_items i JOIN shopping_group_members m ON m.id=i.member_id AND m.group_id=i.group_id JOIN customers c ON c.id=m.customer_id WHERE i.group_id=#{groupId} AND m.left_at IS NULL ORDER BY m.customer_id,i.variant_id")
    List<SelectedItem> selections(long groupId);

    String VARIANT =
            "SELECT v.id,p.name product_name,v.name variant_name,p.cover_image_url,v.price_cents,v.group_price_cents,v.enabled,p.status product_status,c.enabled category_enabled,v.on_hand_quantity,v.reserved_quantity FROM product_variants v JOIN products p ON p.id=v.product_id JOIN categories c ON c.id=p.category_id ";

    @Select(
            "<script>"
                    + VARIANT
                    + "WHERE v.id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY v.id</script>")
    List<VariantPricingRow> variants(@Param("ids") List<Long> ids);

    @Select(VARIANT + "WHERE v.id=#{id} FOR UPDATE OF v")
    VariantPricingRow lockVariant(long id);

    @Select("SELECT * FROM orders WHERE payer_customer_id=#{customer} AND submission_key=#{key}")
    OrderEntity submission(long customer, String key);

    @Select("SELECT * FROM orders WHERE id=#{id}")
    OrderEntity order(long id);

    @Select("SELECT * FROM orders WHERE id=#{id} FOR UPDATE")
    OrderEntity lockOrder(long id);

    @Select("SELECT id FROM orders WHERE group_id=#{id}")
    Long groupOrder(long id);

    @Insert(
            "INSERT INTO orders(order_no,payer_customer_id,group_id,submission_key,items_amount_cents,discount_cents,delivery_fee_cents,total_cents,payment_expires_at,customer_note,building_name,room,recipient_name,recipient_phone,eta_start,eta_end,pricing_rules_snapshot,created_at,updated_at) VALUES(#{orderNo},#{payerCustomerId},#{groupId},#{submissionKey},#{itemsAmountCents},#{discountCents},#{deliveryFeeCents},#{totalCents},#{paymentExpiresAt},#{customerNote},#{buildingName},#{room},#{recipientName},#{recipientPhone},#{etaStart},#{etaEnd},#{pricingRulesSnapshot},#{now},#{now})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(NewOrderEntity order);

    @Insert(
            "INSERT INTO order_items(order_id,selected_by_customer_id,selected_by_nickname,variant_id,product_name,variant_name,cover_image_url,quantity,unit_price_cents,payable_unit_price_cents,created_at) VALUES(#{order},#{i.selectedByCustomerId},#{i.selectedByNickname},#{i.variantId},#{i.productName},#{i.variantName},#{i.coverImageUrl},#{i.quantity},#{i.unitPriceCents},#{i.payableUnitPriceCents},#{now})")
    void insertItem(long order, @Param("i") OrderModels.QuoteItem item, LocalDateTime now);

    @Select(
            "SELECT * FROM order_items WHERE order_id=#{id} ORDER BY selected_by_customer_id,variant_id")
    List<OrderItemEntity> items(long id);

    String PAYMENT_FACTS =
            "SELECT p.id,p.order_id,p.status,p.received_amount_cents,COALESCE((SELECT SUM(t.amount_cents) FROM refund_requests r JOIN refund_transactions t ON t.refund_request_id=r.id AND t.status='succeeded' WHERE r.payment_id=p.id),0) refunded_amount_cents FROM payments p ";

    @Select(PAYMENT_FACTS + "WHERE p.order_id=#{id} ORDER BY p.id DESC")
    List<OrderPaymentRow> payments(long id);

    @Select(
            "SELECT r.id,r.order_id,r.payment_id,r.source,r.amount_cents,r.status,r.created_at FROM refund_requests r WHERE r.order_id=#{id} ORDER BY r.id DESC")
    List<OrderRefundRow> refunds(long id);

    @Select(
            "SELECT COALESCE(SUM(t.amount_cents),0) FROM refund_transactions t JOIN refund_requests r ON r.id=t.refund_request_id WHERE r.order_id=#{id} AND t.status='succeeded'")
    long refunded(long id);

    @Select("SELECT * FROM deliveries WHERE order_id=#{id}")
    OrderDeliveryRow delivery(long id);

    @Select(
            "<script>SELECT o.* FROM orders o WHERE (o.payer_customer_id=#{customer} OR EXISTS(SELECT 1 FROM shopping_group_members m WHERE m.group_id=o.group_id AND m.customer_id=#{customer} AND m.left_at IS NULL)) <if test='tab==\"unpaid\"'>AND o.lifecycle_status='pending_payment' AND NOT EXISTS(SELECT 1 FROM payments p WHERE p.order_id=o.id AND p.status='succeeded' AND p.received_amount_cents&gt;0)</if><if test='tab==\"delivering\"'>AND EXISTS(SELECT 1 FROM deliveries d WHERE d.order_id=o.id AND d.status='delivering')</if><if test='tab==\"completed\"'>AND o.lifecycle_status='completed'</if><if test='tab==\"after_sale\"'>AND EXISTS(SELECT 1 FROM refund_requests r WHERE r.order_id=o.id)</if> ORDER BY o.created_at DESC,o.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<OrderEntity> page(long customer, String tab, int limit, long offset);

    @Select(
            "<script>SELECT COUNT(*) FROM orders o WHERE (o.payer_customer_id=#{customer} OR EXISTS(SELECT 1 FROM shopping_group_members m WHERE m.group_id=o.group_id AND m.customer_id=#{customer} AND m.left_at IS NULL)) <if test='tab==\"unpaid\"'>AND o.lifecycle_status='pending_payment' AND NOT EXISTS(SELECT 1 FROM payments p WHERE p.order_id=o.id AND p.status='succeeded' AND p.received_amount_cents&gt;0)</if><if test='tab==\"delivering\"'>AND EXISTS(SELECT 1 FROM deliveries d WHERE d.order_id=o.id AND d.status='delivering')</if><if test='tab==\"completed\"'>AND o.lifecycle_status='completed'</if><if test='tab==\"after_sale\"'>AND EXISTS(SELECT 1 FROM refund_requests r WHERE r.order_id=o.id)</if></script>")
    long count(long customer, String tab);

    @Update(
            "UPDATE orders SET lifecycle_status='closed',closed_at=#{now},close_reason=#{reason},updated_at=#{now} WHERE id=#{id} AND lifecycle_status='pending_payment'")
    void close(long id, String reason, LocalDateTime now);

    @Select(
            "SELECT id FROM orders WHERE lifecycle_status='pending_payment' AND payment_expires_at<=#{now} ORDER BY id LIMIT 100")
    List<Long> expired(LocalDateTime now);

    @Select(
            "<script>SELECT * FROM order_items WHERE order_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY selected_by_customer_id,variant_id</script>")
    List<OrderItemEntity> pageItems(@Param("ids") List<Long> ids);

    @Select(
            "<script>"
                    + PAYMENT_FACTS
                    + "WHERE p.order_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY p.id DESC</script>")
    List<OrderPaymentRow> pagePayments(@Param("ids") List<Long> ids);

    @Select(
            "<script>SELECT id,order_id,payment_id,source,amount_cents,status,created_at FROM refund_requests WHERE order_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> ORDER BY id DESC</script>")
    List<OrderRefundRow> pageRefunds(@Param("ids") List<Long> ids);

    @Select(
            "<script>SELECT * FROM deliveries WHERE order_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>")
    List<OrderDeliveryRow> pageDeliveries(@Param("ids") List<Long> ids);

    @Select(
            "<script>SELECT r.order_id,SUM(t.amount_cents) amount FROM refund_transactions t JOIN refund_requests r ON r.id=t.refund_request_id WHERE t.status='succeeded' AND r.order_id IN <foreach collection='ids' item='id' open='(' separator=',' close=')'>#{id}</foreach> GROUP BY r.order_id</script>")
    List<RefundedTotal> pageRefunded(@Param("ids") List<Long> ids);

    @Update(
            "UPDATE orders SET accepted_payment_id=#{paymentId},lifecycle_status='processing',paid_at=#{paidAt},updated_at=#{now} WHERE id=#{id}")
    int accept(
            @Param("id") long id,
            @Param("paymentId") long paymentId,
            @Param("paidAt") LocalDateTime paidAt,
            @Param("now") LocalDateTime now);

    @Update(
            "UPDATE orders SET lifecycle_status='closed',closed_at=#{now},close_reason='退款已完成，履约已中止',updated_at=#{now} WHERE id=#{id} AND lifecycle_status='processing'")
    int closeRefundedOrder(@Param("id") long id, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE orders SET lifecycle_status='completed',completed_at=#{now},updated_at=#{now} WHERE id=#{id} AND lifecycle_status='processing'")
    int completeOrder(@Param("id") long id, @Param("now") LocalDateTime now);
}
