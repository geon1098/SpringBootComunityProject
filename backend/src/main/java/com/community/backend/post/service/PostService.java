package com.community.backend.post.service;

import com.community.backend.comment.repository.CommentRepository;
import com.community.backend.common.exception.CustomException;
import com.community.backend.common.exception.ErrorCode;
import com.community.backend.member.entity.Member;
import com.community.backend.member.repository.MemberRepository;
import com.community.backend.post.dto.*;
import com.community.backend.post.entity.Post;
import com.community.backend.post.repository.PostQueryRepository;
import com.community.backend.post.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class PostService {

    private final PostRepository postRepository;
    private final PostQueryRepository postQueryRepository;
    private final MemberRepository memberRepository;
    private final CommentRepository commentRepository;
    private final ViewCountService viewCountService;
    
    @Transactional
    public PostResponse createPost(Long memberId, PostCreateRequest request) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new CustomException(ErrorCode.MEMBER_NOT_FOUND));

        Post post = Post.builder()
                .title(request.getTitle())
                .content(request.getContent())
                .member(member)
                .build();

        Post saved = postRepository.save(post);
        return PostResponse.from(saved);
    }

    public Page<PostListResponse> getPosts(PostSearchCondition condition, Pageable pageable) {
        Page<Post> posts = postQueryRepository.searchPosts(condition, pageable);
        return posts.map(post -> PostListResponse.from(
                post,
                commentRepository.countByPostId(post.getId())
        ));
    }

    public PostResponse getPost(Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        // Redis에 조회수 증가
        viewCountService.increaseViewCount(postId);

        // 응답에는 DB 조회수 + Redis 미반영 조회수 합산
        long redisCount = viewCountService.getViewCountFromRedis(postId);
        PostResponse response = PostResponse.from(post);

        return PostResponse.builder()
                .id(response.getId())
                .title(response.getTitle())
                .content(response.getContent())
                .viewCount(post.getViewCount() + redisCount)
                .authorNickname(response.getAuthorNickname())
                .authorId(response.getAuthorId())
                .createdAt(response.getCreatedAt())
                .updatedAt(response.getUpdatedAt())
                .build();
    }

    @Transactional
    public PostResponse updatePost(Long memberId, Long postId, PostUpdateRequest request) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        if (!post.isAuthor(memberId)) {
            throw new CustomException(ErrorCode.POST_ACCESS_DENIED);
        }

        post.update(request.getTitle(), request.getContent());
        return PostResponse.from(post);
    }

    @Transactional
    public void deletePost(Long memberId, Long postId) {
        Post post = postRepository.findById(postId)
                .orElseThrow(() -> new CustomException(ErrorCode.POST_NOT_FOUND));

        if (!post.isAuthor(memberId)) {
            throw new CustomException(ErrorCode.POST_ACCESS_DENIED);
        }

        postRepository.delete(post);
    }
}