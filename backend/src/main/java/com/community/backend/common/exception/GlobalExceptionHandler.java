package com.community.backend.common.exception;

import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.community.backend.common.dto.ApiResponse;

import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestControllerAdvice
public class GlobalExceptionHandler {
//전역 예외 핸들러
	@ExceptionHandler(CustomException.class)
	public ResponseEntity<ApiResponse<Void>> handleCustomException(CustomException e){
		ErrorCode errorCode = e.getErrorCode();
		log.warn("CustomException: {}", errorCode.getMessage());
		return ResponseEntity.status(errorCode.getStatus())
					.body(ApiResponse.error(errorCode.getStatus(), errorCode.getMessage()));
	}
	
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiResponse<Void>> handleValidationException(MethodArgumentNotValidException e){
		String message = e.getBindingResult().getFieldErrors().stream()
						.map(FieldError::getDefaultMessage)
						.collect(Collectors.joining(", "));
		log.warn("Validation failed: {}", message);
		return ResponseEntity.badRequest()
					.body(ApiResponse.error(400, message));
	}
	
	@ExceptionHandler(Exception.class)
	public ResponseEntity<ApiResponse<Void>> handleException(Exception e){
		log.error("Unhandle exception", e);
		return ResponseEntity
				.internalServerError()
				.body(ApiResponse.error(500, "서버 내부 오류가 발생했습니다."));
	}
}
