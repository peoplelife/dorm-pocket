package com.dorm.business.account.mapper;

import com.dorm.business.account.entity.CustomerEntity;
import com.dorm.business.account.entity.NewCustomerEntity;
import com.dorm.business.account.model.CustomerSession;

import org.apache.ibatis.annotations.*;

import java.time.LocalDateTime;

@Mapper
public interface AccountMapper {
    @Select("SELECT * FROM customers WHERE username=#{username}")
    CustomerEntity username(String username);

    @Select("SELECT * FROM customers WHERE phone=#{phone}")
    CustomerEntity phone(String phone);

    @Select("SELECT * FROM customers WHERE id=#{id} FOR UPDATE")
    CustomerEntity lock(long id);

    @Insert(
            "INSERT INTO customers(username,password_hash,phone,nickname,status,created_at,updated_at) VALUES(#{username},#{passwordHash},#{phone},#{nickname},'active',#{createdAt},#{createdAt})")
    @Options(useGeneratedKeys = true, keyProperty = "id")
    int insert(NewCustomerEntity customer);

    @Update("UPDATE customers SET nickname=#{nickname},updated_at=#{now} WHERE id=#{id}")
    int nickname(
            @Param("id") long id,
            @Param("nickname") String nickname,
            @Param("now") LocalDateTime now);

    @Update(
            "UPDATE customers SET username=#{username},password_hash=#{password},updated_at=#{now} WHERE id=#{id}")
    int password(
            @Param("id") long id,
            @Param("username") String username,
            @Param("password") String password,
            @Param("now") LocalDateTime now);

    @Update("UPDATE customers SET phone=#{phone},updated_at=#{now} WHERE id=#{id}")
    int bind(@Param("id") long id, @Param("phone") String phone, @Param("now") LocalDateTime now);

    @Insert(
            "INSERT INTO customer_sessions(customer_id,token_hash,client_type,expires_at,created_at) VALUES(#{customer},#{hash},#{client},#{expiry},#{now})")
    int session(
            @Param("customer") long customer,
            @Param("hash") byte[] hash,
            @Param("client") String client,
            @Param("expiry") LocalDateTime expiry,
            @Param("now") LocalDateTime now);

    @Select(
            "SELECT s.customer_id,s.token_hash FROM customer_sessions s JOIN customers c ON c.id=s.customer_id WHERE s.token_hash=#{hash} AND s.revoked_at IS NULL AND s.expires_at>#{now} AND c.status='active'")
    CustomerSession authenticate(@Param("hash") byte[] hash, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE customer_sessions SET revoked_at=#{now} WHERE token_hash=#{hash} AND revoked_at IS NULL")
    int revoke(@Param("hash") byte[] hash, @Param("now") LocalDateTime now);

    @Update(
            "UPDATE customer_sessions SET revoked_at=#{now} WHERE customer_id=#{id} AND revoked_at IS NULL")
    int revokeAll(@Param("id") long id, @Param("now") LocalDateTime now);
}
