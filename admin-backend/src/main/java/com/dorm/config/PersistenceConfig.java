package com.dorm.config;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.context.annotation.Configuration;

@Configuration
@MapperScan(
        basePackages = {
            "com.dorm.modules.admin.mapper",
            "com.dorm.business.account.mapper",
            "com.dorm.business.shop.mapper",
            "com.dorm.business.address.mapper",
            "com.dorm.business.catalog.mapper",
            "com.dorm.business.cart.mapper",
            "com.dorm.business.group.mapper",
            "com.dorm.business.order.mapper",
            "com.dorm.business.inventory.mapper",
            "com.dorm.business.payment.mapper",
            "com.dorm.business.refund.mapper",
            "com.dorm.business.delivery.mapper"
        },
        annotationClass = org.apache.ibatis.annotations.Mapper.class)
public class PersistenceConfig {}
