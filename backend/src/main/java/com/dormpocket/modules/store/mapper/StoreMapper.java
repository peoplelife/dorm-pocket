package com.dormpocket.modules.store.mapper;

import com.dormpocket.modules.store.dto.StoreDtos.ServiceLocation;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface StoreMapper {
    String SETTINGS = """
            SELECT is_open AS isOpen, CAST(business_hours AS CHAR) AS businessHours,
                   delivery_fee_cents AS deliveryFeeCents, free_delivery_threshold_cents AS freeDeliveryThresholdCents,
                   group_min_members AS groupMinMembers, group_max_members AS groupMaxMembers,
                   group_duration_minutes AS groupDurationMinutes, max_active_orders AS maxActiveOrders
            FROM store_settings WHERE id = 1
            """;

    @Select(SETTINGS)
    Settings settings();

    @Select("""
            SELECT CAST(id AS CHAR) AS id, building_name AS buildingName, delivery_point AS deliveryPoint
            FROM service_locations WHERE is_active = 1 ORDER BY sort_order, service_locations.id
            """)
    List<ServiceLocation> serviceLocations();

    @Select("SELECT EXISTS (SELECT 1 FROM service_locations WHERE id = #{id} AND is_active = 1)")
    boolean isActiveLocation(@Param("id") long id);

    record Settings(boolean isOpen, String businessHours, int deliveryFeeCents, int freeDeliveryThresholdCents,
                    int groupMinMembers, int groupMaxMembers, int groupDurationMinutes, Integer maxActiveOrders) {}
}
