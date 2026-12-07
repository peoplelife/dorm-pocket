package com.dorm.business.delivery.mapper;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;

@Mapper
public interface DeliveryMapper {
    @Select("SELECT group_id FROM orders WHERE id=#{orderId}")
    Long group(long orderId);

    @Select("SELECT id FROM shopping_groups WHERE id=#{id} FOR UPDATE")
    Long lockGroup(long id);

    @Select("SELECT lifecycle_status FROM orders WHERE id=#{orderId} FOR UPDATE")
    String lockOrder(long orderId);

    @Select("SELECT status FROM deliveries WHERE order_id=#{orderId} FOR UPDATE")
    String lockDelivery(long orderId);

    @Update(
            "UPDATE deliveries SET status='delivering',courier_name=#{name},courier_phone=#{phone},started_at=#{now},updated_at=#{now} WHERE order_id=#{orderId} AND status='preparing'")
    int start(
            @Param("orderId") long orderId,
            @Param("name") String name,
            @Param("phone") String phone,
            @Param("now") LocalDateTime now);

    @Update(
            "UPDATE deliveries SET status='delivered',delivered_at=#{now},updated_at=#{now} WHERE order_id=#{orderId} AND status='delivering'")
    int delivered(@Param("orderId") long orderId, @Param("now") LocalDateTime now);

    @Insert(
            "INSERT INTO deliveries(order_id,status,created_at,updated_at) VALUES(#{orderId},'preparing',#{now},#{now})")
    int createDelivery(@Param("orderId") long orderId, @Param("now") LocalDateTime now);

    @Select("SELECT id FROM deliveries WHERE order_id=#{orderId}")
    Long delivery(long orderId);

    @Update(
            "UPDATE deliveries SET status='stopped',stopped_at=#{now},updated_at=#{now} WHERE order_id=#{orderId} AND status IN ('preparing','delivering')")
    int stopDelivery(@Param("orderId") long orderId, @Param("now") LocalDateTime now);

    @Select("SELECT status FROM deliveries WHERE order_id=#{orderId} FOR UPDATE")
    String deliveryStatus(long orderId);
}
