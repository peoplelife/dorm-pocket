package com.dorm.business.shop.mapper;

import com.dorm.business.shop.entity.ShopSettings;
import com.dorm.business.shop.model.ShopModels.*;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface ShopMapper {
    @Select(
            "SELECT id,name,delivery_fee_cents,free_delivery_threshold_cents,eta_min_minutes,eta_max_minutes,payment_timeout_minutes,group_min_members,group_max_members,group_duration_minutes,support_contact,user_agreement_url,privacy_policy_url,account_closure_url FROM shop_settings WHERE id=1")
    ShopSettings settings();
}
