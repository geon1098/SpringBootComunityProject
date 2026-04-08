package com.community.backend.comment.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;

@Getter
@NoArgsConstructor
public class CommentCreateRequest {

	@NotBlank(message = "댓글 내용은 필수입니다.")
	@Size(max = 500, message = "댓글은 500자 이내여야 합니다.")
	private String content;
}
