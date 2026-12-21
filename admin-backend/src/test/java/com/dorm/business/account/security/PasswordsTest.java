package com.dorm.business.account.security;

import static org.assertj.core.api.Assertions.*;

import com.dorm.business.error.BusinessException;

import org.junit.jupiter.api.Test;

class PasswordsTest {
    @Test
    void fieldErrorsMatchRegistrationOrPasswordChangeInput() {
        var passwords = new Passwords();
        for (String value : new String[] {"short", "111111111111111"}) {
            assertThatThrownBy(() -> passwords.encode(value, "password"))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            error ->
                                    assertThat(
                                                    ((BusinessException.Fields) error.details())
                                                            .fields()
                                                            .getFirst()
                                                            .field())
                                            .isEqualTo("password"));
            assertThatThrownBy(() -> passwords.validateNew(value))
                    .isInstanceOfSatisfying(
                            BusinessException.class,
                            error ->
                                    assertThat(
                                                    ((BusinessException.Fields) error.details())
                                                            .fields()
                                                            .getFirst()
                                                            .field())
                                            .isEqualTo("newPassword"));
        }
    }
}
