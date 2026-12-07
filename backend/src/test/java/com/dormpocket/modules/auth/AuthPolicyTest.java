package com.dormpocket.modules.auth;

import static org.junit.jupiter.api.Assertions.*;

import com.dormpocket.common.web.ApiException;
import com.dormpocket.modules.auth.service.CredentialsPolicy;
import org.junit.jupiter.api.Test;

class AuthPolicyTest {
    @Test
    void normalizationPreservesPasswordWhitespaceAndCountsUnicodeCharacters() {
        assertEquals("room302", CredentialsPolicy.username(" Room302 "));
        assertThrows(ApiException.class, () -> CredentialsPolicy.username("roomK"));
        String password = " 密码🙂".repeat(4);
        assertEquals(password, CredentialsPolicy.newPassword(password));
        assertThrows(ApiException.class, () -> CredentialsPolicy.newPassword("密码🙂".repeat(4)));
    }
}
