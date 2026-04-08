package com.community.backend.auth.jwt;

import com.community.backend.common.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint{
// JWT 인증 실패 핸들러
	private final ObjectMapper objectMapper = new ObjectMapper();
	
	@Override
	public void commence(
			HttpServletRequest request,
			HttpServletResponse response,
			AuthenticationException authException
			)throws IOException {
		log.warn("Unauthorized request: {}", request.getRequestURI());
		
		response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
		response.setContentType("application/json;charset=UTF-8");
		
		ApiResponse<Void> body = ApiResponse.error(401, "인증이 필요합니다.");
		response.getWriter().write(objectMapper.writeValueAsString(body));
	}
}
