package com.dormpocket.modules.order.mapper;

import com.dormpocket.modules.order.dto.OrderDtos.Line;
import org.apache.ibatis.annotations.*;
import java.time.Instant;
import java.util.List;

@Mapper
public interface OrderMapper {
    String READ = """
            SELECT id, order_no, group_buy_id, buyer_user_id, status, payment_status,
                items_amount_cents, discount_cents, delivery_fee_cents, total_cents,
                CAST(address_snapshot AS CHAR) AS address_json, delivery_eta_start, delivery_eta_end,
                payment_expires_at, paid_at, created_at, request_hash, customer_note, cancel_reason, cancelled_at, cancelled_by_user_id
            FROM orders
            """;
    String VISIBLE = """
            (buyer_user_id = #{userId} OR EXISTS (
                SELECT 1 FROM order_items oi WHERE oi.order_id = orders.id AND oi.selected_by_user_id = #{userId}))
            """;
    @Select(READ + "WHERE buyer_user_id = #{userId} AND idempotency_key = #{key}")
    Stored byKey(@Param("userId") long userId, @Param("key") String key);
    @Select(READ + "WHERE id = #{id}")
    Stored find(long id);
    @Select(READ + "WHERE id = #{id} FOR UPDATE")
    Stored lock(long id);
    @Select("SELECT id FROM users WHERE id = #{userId} AND status = 'active' FOR UPDATE")
    Long lockUser(long userId);
    @Select("SELECT id FROM store_settings WHERE id = 1 FOR UPDATE")
    Long lockStore();
    @Select("""
            SELECT s.id, p.name, s.spec_name, s.price_cents, s.group_price_cents, s.stock_on_hand, s.stock_reserved,
                s.status AS sku_status, p.status AS product_status, c.is_active AS category_active
            FROM product_skus s JOIN products p ON p.id = s.product_id JOIN categories c ON c.id = p.category_id
            WHERE s.id = #{id}
            """)
    Sku sku(long id);
    @Select("SELECT id FROM product_skus WHERE id = #{id} FOR UPDATE")
    Long lockSku(long id);
    @Select("""
            SELECT CAST(id AS CHAR) AS id, CAST(sku_id AS CHAR) AS sku_id,
                CAST(selected_by_user_id AS CHAR) AS selected_by_user_id,
                product_name_snapshot AS product_name, spec_snapshot AS spec_name,
                quantity, unit_price_cents, line_amount_cents FROM order_items WHERE order_id = #{orderId} ORDER BY id
            """)
    List<Line> lines(long orderId);
    @Select("""
            SELECT p.cover_image_url FROM product_skus s JOIN products p ON p.id = s.product_id WHERE s.id = #{skuId}
            """)
    String cover(long skuId);
    @Select("""
            SELECT COUNT(*) FROM orders WHERE status IN ('pending_payment','paid','preparing')
            """)
    int activeCount();
    @Select("<script> SELECT COUNT(*) FROM orders WHERE " + VISIBLE + """
            <if test="tab == 'pending_payment'"> AND status = 'pending_payment' </if>
            <if test="tab == 'in_progress'"> AND status IN ('paid','preparing') </if>
            <if test="tab == 'completed'"> AND status = 'completed' </if>
            <if test="tab == 'after_sales'"> AND 1 = 0 </if>
            </script>
            """)
    long count(@Param("userId") long userId, @Param("tab") String tab);
    @Select("<script>" + READ + "WHERE " + VISIBLE + """
            <if test="tab == 'pending_payment'"> AND status = 'pending_payment' </if>
            <if test="tab == 'in_progress'"> AND status IN ('paid','preparing') </if>
            <if test="tab == 'completed'"> AND status = 'completed' </if>
            <if test="tab == 'after_sales'"> AND 1 = 0 </if>
            ORDER BY created_at DESC, id DESC LIMIT #{size} OFFSET #{offset}
            </script>
            """)
    List<Stored> list(@Param("userId") long userId, @Param("tab") String tab, @Param("size") int size, @Param("offset") long offset);
    String ADMIN_FILTER = """
            <where>
                <if test="orderNo != null"> order_no = #{orderNo} </if>
                <if test="orderStatus != null"> AND status = #{orderStatus} </if>
                <if test="paymentStatus != null"> AND payment_status = #{paymentStatus} </if>
            </where>
            """;
    @Select("<script>" + READ + ADMIN_FILTER + "ORDER BY created_at DESC, id DESC LIMIT #{size} OFFSET #{offset}</script>")
    List<Stored> adminList(String orderNo, String orderStatus, String paymentStatus, int size, long offset);
    @Select("<script> SELECT COUNT(*) FROM orders " + ADMIN_FILTER + "</script>")
    long adminCount(String orderNo, String orderStatus, String paymentStatus);
    @Insert("""
            INSERT INTO orders(order_no,group_buy_id,buyer_user_id,status,payment_status,items_amount_cents,
                discount_cents,delivery_fee_cents,free_delivery_threshold_cents,total_cents,address_snapshot,
                delivery_eta_start,delivery_eta_end,customer_note,idempotency_key,request_hash,payment_expires_at,created_at,updated_at)
            VALUES(#{orderNo},#{groupId},#{userId},'pending_payment','unpaid',#{subtotal},0,#{shipping},#{threshold},#{total},
                #{address},#{etaStart},#{etaEnd},#{note},#{key},#{digest},#{expires},UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(NewOrder order);
    @Insert("""
            INSERT INTO order_items(order_id,sku_id,selected_by_user_id,product_name_snapshot,spec_snapshot,
                unit_price_cents,quantity,line_amount_cents,created_at)
            VALUES(#{orderId},#{line.skuId},#{line.selectedByUserId},#{line.productName},#{line.specName},
                #{line.unitPriceCents},#{line.quantity},#{line.lineAmountCents},UTC_TIMESTAMP(6))
            """)
    void insertLine(@Param("orderId") long orderId, @Param("line") Line line);
    @Update("""
            UPDATE product_skus SET stock_reserved = stock_reserved + #{quantity}, updated_at = UTC_TIMESTAMP(6)
            WHERE id = #{skuId} AND stock_on_hand - stock_reserved >= #{quantity}
            """)
    int reserve(@Param("skuId") long skuId, @Param("quantity") int quantity);
    @Update("UPDATE product_skus SET stock_reserved = stock_reserved - #{quantity}, updated_at = UTC_TIMESTAMP(6) WHERE id = #{skuId} AND stock_reserved >= #{quantity}")
    int release(@Param("skuId") long skuId, @Param("quantity") int quantity);
    @Insert("""
            INSERT INTO inventory_movements(sku_id,order_id,movement_type,on_hand_delta,reserved_delta,reason,actor_user_id,created_at)
            VALUES(#{skuId},#{orderId},#{type},0,#{delta},#{reason},#{userId},UTC_TIMESTAMP(6))
            """)
    void movement(@Param("skuId") long skuId,@Param("orderId") long orderId,@Param("type") String type,
                  @Param("delta") int delta,@Param("reason") String reason,@Param("userId") Long userId);
    @Update("""
            UPDATE orders SET status='cancelled', cancel_reason=#{reason}, cancelled_at=UTC_TIMESTAMP(6),
                cancelled_by_user_id=#{userId}, updated_at=UTC_TIMESTAMP(6) WHERE id=#{id} AND status='pending_payment'
            """)
    int cancel(@Param("id") long id,@Param("userId") Long userId,@Param("reason") String reason);
    @Select("SELECT id FROM orders WHERE status='pending_payment' AND payment_expires_at <= UTC_TIMESTAMP(6) ORDER BY id LIMIT 100")
    List<Long> expired();
    @Update("""
            UPDATE group_buys SET status=#{status},closed_at=UTC_TIMESTAMP(6),close_reason=#{reason},
                closed_by_user_id=#{userId},updated_at=UTC_TIMESTAMP(6) WHERE id=#{id} AND status='locked'
            """)
    void closeGroup(@Param("id") long id,@Param("status") String status,@Param("reason") String reason,@Param("userId") Long userId);
    @Select("SELECT id FROM group_buys WHERE id=#{id} FOR UPDATE")
    Long lockGroup(long id);

    record Stored(long id,String orderNo,Long groupBuyId,long buyerUserId,String status,String paymentStatus,
                  int itemsAmountCents,int discountCents,int deliveryFeeCents,int totalCents,String addressJson,
                  Instant deliveryEtaStart,Instant deliveryEtaEnd,Instant paymentExpiresAt,Instant paidAt,Instant createdAt,String requestHash,
                  String customerNote,String cancelReason,Instant cancelledAt,Long cancelledByUserId) {}
    record Sku(long id,String name,String specName,int priceCents,Integer groupPriceCents,
               int stockOnHand,int stockReserved,String skuStatus,String productStatus,boolean categoryActive) {}
    final class NewOrder {
        public long id;
        public String orderNo;
        public Long groupId;
        public long userId;
        public int subtotal,shipping,threshold,total;
        public String address,note,key,digest;
        public Instant etaStart,etaEnd,expires;
    }
}
