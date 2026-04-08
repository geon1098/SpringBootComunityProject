package com.community.backend.common;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.community.backend.common.dto.ApiResponse;

@RestController
public class HealthCheckController {

	@GetMapping("/api/health")
	public ApiResponse<String> healthCheck(){
		return ApiResponse.success("서버가 정상 동작 중입니다.",null);
	}
}
