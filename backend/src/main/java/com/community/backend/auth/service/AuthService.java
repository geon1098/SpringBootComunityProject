package com.community.backend.auth.service;

import com.community.backend.auth.dto.LoginRequest;
import com.community.backend.auth.dto.LoginResult;
import com.community.backend.auth.dto.SignUpRequest;
import com.community.backend.auth.dto.TokenResponse;
import com.community.backend.auth.jwt.JwtTokenProvider;
import com.community.backend.common.exception.CustomException;
import com.community.backend.common.exception.ErrorCode;
import com.community.backend.member.dto.MemberResponse;
import com.community.backend.member.entity.Member;
import com.community.backend.member.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.concurrent.TimeUnit;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AuthService {

    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenProvider jwtTokenProvider;
    private final StringRedisTemplate redisTemplate; //RedisTemplate<String, String>에서 StringRedisTemplate로 고쳤음 어차피 문자열만 쓸거기 때문
    private final TokenBlacklistService tokenBlacklistService;
    
    private static final String REFRESH_TOKEN_PREFIX = "RT:";
    private static final String BLACKLIST_PREFIX = "BL:";

    @Transactional
    public MemberResponse signUp(SignUpRequest request) {
        if (memberRepository.existsByEmail(request.getEmail())) {
            throw new CustomException(ErrorCode.DUPLICATE_EMAIL);
        }
        if (memberRepository.existsByNickname(request.getNickname())) {
            throw new CustomException(ErrorCode.DUPLICATE_NICKNAME);
        }

        Member member = Member.builder()
                .email(request.getEmail())
                .password(passwordEncoder.encode(request.getPassword()))
                .nickname(request.getNickname())
                .role(Member.Role.USER)
                .build();

        Member saved = memberRepository.save(member);
        return MemberResponse.from(saved);
    }

    // login 메서드의 리턴 타입을 LoginResult로 변경
    public LoginResult login(LoginRequest request) {
        Member member = memberRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new CustomException(ErrorCode.MEMBER_NOT_FOUND));

        if (!passwordEncoder.matches(request.getPassword(), member.getPassword())) {
            throw new CustomException(ErrorCode.INVALID_PASSWORD);
        }

        String accessToken = jwtTokenProvider.createAccessToken(
                member.getId(), member.getEmail(), member.getRole().name()
        );
        String refreshToken = jwtTokenProvider.createRefreshToken(member.getId());

        // Redis에 Refresh Token 저장
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + member.getId(),
                refreshToken,
                jwtTokenProvider.getRefreshTokenValidity(),
                TimeUnit.MILLISECONDS
        );

        return new LoginResult(accessToken, refreshToken);
    }

    public String getRefreshToken(Long memberId) {
        return redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + memberId);
    }

    public TokenResponse reissue(String refreshToken) {
        Long memberId = jwtTokenProvider.getMemberId(refreshToken);

        String storedToken = redisTemplate.opsForValue().get(REFRESH_TOKEN_PREFIX + memberId);
        if (storedToken == null || !storedToken.equals(refreshToken)) {
            throw new CustomException(ErrorCode.INVALID_TOKEN);
        }

        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEMBER_NOT_FOUND));

        String newAccessToken = jwtTokenProvider.createAccessToken(
                member.getId(), member.getEmail(), member.getRole().name()
        );
        String newRefreshToken = jwtTokenProvider.createRefreshToken(member.getId());

        // Refresh Token 갱신 (Rotation)
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + memberId,
                newRefreshToken,
                jwtTokenProvider.getRefreshTokenValidity(),
                TimeUnit.MILLISECONDS
        );

        return TokenResponse.of(newAccessToken);
    }

    public String createRefreshToken(Long memberId) {
        String refreshToken = jwtTokenProvider.createRefreshToken(memberId);
        redisTemplate.opsForValue().set(
                REFRESH_TOKEN_PREFIX + memberId,
                refreshToken,
                jwtTokenProvider.getRefreshTokenValidity(),
                TimeUnit.MILLISECONDS
        );
        return refreshToken;
    }
    
    public void logout(Long memberId, String accessToken) {
        // 1. Refresh Token 삭제
        redisTemplate.delete(REFRESH_TOKEN_PREFIX + memberId);

        // 2. Access Token 블랙리스트 등록 (남은 유효 시간만큼 TTL 설정)
        try {
            var claims = jwtTokenProvider.parseClaims(accessToken);
            long expiration = claims.getExpiration().getTime() - System.currentTimeMillis();
            if (expiration > 0) {
                redisTemplate.opsForValue().set(
                        BLACKLIST_PREFIX + accessToken,
                        "logout",
                        expiration,
                        TimeUnit.MILLISECONDS
                );
            }
        } catch (Exception e) {
            // 토큰 파싱 실패해도 Refresh Token은 이미 삭제됨 → 무시
        }
    }

    public boolean isBlacklisted(String accessToken) {
        return Boolean.TRUE.equals(redisTemplate.hasKey(BLACKLIST_PREFIX + accessToken));
    }
    
}