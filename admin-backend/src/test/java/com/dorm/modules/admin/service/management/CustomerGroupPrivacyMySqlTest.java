package com.dorm.modules.admin.service.management;

import static org.assertj.core.api.Assertions.*;

import com.dorm.common.exception.BizException;
import com.dorm.common.exception.BusinessError;
import com.dorm.common.security.AuthenticatedUser;
import com.dorm.common.security.PermissionChecker;
import com.dorm.testsupport.MySqlTestSupport;
import com.fasterxml.jackson.databind.json.JsonMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

import java.util.List;

@EnabledIfEnvironmentVariable(named = "DORM_TEST_JDBC_URL", matches = ".+")
class CustomerGroupPrivacyMySqlTest {
    @Test
    void groupReaderCannotSeeInvitationOrFullShippingOrMemberPhoneWithoutSeparateLiveGrants() throws Exception {
        assertThatCode(() -> Class.forName("com.dorm.modules.admin.service.management.group.AdminGroupService")).doesNotThrowAnyException();
        try (var db = new MySqlTestSupport()) {
            db.jdbc.update("INSERT INTO customers(id,phone,nickname,status,created_at,updated_at) VALUES(1,'13800138000','同学','active',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO shopping_groups(id,host_customer_id,invitation_code,status,version,min_members,max_members,expires_at,building_name,room,recipient_name,recipient_phone,created_at,updated_at) VALUES(1,1,'0123456789abcdef0123456789abcdef','open',1,2,5,DATE_ADD(UTC_TIMESTAMP(6),INTERVAL 1 HOUR),'敏感楼栋','301','私密联系人','13900139000',UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            db.jdbc.update("INSERT INTO shopping_group_members(id,group_id,customer_id,joined_at,created_at,updated_at) VALUES(1,1,1,UTC_TIMESTAMP(6),UTC_TIMESTAMP(6),UTC_TIMESTAMP(6))");
            Class<?> mapperType = Class.forName("com.dorm.business.group.mapper.GroupManagementMapper");
            Class<?> domainType = Class.forName("com.dorm.business.group.service.GroupManagementService");
            Object domain = domainType.getConstructor(mapperType).newInstance(db.mapper(mapperType));
            PermissionChecker denyOptional = (actor, permissions) -> { throw new BizException(BusinessError.PERMISSION_DENIED); };
            Class<?> entryType = Class.forName("com.dorm.modules.admin.service.management.group.AdminGroupService");
            Object entry = entryType.getConstructor(domainType, PermissionChecker.class).newInstance(domain, denyOptional);
            Object response = entryType.getMethod("detail", AuthenticatedUser.class, String.class)
                    .invoke(entry, new AuthenticatedUser(7, "reader", List.of("clerk")), "1");
            var json = JsonMapper.builder().addModule(new JavaTimeModule()).build().valueToTree(response);
            assertThat(json.has("invitationCode")).isFalse();
            assertThat(json.path("shipping").isNull()).isTrue();
            assertThat(json.path("members").get(0).path("phone").asText()).isEqualTo("138****8000");
            assertThat(json.toString()).doesNotContain("0123456789abcdef", "敏感楼栋", "私密联系人", "13900139000", "13800138000", "passwordHash", "token");
        }
    }
}
