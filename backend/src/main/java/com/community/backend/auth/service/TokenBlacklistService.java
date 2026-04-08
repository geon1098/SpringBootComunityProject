package com.community.backend.auth.service;

import java.util.concurrent.TimeUnit;

import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class TokenBlacklistService {

	private final StringRedisTemplate redisTemplate;
	//JWT / 토큰 / 블랙리스트 → 무조건 StringRedisTemplate가 정답
	//private final RedisTemplate<String, String> redisTemplate;
	private static final String BLACKLIST_PREFIX = "BL:";
	
	public void addToBlacklist(String accessToken, long expirationMillis) {
		if(expirationMillis > 0) {
			redisTemplate.opsForValue().set(
					BLACKLIST_PREFIX + accessToken,
					"logout",
					expirationMillis,
					TimeUnit.MILLISECONDS);
		}
	}
	
	public boolean isBlacklisted(String accessToken) {
		return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + accessToken));
	}
}
