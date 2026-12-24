package com.yngs.lab.security;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Token 签发/解析/吊销/过期测试。 */
class TokenServiceTest {

    private final CurrentUser user = new CurrentUser(1L, "admin", "管理员", "SYSTEM_ADMIN", "系统管理员");

    @Test
    void issueResolveRevoke() {
        TokenService tokenService = new TokenService(12);
        String token = tokenService.issue(user);
        assertNotNull(token);
        assertEquals(user, tokenService.resolve(token));
        tokenService.revoke(token);
        assertNull(tokenService.resolve(token));
    }

    @Test
    void expiredTokenRejected() {
        TokenService tokenService = new TokenService(-1); // 已过期
        String token = tokenService.issue(user);
        assertNull(tokenService.resolve(token));
    }

    @Test
    void unknownAndBlankTokenRejected() {
        TokenService tokenService = new TokenService(12);
        assertNull(tokenService.resolve("not-exist"));
        assertNull(tokenService.resolve(""));
        assertNull(tokenService.resolve(null));
    }

    @Test
    void roleHelpers() {
        assertTrue(user.isSystemAdmin());
        assertTrue(user.isAdmin());
        CurrentUser borrower = new CurrentUser(2L, "stu", "学生", "BORROWER", "学生借用者");
        assertTrue(borrower.isBorrower());
        assertFalse(borrower.isAdmin());
    }

}
