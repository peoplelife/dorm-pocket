package com.dorm.business.address.mapper;

import com.dorm.business.address.entity.CustomerAddress;
import com.dorm.business.address.model.AddressModels.*;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface AddressMapper {
    String COLUMNS =
            "id,customer_id,building_name,room,recipient_name,recipient_phone,is_default,created_at,updated_at";

    @Select(
            "SELECT "
                    + COLUMNS
                    + " FROM customer_addresses WHERE customer_id=#{customerId} ORDER BY is_default DESC,created_at DESC,id DESC")
    List<CustomerAddress> list(long customerId);

    @Select(
            "SELECT "
                    + COLUMNS
                    + " FROM customer_addresses WHERE id=#{id} AND customer_id=#{customerId}")
    CustomerAddress owned(@Param("id") long id, @Param("customerId") long customerId);

    @Select("SELECT id FROM customers WHERE id=#{customerId} FOR UPDATE")
    Long lockCustomer(long customerId);

    @Update(
            "UPDATE customer_addresses SET is_default=0,updated_at=#{now} WHERE customer_id=#{customerId} AND is_default=1")
    int clearDefault(@Param("customerId") long customerId, @Param("now") LocalDateTime now);

    @Insert(
            "INSERT INTO customer_addresses(customer_id,building_name,room,recipient_name,recipient_phone,is_default,created_at,updated_at) VALUES(#{customerId},#{buildingName},#{room},#{recipientName},#{recipientPhone},#{isDefault},#{createdAt},#{updatedAt})")
    int insert(CustomerAddress row);

    @Select("SELECT LAST_INSERT_ID()")
    long insertedId();

    @Update(
            "UPDATE customer_addresses SET building_name=#{buildingName},room=#{room},recipient_name=#{recipientName},recipient_phone=#{recipientPhone},is_default=#{isDefault},updated_at=#{updatedAt} WHERE id=#{id} AND customer_id=#{customerId}")
    int update(CustomerAddress row);

    @Delete("DELETE FROM customer_addresses WHERE id=#{id} AND customer_id=#{customerId}")
    int delete(@Param("id") long id, @Param("customerId") long customerId);

    @Select("SELECT customer_id FROM customer_addresses WHERE id=#{id}")
    Long owner(long id);
}
