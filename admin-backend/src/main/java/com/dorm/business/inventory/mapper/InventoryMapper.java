package com.dorm.business.inventory.mapper;

import com.dorm.business.inventory.model.*;
import com.dorm.business.inventory.model.OrderVariantQuantity;
import com.dorm.business.inventory.model.StockBalance;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface InventoryMapper {

    @Select("SELECT inventory_status FROM orders WHERE id=#{id} FOR UPDATE")
    String lockOrder(long id);

    @Select(
            "SELECT variant_id,SUM(quantity) quantity FROM order_items WHERE order_id=#{id} GROUP BY variant_id ORDER BY variant_id")
    List<OrderVariantQuantity> quantities(long id);

    @Select(
            "SELECT on_hand_quantity,reserved_quantity FROM product_variants WHERE id=#{id} FOR UPDATE")
    StockBalance lock(long id);

    @Update(
            "UPDATE product_variants SET reserved_quantity=reserved_quantity+#{quantity},updated_at=#{now} WHERE id=#{id} AND on_hand_quantity-reserved_quantity>=#{quantity}")
    int reserve(long id, int quantity, LocalDateTime now);

    @Update(
            "UPDATE product_variants SET on_hand_quantity=on_hand_quantity-#{quantity},reserved_quantity=reserved_quantity-#{quantity},updated_at=#{now} WHERE id=#{id} AND reserved_quantity>=#{quantity} AND on_hand_quantity>=#{quantity}")
    int commit(long id, int quantity, LocalDateTime now);

    @Update(
            "UPDATE product_variants SET reserved_quantity=reserved_quantity-#{quantity},updated_at=#{now} WHERE id=#{id} AND reserved_quantity>=#{quantity}")
    int release(long id, int quantity, LocalDateTime now);

    @Update(
            "UPDATE orders SET inventory_status=#{status},updated_at=#{now} WHERE id=#{id} AND inventory_status='reserved'")
    int status(long id, String status, LocalDateTime now);

    @Insert(
            "INSERT INTO stock_movements(variant_id,order_id,kind,on_hand_delta,reserved_delta,on_hand_after,reserved_after,reason,actor_ref,created_at) VALUES(#{variant},#{order},#{kind},#{onHandDelta},#{reservedDelta},#{onHandAfter},#{reservedAfter},#{reason},#{actorRef},#{now})")
    void movement(
            long variant,
            long order,
            String kind,
            int onHandDelta,
            int reservedDelta,
            int onHandAfter,
            int reservedAfter,
            String reason,
            String actorRef,
            LocalDateTime now);
}
