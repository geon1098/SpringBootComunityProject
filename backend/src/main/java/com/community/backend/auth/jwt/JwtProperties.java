package com.community.backend.auth.jwt;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "jwt")
public class JwtProperties {//JWT 프로퍼티

	private String secret;
	private long accessTokenValidity;
	private long refreshTokenValidity;
}
