package com.community.backend.post.controller;

import com.community.backend.common.dto.ApiResponse;
import com.community.backend.post.dto.*;
import com.community.backend.post.service.PostService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/posts")
@RequiredArgsConstructor
public class PostController {

    private final PostService postService;

    @PostMapping
    public ApiResponse<PostResponse> createPost(
            @AuthenticationPrincipal Long memberId,
            @Valid @RequestBody PostCreateRequest request
    ) {
        PostResponse response = postService.createPost(memberId, request);
        return ApiResponse.success("게시글이 작성되었습니다.", response);
    }

    @GetMapping
    public ApiResponse<Page<PostListResponse>> getPosts(
            PostSearchCondition condition,
            @PageableDefault(size = 10, sort = "createdAt", direction = Sort.Direction.DESC)
            Pageable pageable
    ) {
        Page<PostListResponse> response = postService.getPosts(condition, pageable);
        return ApiResponse.success(response);
    }

    @GetMapping("/{postId}")
    public ApiResponse<PostResponse> getPost(
            @PathVariable("postId") Long postId,
            HttpServletRequest request
    ) {
        String clientId = resolveClientId(request);
        PostResponse response = postService.getPostWithView(postId, clientId);
        return ApiResponse.success(response);
    }

    private String resolveClientId(HttpServletRequest request) {
        String ip = request.getHeader("X-Forwarded-For");
        if (ip == null || ip.isBlank()) {
            ip = request.getRemoteAddr();
        } else {
            ip = ip.split(",")[0].trim();
        }
        return ip;
    }

    @PutMapping("/{postId}")
    public ApiResponse<PostResponse> updatePost(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long postId,
            @Valid @RequestBody PostUpdateRequest request
    ) {
        PostResponse response = postService.updatePost(memberId, postId, request);
        return ApiResponse.success("게시글이 수정되었습니다.", response);
    }

    @DeleteMapping("/{postId}")
    public ApiResponse<Void> deletePost(
            @AuthenticationPrincipal Long memberId,
            @PathVariable Long postId
    ) {
        postService.deletePost(memberId, postId);
        return ApiResponse.success("게시글이 삭제되었습니다.");
    }
}