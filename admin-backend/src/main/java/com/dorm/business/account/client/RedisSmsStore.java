package com.dorm.business.account.client;

import com.dorm.business.account.config.AuthProperties;
import com.dorm.business.account.security.Tokens;
import com.dorm.business.error.BusinessException;
import com.dorm.business.error.BusinessFailure;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

@Component
public class RedisSmsStore implements SmsStore {
    private final StringRedisTemplate redis;
    private final ObjectMapper json;
    private final AuthProperties settings;

    public RedisSmsStore(StringRedisTemplate redis, ObjectMapper json, AuthProperties settings) {
        this.redis = redis;
        this.json = json;
        this.settings = settings;
    }

    private static String key(String value) {
        return "dorm:sms:" + value;
    }

    @Override
    public void reserveSend(String phone, String source) {
        String script =
                """
            local phone=redis.call('SET',KEYS[1],'1','NX','EX',ARGV[1])
            if not phone then return 0 end
            for i=2,4 do
              local n=redis.call('INCR',KEYS[i])
              if n==1 then redis.call('EXPIRE',KEYS[i],3600) end
              if n>tonumber(ARGV[i]) then return 0 end
            end
            return 1
            """;
        Long allowed =
                execute(
                        script,
                        List.of(
                                key("cooldown:" + phone),
                                key("phone-hour:" + phone),
                                key("source:" + Tokens.digestHex(source)),
                                key("global-hour")),
                        Integer.toString(settings.getSmsCooldownSeconds()),
                        Integer.toString(settings.getSmsPhoneHourlyLimit()),
                        Integer.toString(settings.getSmsSourceHourlyLimit()),
                        Integer.toString(settings.getSmsGlobalHourlyLimit()));
        if (!Long.valueOf(1).equals(allowed))
            throw BusinessException.of(BusinessFailure.RATE_LIMITED);
    }

    @Override
    public void pending(Challenge c) {
        try {
            redis.opsForValue()
                    .set(
                            key("challenge:" + c.id()),
                            json.writeValueAsString(c),
                            Duration.ofSeconds(settings.getSmsLifetimeSeconds()));
            redis.opsForHash().put(key("state:" + c.id()), "phase", "pending");
            redis.opsForHash()
                    .put(
                            key("state:" + c.id()),
                            "attempts",
                            Integer.toString(settings.getSmsMaxAttempts()));
            redis.expire(
                    key("state:" + c.id()), Duration.ofSeconds(settings.getSmsLifetimeSeconds()));
        } catch (Exception error) {
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        }
    }

    @Override
    public void activate(Challenge c) {
        String script =
                """
            if redis.call('EXISTS',KEYS[1])==0 then return 0 end
            local old=redis.call('GET',KEYS[2])
            if old then redis.call('DEL',ARGV[1]..old) end
            redis.call('SET',KEYS[2],ARGV[2],'EX',ARGV[3])
            redis.call('HSET',KEYS[1],'phase','active')
            return 1
            """;
        if (!Long.valueOf(1)
                .equals(
                        execute(
                                script,
                                List.of(key("state:" + c.id()), context(c)),
                                key("state:"),
                                c.id(),
                                Integer.toString(settings.getSmsLifetimeSeconds()))))
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
    }

    @Override
    public Challenge find(String id) {
        try {
            String value = redis.opsForValue().get(key("challenge:" + id));
            if (value == null) return null;
            Challenge c = json.readValue(value, Challenge.class);
            Object phase = redis.opsForHash().get(key("state:" + id), "phase");
            String latest = redis.opsForValue().get(context(c));
            return "active".equals(phase) && id.equals(latest) ? c : null;
        } catch (Exception error) {
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        }
    }

    @Override
    public void wrong(Challenge c) {
        String script =
                """
            if redis.call('HGET',KEYS[1],'phase')~='active' then return 0 end
            local n=redis.call('HINCRBY',KEYS[1],'attempts',-1)
            if n<=0 then redis.call('DEL',KEYS[1]) end
            return n
            """;
        execute(script, List.of(key("state:" + c.id())));
    }

    @Override
    public boolean consume(Challenge c) {
        String script =
                """
            if redis.call('HGET',KEYS[1],'phase')~='active' then return 0 end
            if redis.call('GET',KEYS[2])~=ARGV[1] then return 0 end
            redis.call('HSET',KEYS[1],'phase','consumed')
            return 1
            """;
        return Long.valueOf(1)
                .equals(execute(script, List.of(key("state:" + c.id()), context(c)), c.id()));
    }

    private static String context(Challenge c) {
        return key(
                "latest:"
                        + c.phone()
                        + ":"
                        + c.purpose()
                        + ":"
                        + (c.customerId() == null ? "anonymous" : c.customerId()));
    }

    private Long execute(String script, List<String> keys, String... args) {
        try {
            return redis.execute(
                    new DefaultRedisScript<>(script, Long.class), keys, (Object[]) args);
        } catch (Exception error) {
            throw BusinessException.of(BusinessFailure.DEPENDENCY_UNAVAILABLE);
        }
    }
}
