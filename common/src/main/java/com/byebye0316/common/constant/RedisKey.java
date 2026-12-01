package com.byebye0316.common.constant;

/** Redis / Redisson key 统一定义，避免散落魔法字符串。 */
public final class RedisKey {

    public static final String PREFIX = "saas:";

    private RedisKey() {
    }

    public static String userToken(String userId) {
        return PREFIX + "user:token:" + userId;
    }

    public static String lock(String biz) {
        return PREFIX + "lock:" + biz;
    }

    public static String rateLimit(String biz) {
        return PREFIX + "rate:" + biz;
    }

    public static String captcha(String captchaId) {
        return PREFIX + "captcha:" + captchaId;
    }

    public static String loginFail(String username, String ip) {
        return PREFIX + "login:fail:" + username + ":" + ip;
    }

    public static String loginLock(String username, String ip) {
        return PREFIX + "login:lock:" + username + ":" + ip;
    }
}
