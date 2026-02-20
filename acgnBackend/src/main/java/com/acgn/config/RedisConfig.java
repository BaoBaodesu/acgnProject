package com.acgn.config;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
public class RedisConfig {

    @Autowired
    private StringRedisTemplate redisTemplate;

    // 保存验证码，有效期 5 分钟
    public void saveCode(String email, String code) {
        try {
            redisTemplate.opsForValue().set("emailCode:" + email, code, 5, TimeUnit.MINUTES);
        } catch (RedisConnectionFailureException ignored) {
        }
    }

    // 获取验证码
    public String getCode(String email) {
        try {
            return redisTemplate.opsForValue().get("emailCode:" + email);
        } catch (RedisConnectionFailureException e) {
            return null;
        }
    }

    // 删除验证码
    public void removeCode(String email) {
        try {
            redisTemplate.delete("emailCode:" + email);
        } catch (RedisConnectionFailureException ignored) {
        }
    }
}
