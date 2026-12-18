package com.dorm.business.shop.mapper;

import com.dorm.business.shop.model.ShopManagementModels.ManagedShop;
import com.dorm.business.shop.model.ShopManagementModels.ShopUpdate;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

@Mapper
public interface ShopManagementMapper {
    String COLUMNS = "id,name,delivery_fee_cents,free_delivery_threshold_cents,eta_min_minutes,eta_max_minutes,"
            + "payment_timeout_minutes,group_min_members,group_max_members,group_duration_minutes,"
            + "support_contact,user_agreement_url,privacy_policy_url,account_closure_url,updated_at";

    @Select("SELECT " + COLUMNS + " FROM shop_settings WHERE id=1")
    ManagedShop settings();

    @Select("SELECT " + COLUMNS + " FROM shop_settings WHERE id=1 FOR UPDATE")
    ManagedShop lock();

    @Update("UPDATE shop_settings SET name=#{change.name},delivery_fee_cents=#{change.deliveryFeeCents},"
            + "free_delivery_threshold_cents=#{change.freeDeliveryThresholdCents},eta_min_minutes=#{change.etaMinMinutes},"
            + "eta_max_minutes=#{change.etaMaxMinutes},payment_timeout_minutes=#{change.paymentTimeoutMinutes},"
            + "group_min_members=#{change.groupMinMembers},group_max_members=#{change.groupMaxMembers},"
            + "group_duration_minutes=#{change.groupDurationMinutes},support_contact=#{change.supportContact},"
            + "user_agreement_url=#{change.userAgreementUrl},privacy_policy_url=#{change.privacyPolicyUrl},"
            + "account_closure_url=#{change.accountClosureUrl},updated_at=#{now} WHERE id=1 AND updated_at=#{change.expectedUpdatedAt}")
    int update(@Param("change") ShopUpdate change, @Param("now") LocalDateTime now);
}
