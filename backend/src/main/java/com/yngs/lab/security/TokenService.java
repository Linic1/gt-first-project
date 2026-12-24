package com.yngs.lab.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Token 服务：随机 UUID + 过期时间，存内存 Map。
 * 说明：单机演示方案，重启后全部失效、多实例不共享；
 * 生产环境应替换为 JWT（无状态）或 Redis 存储会话。
 */
@Component
public class TokenService {

    private record Session(CurrentUser user, Instant expiresAt) { }

    private final ConcurrentHashMap<String, Session> sessions = new ConcurrentHashMap<>();
    private final long expireHours;

    public TokenService(@Value("${app.token.expire-hours:12}") long expireHours) {
        this.expireHours = expireHours;
    }

    public String issue(CurrentUser user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        sessions.put(token, new Session(user, Instant.now().plus(expireHours, ChronoUnit.HOURS)));
        return token;
    }

    /** 解析 Token，过期或不存在返回 null（并顺手清理过期项）。 */
    public CurrentUser resolve(String token) {
        if (token == null || token.isBlank()) return null;
        Session session = sessions.get(token);
        if (session == null) return null;
        if (!session.expiresAt().isAfter(Instant.now())) {
            sessions.remove(token);
            return null;
        }
        return session.user();
    }

    public void revoke(String token) {
        if (token != null) sessions.remove(token);
    }
}
