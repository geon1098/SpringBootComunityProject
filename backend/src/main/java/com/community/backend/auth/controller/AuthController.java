package com.community.backend.auth.controller;

import com.community.backend.auth.dto.LoginRequest;
import com.community.backend.auth.dto.LoginResult;
import com.community.backend.auth.dto.SignUpRequest;
import com.community.backend.auth.dto.TokenResponse;
import com.community.backend.auth.service.AuthService;
import com.community.backend.common.dto.ApiResponse;
import com.community.backend.common.exception.CustomException;
import com.community.backend.common.exception.ErrorCode;
import com.community.backend.member.dto.MemberResponse;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;

@RestController
@RequestMapping("/api/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    @PostMapping("/signup")
    public ApiResponse<MemberResponse> signUp(@Valid @RequestBody SignUpRequest request) {
        MemberResponse response = authService.signUp(request);
        return ApiResponse.success("회원가입이 완료되었습니다.", response);
    }

    @PostMapping("/login")
    public ApiResponse<TokenResponse> login(
            @Valid @RequestBody LoginRequest request,
            HttpServletResponse response
    ) {
        LoginResult result = authService.login(request);

        // Refresh Token을 HttpOnly 쿠키로 설정
        Cookie cookie = new Cookie("refreshToken", result.getRefreshToken());
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // 운영 환경에서는 true
        cookie.setPath("/");
        cookie.setMaxAge(7 * 24 * 60 * 60); // 7일
        response.addCookie(cookie);

        return ApiResponse.success("로그인에 성공했습니다.", TokenResponse.of(result.getAccessToken()));
    }

    @PostMapping("/logout")
    public ApiResponse<Void> logout(
    		HttpServletRequest request,
    		HttpServletResponse response,
    		@ AuthenticationPrincipal Long memberId) {
        // Authorization 헤더에서 memberId 추출은 Security Filter에서 처리
        // 여기서는 쿠키의 Refresh Token 삭제 + Redis 삭제
    	
    	String accessToken = resolveToken(request);
    	authService.logout(memberId, accessToken);
    	
        Cookie cookie = new Cookie("refreshToken", null);
        cookie.setHttpOnly(true);
        cookie.setSecure(false); // 개발 환경에서는 false, 운영에서는 true
        cookie.setPath("/");
        cookie.setMaxAge(0);
        response.addCookie(cookie);

        return ApiResponse.success("로그아웃되었습니다.");
    }
    @PostMapping("/reissue")
    public ApiResponse<TokenResponse> reissue(HttpServletRequest request, HttpServletResponse response) {
        String refreshToken = extractRefreshTokenFromCookie(request);
        if (refreshToken == null) {
            throw new CustomException(ErrorCode.INVALID_TOKEN);
        }

        TokenResponse tokenResponse = authService.reissue(refreshToken);

        return ApiResponse.success("토큰이 재발급되었습니다.", tokenResponse);
    }

    private String extractRefreshTokenFromCookie(HttpServletRequest request) {
        if (request.getCookies() == null) return null;
        return Arrays.stream(request.getCookies())
                .filter(c -> "refreshToken".equals(c.getName()))
                .map(Cookie::getValue)
                .findFirst()
                .orElse(null);
    }
    
    private String resolveToken(HttpServletRequest request) {
    	String bearerToken = request.getHeader("Authorization");
    	if(bearerToken != null && bearerToken.startsWith("Bearer")) {
    		return bearerToken.substring(7);
    	}
    	return null;
    }
}