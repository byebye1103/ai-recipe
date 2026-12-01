package com.byebye0316.common.utils;

import com.byebye0316.common.constant.RedisKey;
import lombok.RequiredArgsConstructor;
import org.redisson.api.RAtomicLong;
import org.redisson.api.RBucket;
import org.redisson.api.RLock;
import org.redisson.api.RRateLimiter;
import org.redisson.api.RateType;
import org.redisson.api.RedissonClient;
import org.redisson.client.codec.Codec;
import org.redisson.codec.JsonJacksonCodec;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.concurrent.TimeUnit;
import java.util.function.Supplier;

/** Redisson 常用能力封装：缓存、分布式锁、限流。 */
@Component
@RequiredArgsConstructor
public class RedissonUtil {

    private static final Codec CODEC = JsonJacksonCodec.INSTANCE;

    private final RedissonClient redissonClient;

    public <T> void set(String key, T value) {
        bucket(key).set(value);
    }

    public <T> void set(String key, T value, Duration ttl) {
        if (ttl == null) {
            set(key, value);
        } else {
            bucket(key).set(value, ttl);
        }
    }

    public <T> T get(String key) {
        return this.<T>bucket(key).get();
    }

    public boolean delete(String key) {
        return bucket(key).delete();
    }

    public boolean exists(String key) {
        return bucket(key).isExists();
    }

    public boolean expire(String key, Duration ttl) {
        return bucket(key).expire(ttl);
    }

    /** 自增计数，首次写入时设置过期时间。返回自增后的值。 */
    public long increment(String key, Duration ttl) {
        RAtomicLong counter = redissonClient.getAtomicLong(key);
        long value = counter.incrementAndGet();
        if (counter.remainTimeToLive() <= 0) {
            counter.expire(ttl);
        }
        return value;
    }

    public long getCount(String key) {
        return redissonClient.getAtomicLong(key).get();
    }

    /** 带超时的分布式锁；拿不到锁抛异常，finally 自动释放。 */
    public <T> T executeWithLock(String biz, Duration wait, Duration lease, Supplier<T> action) {
        RLock lock = redissonClient.getLock(RedisKey.lock(biz));
        boolean locked = false;
        try {
            locked = lock.tryLock(wait.toMillis(), lease.toMillis(), TimeUnit.MILLISECONDS);
            if (!locked) {
                throw new IllegalStateException("获取分布式锁失败: " + biz);
            }
            return action.get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("获取分布式锁被中断: " + biz, e);
        } finally {
            if (locked && lock.isHeldByCurrentThread()) {
                lock.unlock();
            }
        }
    }

    /** 固定窗口限流：window 内最多 permits 次。 */
    public boolean tryAcquireRateLimit(String biz, long permits, Duration window) {
        RRateLimiter limiter = redissonClient.getRateLimiter(RedisKey.rateLimit(biz));
        limiter.trySetRate(RateType.OVERALL, permits, window);
        return limiter.tryAcquire();
    }

    private <T> RBucket<T> bucket(String key) {
        return redissonClient.getBucket(key, CODEC);
    }
}
