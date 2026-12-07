package com.dormpocket.modules.inventory.mapper;

import com.dormpocket.modules.inventory.dto.InventoryDtos.InventoryItem;
import com.dormpocket.modules.inventory.dto.InventoryDtos.Movement;
import java.util.List;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface InventoryMapper {
    String PRODUCT_FILTER = "<if test='productId != null'> WHERE s.product_id = #{productId} </if>";

    @Select("<script>SELECT COUNT(*) FROM product_skus s " + PRODUCT_FILTER + "</script>")
    long countInventory(@Param("productId") Long productId);

    @Select("""
            <script>
            SELECT CAST(s.id AS CHAR) AS sku_id, p.name AS product_name, s.spec_name,
                   s.stock_on_hand, s.stock_reserved, s.stock_on_hand - s.stock_reserved AS available_stock
            FROM product_skus s JOIN products p ON p.id = s.product_id
            """ + PRODUCT_FILTER + " ORDER BY s.id LIMIT #{limit} OFFSET #{offset}</script>")
    List<InventoryItem> inventory(@Param("productId") Long productId, @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT id FROM product_skus WHERE id = #{skuId}")
    Long findSku(long skuId);

    @Select("SELECT COUNT(*) FROM inventory_movements WHERE sku_id = #{skuId}")
    long countMovements(long skuId);

    @Select("""
            SELECT CAST(id AS CHAR) AS id, movement_type, on_hand_delta, reserved_delta,
                   reason, CAST(actor_user_id AS CHAR) AS actor_user_id, created_at
            FROM inventory_movements WHERE sku_id = #{skuId}
            ORDER BY created_at DESC, id DESC LIMIT #{limit} OFFSET #{offset}
            """)
    List<Movement> movements(@Param("skuId") long skuId, @Param("limit") int limit, @Param("offset") long offset);

    @Select("SELECT stock_on_hand, stock_reserved FROM product_skus WHERE id = #{skuId} FOR UPDATE")
    Stock lockStock(long skuId);

    @Select("""
            SELECT id, request_hash FROM inventory_movements
            WHERE actor_user_id = #{actorId} AND sku_id = #{skuId} AND idempotency_key = #{key}
            """)
    StoredAdjustment existing(@Param("actorId") long actorId, @Param("skuId") long skuId, @Param("key") String key);

    @Update("UPDATE product_skus SET stock_on_hand = #{onHand}, updated_at = UTC_TIMESTAMP(6) WHERE id = #{skuId}")
    int setOnHand(@Param("skuId") long skuId, @Param("onHand") int onHand);

    @Insert("""
            INSERT INTO inventory_movements
                (sku_id, movement_type, on_hand_delta, reserved_delta, reason, actor_user_id, idempotency_key,
                 request_hash, created_at)
            VALUES (#{skuId}, 'adjust', #{delta}, 0, #{reason}, #{actorId}, #{key}, #{hash}, UTC_TIMESTAMP(6))
            """)
    int insertAdjustment(@Param("skuId") long skuId, @Param("delta") int delta, @Param("reason") String reason,
                         @Param("actorId") long actorId, @Param("key") String key, @Param("hash") String hash);

    record Stock(int stockOnHand, int stockReserved) {}

    record StoredAdjustment(long id, String requestHash) {}
}
