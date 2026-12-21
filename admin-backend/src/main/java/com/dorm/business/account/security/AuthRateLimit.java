package com.dorm.business.account.security;

import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class AuthRateLimit {
    private final StringRedisTemplate redis;
    private final AuthProperties settings;

    public AuthRateLimit(StringRedisTemplate redis, AuthProperties settings) {
        this.redis = redis;
        this.settings = settings;
    }

    public void check(String identity, String source) {
        String script =
                """
            for i=1,#KEYS do
              local n=redis.call('INCR',KEYS[i])
              if n==1 then redis.call('EXPIRE',KEYS[i],60) end
              if n>tonumber(ARGV[1]) then return 0 end
            end
            return 1
            """;
        try {
            Long value =
                    redis.execute(
                            new DefaultRedisScript<>(script, Long.class),
                            List.of(
                                    "dorm:auth:identity:" + Tokens.digestHex(identity),
                                    "dorm:auth:source:" + Tokens.digestHex(source)),
                            Integer.toString(settings.getAuthAttemptsPerMinute()));
            if (!Long.valueOf(1).equals(value))
                throw BusinessException.of(BusinessFailure.RATE_LIMITED);
        } catch (BusinessException error) {
            throw error;
        } catch (Exception error) {
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        }
    }
}
