package com.community.backend.comment.dto;

import java.time.LocalDateTime;

import com.community.backend.comment.entity.Comment;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

@Getter
@Builder
@AllArgsConstructor
public class CommentResponse {

	private Long id;
	private String content;
	private String authorNickname;
	private Long authorId;
	private LocalDateTime createdAt;
	
	public static CommentResponse from(Comment comment) {
		return CommentResponse.builder()
				.id(comment.getId())
				.content(comment.getContent())
				.authorNickname(comment.getMember().getNickname())
				.authorId(comment.getMember().getId())
				.createdAt(comment.getCreatedAt())
				.build();
	}
}
