package com.dormpocket.modules.user.mapper;

import java.util.List;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Options;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface AddressMapper {

    String READ = """
            SELECT a.id, a.service_location_id, l.building_name, l.delivery_point,
                   a.room, a.contact_name, a.contact_phone, a.is_default
            FROM user_addresses a
            JOIN service_locations l ON l.id = a.service_location_id
            """;

    @Select(READ + "WHERE a.user_id = #{userId} ORDER BY a.is_default DESC, a.id ASC")
    List<AddressRow> list(@Param("userId") long userId);

    @Select(READ + "WHERE a.user_id = #{userId} AND a.id = #{id}")
    AddressRow find(@Param("userId") long userId, @Param("id") long id);

    @Select("SELECT id FROM users WHERE id = #{userId} AND status = 'active' FOR UPDATE")
    Long lockActiveUser(@Param("userId") long userId);

    @Select("SELECT id FROM service_locations WHERE id = #{id} AND is_active = 1 FOR SHARE")
    Long lockActiveLocation(@Param("id") long id);

    @Update("""
            UPDATE user_addresses SET is_default = 0, updated_at = UTC_TIMESTAMP(6)
            WHERE user_id = #{userId} AND is_default = 1
            """)
    void clearDefault(@Param("userId") long userId);

    @Insert("""
            INSERT INTO user_addresses
                (user_id, service_location_id, room, contact_name, contact_phone, is_default, created_at, updated_at)
            VALUES
                (#{userId}, #{serviceLocationId}, #{room}, #{contactName}, #{contactPhone}, #{isDefault},
                 UTC_TIMESTAMP(6), UTC_TIMESTAMP(6))
            """)
    @Options(useGeneratedKeys = true, keyProperty = "id")
    void insert(AddressWrite address);

    @Update("""
            UPDATE user_addresses
            SET service_location_id = #{serviceLocationId}, room = #{room},
                contact_name = #{contactName}, contact_phone = #{contactPhone}, is_default = #{isDefault},
                updated_at = UTC_TIMESTAMP(6)
            WHERE user_id = #{userId} AND id = #{id}
            """)
    void update(AddressWrite address);

    @Delete("DELETE FROM user_addresses WHERE user_id = #{userId} AND id = #{id}")
    int delete(@Param("userId") long userId, @Param("id") long id);

    record AddressRow(long id, long serviceLocationId, String buildingName, String deliveryPoint,
                      String room, String contactName, String contactPhone, boolean isDefault) {
    }

    final class AddressWrite {
        public long id;
        public final long userId;
        public final long serviceLocationId;
        public final String room;
        public final String contactName;
        public final String contactPhone;
        public final boolean isDefault;

        public AddressWrite(long id, long userId, long serviceLocationId, String room,
                            String contactName, String contactPhone, boolean isDefault) {
            this.id = id;
            this.userId = userId;
            this.serviceLocationId = serviceLocationId;
            this.room = room;
            this.contactName = contactName;
            this.contactPhone = contactPhone;
            this.isDefault = isDefault;
        }
    }
}
