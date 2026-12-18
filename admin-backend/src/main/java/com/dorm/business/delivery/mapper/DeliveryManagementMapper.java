package com.dorm.business.delivery.mapper;

import com.dorm.business.delivery.model.DeliveryManagementModels.Filter;
import com.dorm.business.order.entity.OrderEntity;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface DeliveryManagementMapper {
    String FILTER = "<where>"
            + "<if test='filter.status != null'> AND d.status=#{filter.status}</if>"
            + "<if test='filter.orderNo != null'> AND LOCATE(#{filter.orderNo},o.order_no)&gt;0</if>"
            + "<if test='filter.buildingName != null'> AND LOCATE(#{filter.buildingName},o.building_name)&gt;0</if>"
            + "<if test='filter.createdFrom != null'> AND d.created_at&gt;=#{filter.createdFrom}</if>"
            + "<if test='filter.createdTo != null'> AND d.created_at&lt;=#{filter.createdTo}</if>"
            + "</where>";

    @Select("<script>SELECT o.* FROM deliveries d JOIN orders o ON o.id=d.order_id " + FILTER
            + " ORDER BY d.created_at DESC,d.id DESC LIMIT #{limit} OFFSET #{offset}</script>")
    List<OrderEntity> page(@Param("filter") Filter filter, @Param("limit") int limit, @Param("offset") long offset);

    @Select("<script>SELECT COUNT(*) FROM deliveries d JOIN orders o ON o.id=d.order_id " + FILTER + "</script>")
    long count(@Param("filter") Filter filter);

    @Select("SELECT COUNT(*) FROM deliveries d JOIN orders o ON o.id=d.order_id WHERE o.lifecycle_status='processing' AND d.status=#{status}")
    long countActive(@Param("status") String status);
}
