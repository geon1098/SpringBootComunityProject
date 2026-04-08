package com.community.backend.post.dto;

import com.community.backend.post.entity.Post;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
@AllArgsConstructor
public class PostListResponse {

    private Long id;
    private String title;
    private Long viewCount;
    private String authorNickname;
    private int commentCount;
    private LocalDateTime createdAt;

    public static PostListResponse from(Post post, int commentCount) {
        return PostListResponse.builder()
                .id(post.getId())
                .title(post.getTitle())
                .viewCount(post.getViewCount())
                .authorNickname(post.getMember().getNickname())
                .commentCount(commentCount)
                .createdAt(post.getCreatedAt())
                .build();
    }
}