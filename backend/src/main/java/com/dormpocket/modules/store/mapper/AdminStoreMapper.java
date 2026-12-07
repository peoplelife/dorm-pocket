package com.dormpocket.modules.store.mapper;

import com.dormpocket.modules.store.dto.AdminStoreDtos.AdminServiceLocation;
import com.dormpocket.modules.store.mapper.StoreMapper.Settings;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface AdminStoreMapper {
    String LOCATIONS = """
            SELECT CAST(id AS CHAR) AS id, building_name, delivery_point, is_active, sort_order
            FROM service_locations
            """;

    @Select(StoreMapper.SETTINGS + " FOR UPDATE")
    Settings lockSettings();

    @Update("""
            UPDATE store_settings
            SET is_open = #{isOpen}, business_hours = #{businessHours},
                delivery_fee_cents = #{deliveryFeeCents}, free_delivery_threshold_cents = #{freeDeliveryThresholdCents},
                group_min_members = #{groupMinMembers}, group_max_members = #{groupMaxMembers},
                group_duration_minutes = #{groupDurationMinutes}, max_active_orders = #{maxActiveOrders},
                updated_at = UTC_TIMESTAMP(6)
            WHERE id = 1
            """)
    void updateSettings(Settings settings);

    @Select(LOCATIONS + " ORDER BY sort_order, service_locations.id")
    List<AdminServiceLocation> locations();

    @Select(LOCATIONS + " WHERE id = #{id} FOR UPDATE")
    AdminServiceLocation lockLocation(@Param("id") long id);

    @Insert("""
            INSERT INTO service_locations (building_name, delivery_point, is_active, sort_order)
            VALUES (#{buildingName}, #{deliveryPoint}, #{isActive}, #{sortOrder})
            """)
    void insertLocation(LocationWrite write);

    @Select("SELECT LAST_INSERT_ID()")
    long insertedId();

    @Update("""
            UPDATE service_locations
            SET building_name = #{buildingName}, delivery_point = #{deliveryPoint},
                is_active = #{isActive}, sort_order = #{sortOrder}
            WHERE id = #{id}
            """)
    void updateLocation(LocationWrite write);

    record LocationWrite(long id, String buildingName, String deliveryPoint, boolean isActive, int sortOrder) {}
}
