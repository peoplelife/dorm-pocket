package com.dorm.business.cart.mapper;

import com.dorm.business.cart.entity.CartItemEntity;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CartMapper {
    @Insert("INSERT INTO customer_carts(customer_id,created_at) VALUES(#{customerId},#{now}) ON DUPLICATE KEY UPDATE customer_id=customer_id")
    int ensureCart(@Param("customerId") long customerId, @Param("now") LocalDateTime now);

    @Select("SELECT customer_id FROM customer_carts WHERE customer_id=#{customerId} FOR UPDATE")
    Long lockCart(long customerId);

    @Select("SELECT id,customer_id,variant_id,quantity,selected,created_at,updated_at FROM cart_items WHERE customer_id=#{customerId} ORDER BY id")
    List<CartItemEntity> list(long customerId);

    @Insert("INSERT INTO cart_items(customer_id,variant_id,quantity,selected,created_at,updated_at) VALUES(#{customerId},#{variantId},#{quantity},1,#{now},#{now})")
    int insert(@Param("customerId") long customerId, @Param("variantId") long variantId,
            @Param("quantity") int quantity, @Param("now") LocalDateTime now);

    @Update("UPDATE cart_items SET quantity=#{quantity},updated_at=#{now} WHERE customer_id=#{customerId} AND variant_id=#{variantId}")
    int quantity(@Param("customerId") long customerId, @Param("variantId") long variantId,
            @Param("quantity") int quantity, @Param("now") LocalDateTime now);

    @Update({"<script>UPDATE cart_items SET selected=#{selected},updated_at=#{now} WHERE customer_id=#{customerId} AND variant_id IN ",
            "<foreach collection='variantIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>"})
    int selection(@Param("customerId") long customerId, @Param("variantIds") List<Long> variantIds,
            @Param("selected") boolean selected, @Param("now") LocalDateTime now);

    @Delete({"<script>DELETE FROM cart_items WHERE customer_id=#{customerId} AND variant_id IN ",
            "<foreach collection='variantIds' item='id' open='(' separator=',' close=')'>#{id}</foreach></script>"})
    int delete(@Param("customerId") long customerId, @Param("variantIds") List<Long> variantIds);

    @Delete("DELETE FROM cart_items WHERE customer_id=#{customerId} AND variant_id=#{variantId} AND quantity<=#{quantity}")
    int deletePurchased(@Param("customerId") long customerId, @Param("variantId") long variantId,
            @Param("quantity") int quantity);

    @Update("UPDATE cart_items SET quantity=quantity-#{quantity},updated_at=#{now} WHERE customer_id=#{customerId} AND variant_id=#{variantId} AND quantity>#{quantity}")
    int subtractPurchased(@Param("customerId") long customerId, @Param("variantId") long variantId,
            @Param("quantity") int quantity, @Param("now") LocalDateTime now);
}
