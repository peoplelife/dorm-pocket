package com.dorm.business.inventory.mapper;

import com.dorm.business.inventory.entity.ManualStockMovement;
import com.dorm.business.inventory.model.InventoryManagementModels.*;
import com.dorm.business.inventory.model.StockBalance;

import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface InventoryManagementMapper {
    String VARIANT_COLUMNS = "v.id variant_id,p.id product_id,p.name product_name,v.name variant_name,"
            + "p.status product_status,v.enabled,v.on_hand_quantity,v.reserved_quantity,v.updated_at";
    String VARIANT_FILTER = "<where>"
            + "<if test='filter.variantId != null'> AND v.id=#{filter.variantId}</if>"
            + "<if test='filter.productId != null'> AND p.id=#{filter.productId}</if>"
            + "<if test='filter.keyword != null'> AND (LOCATE(#{filter.keyword},p.name)&gt;0 OR LOCATE(#{filter.keyword},v.name)&gt;0)</if>"
            + "<if test='filter.soldOut != null and filter.soldOut'> AND v.on_hand_quantity=v.reserved_quantity</if>"
            + "<if test='filter.soldOut != null and !filter.soldOut'> AND v.on_hand_quantity&gt;v.reserved_quantity</if>"
            + "</where>";
    String MOVEMENT_FROM = "FROM stock_movements m JOIN product_variants v ON v.id=m.variant_id JOIN products p ON p.id=v.product_id "
            + "LEFT JOIN users u ON m.actor_ref=CONCAT('admin:',u.id) "
            + "LEFT JOIN customers c ON m.actor_ref=CONCAT('customer:',c.id) ";
    String MOVEMENT_FILTER = "<where>"
            + "<if test='filter.variantId != null'> AND m.variant_id=#{filter.variantId}</if>"
            + "<if test='filter.orderId != null'> AND m.order_id=#{filter.orderId}</if>"
            + "<if test='filter.actorRef != null'> AND (m.actor_ref=#{filter.actorRef} OR u.username=#{filter.actorRef} OR c.username=#{filter.actorRef})</if>"
            + "<if test='filter.kind != null'> AND m.kind=#{filter.kind}</if>"
            + "<if test='filter.createdFrom != null'> AND m.created_at&gt;=#{filter.createdFrom}</if>"
            + "<if test='filter.createdTo != null'> AND m.created_at&lt;=#{filter.createdTo}</if>"
            + "</where>";

    @Select("<script>SELECT " + VARIANT_COLUMNS + " FROM product_variants v JOIN products p ON p.id=v.product_id "
            + VARIANT_FILTER + " ORDER BY v.id LIMIT #{limit} OFFSET #{offset}</script>")
    List<VariantBalance> variants(@Param("filter") VariantFilter filter, @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) FROM product_variants v JOIN products p ON p.id=v.product_id " + VARIANT_FILTER + "</script>")
    long countVariants(@Param("filter") VariantFilter filter);

    @Select("SELECT " + VARIANT_COLUMNS + " FROM product_variants v JOIN products p ON p.id=v.product_id WHERE v.id=#{id}")
    VariantBalance variant(@Param("id") long id);

    @Select("SELECT on_hand_quantity,reserved_quantity FROM product_variants WHERE id=#{id} FOR UPDATE")
    StockBalance lock(@Param("id") long id);

    @Update("UPDATE product_variants SET on_hand_quantity=#{target},updated_at=#{now} WHERE id=#{id} AND on_hand_quantity=#{expected} AND reserved_quantity<=#{target}")
    int adjust(@Param("id") long id, @Param("expected") int expected, @Param("target") int target, @Param("now") LocalDateTime now);

    @Insert("INSERT INTO stock_movements(variant_id,order_id,kind,on_hand_delta,reserved_delta,on_hand_after,reserved_after,reason,actor_ref,created_at) "
            + "VALUES(#{row.variantId},NULL,#{row.kind},#{row.onHandDelta},0,#{row.onHandAfter},#{row.reservedAfter},#{row.reason},#{row.actorRef},#{row.createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "row.id", keyColumn = "id")
    int movement(@Param("row") ManualStockMovement row);

    @Select("<script>SELECT m.id,m.variant_id,p.id product_id,p.name product_name,v.name variant_name,m.order_id,m.kind,"
            + "m.on_hand_delta,m.reserved_delta,m.on_hand_after,m.reserved_after,m.reason,m.actor_ref,"
            + "u.username admin_username,c.username customer_username,c.nickname customer_nickname,m.created_at "
            + MOVEMENT_FROM
            + MOVEMENT_FILTER + " ORDER BY m.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<Movement> movements(@Param("filter") MovementFilter filter, @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) " + MOVEMENT_FROM + MOVEMENT_FILTER + "</script>")
    long countMovements(@Param("filter") MovementFilter filter);
}
