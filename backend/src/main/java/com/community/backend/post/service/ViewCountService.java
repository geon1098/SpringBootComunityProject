package com.community.backend.post.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ViewCountService {

    private final StringRedisTemplate redisTemplate;

    private static final String VIEW_COUNT_PREFIX = "post:viewcount:";

    /**
     * 게시글 조회수 증가 (Redis)
     */
    public void increaseViewCount(Long postId) {
        String key = VIEW_COUNT_PREFIX + postId;
        redisTemplate.opsForValue().increment(key);
    }

    /**
     * Redis에 저장된 조회수 조회
     */
    public long getViewCountFromRedis(Long postId) {
        String key = VIEW_COUNT_PREFIX + postId;
        String value = redisTemplate.opsForValue().get(key);
        return value != null ? Long.parseLong(value) : 0L;
    }

    /**
     * Redis에 미반영된 조회수가 있는 모든 게시글 ID 조회
     */
    public Set<String> getPostIdsWithPendingViewCounts() {
        return redisTemplate.keys(VIEW_COUNT_PREFIX + "*");
    }

    /**
     * Redis 조회수를 가져오고 삭제 (원자적으로)
     */
    public long getAndResetViewCount(Long postId) {
        String key = VIEW_COUNT_PREFIX + postId;
        String value = redisTemplate.opsForValue().getAndDelete(key);
        return value != null ? Long.parseLong(value) : 0L;
    }

    /**
     * 키에서 postId 추출
     */
    public Long extractPostId(String key) {
        return Long.parseLong(key.replace(VIEW_COUNT_PREFIX, ""));
    }
}