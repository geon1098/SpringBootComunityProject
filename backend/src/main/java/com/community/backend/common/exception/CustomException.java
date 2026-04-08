package com.community.backend.common.exception;

import lombok.Getter;

@Getter
public class CustomException extends RuntimeException{
//커스텀 예외 클래스
	private final ErrorCode errorCode;
	
	public CustomException(ErrorCode errorCode) {
		super(errorCode.getMessage());
		this.errorCode = errorCode;
	}
}
