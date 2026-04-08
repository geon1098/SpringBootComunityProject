package com.community.backend.post.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Set;

@Slf4j
@Service
@RequiredArgsConstructor
public class ViewCountService {

    private final StringRedisTemplate redisTemplate;

    private static final String VIEW_COUNT_PREFIX = "post:viewcount:";
    private static final String VIEW_LOG_PREFIX = "post:viewed:";
    private static final Duration VIEW_DUPLICATE_TTL = Duration.ofMinutes(30);

    /**
     * 조회수 증가 (중복 방지 포함)
     * - clientId 기준으로 TTL 내 중복 조회 차단
     * - 이미 조회한 경우 false, 새 조회인 경우 true 반환
     */
    public boolean increaseViewCountIfAbsent(Long postId, String clientId) {
        String viewLogKey = VIEW_LOG_PREFIX + postId + ":" + clientId;

        // SET NX: 키가 없을 때만 저장 (원자적 연산)
        Boolean isNew = redisTemplate.opsForValue()
                .setIfAbsent(viewLogKey, "1", VIEW_DUPLICATE_TTL);

        if (Boolean.TRUE.equals(isNew)) {
            String countKey = VIEW_COUNT_PREFIX + postId;
            redisTemplate.opsForValue().increment(countKey);
            return true;
        }
        return false;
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