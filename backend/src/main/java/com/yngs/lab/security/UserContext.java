package com.yngs.lab.security;

/**
 * 当前用户 ThreadLocal 上下文：拦截器 preHandle 写入、afterCompletion 清理，
 * 防止线程池复用导致串号。
 */
public final class UserContext {

    private static final ThreadLocal<CurrentUser> HOLDER = new ThreadLocal<>();

    private UserContext() { }

    public static void set(CurrentUser user) { HOLDER.set(user); }
    public static CurrentUser get() { return HOLDER.get(); }
    public static void clear() { HOLDER.remove(); }
}
