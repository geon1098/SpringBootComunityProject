package com.community.backend.comment.controller;

import com.community.backend.comment.dto.CommentCreateRequest;
import com.community.backend.comment.dto.CommentResponse;
import com.community.backend.comment.service.CommentService;
import com.community.backend.common.dto.ApiResponse;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/posts/{postId}/comments")
@RequiredArgsConstructor
public class CommentController {

    private final CommentService commentService;

    @PostMapping
    public ApiResponse<CommentResponse> createComment(
            @AuthenticationPrincipal Long memberId,
            @PathVariable("postId") Long postId,
            @Valid @RequestBody CommentCreateRequest request
    ) {
        CommentResponse response = commentService.createComment(memberId, postId, request);
        return ApiResponse.success("댓글이 작성되었습니다.", response);
    }

    @GetMapping
    public ApiResponse<List<CommentResponse>> getComments(@PathVariable("postId") Long postId) {
        List<CommentResponse> response = commentService.getComments(postId);
        return ApiResponse.success(response);
    }

    @DeleteMapping("/{commentId}")
    public ApiResponse<Void> deleteComment(
            @AuthenticationPrincipal Long memberId,
            @PathVariable("postId") Long postId,
            @PathVariable("commentId") Long commentId
    ) {
        commentService.deleteComment(memberId, commentId);
        return ApiResponse.success("댓글이 삭제되었습니다.");
    }
}