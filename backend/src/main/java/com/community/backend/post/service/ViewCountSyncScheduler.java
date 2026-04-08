package com.community.backend.post.service;

import com.community.backend.post.entity.Post;
import com.community.backend.post.repository.PostRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

@Slf4j
@Component
@RequiredArgsConstructor
public class ViewCountSyncScheduler {

    private final ViewCountService viewCountService;
    private final PostRepository postRepository;

    /**
     * 5분마다 Redis → DB 조회수 동기화
     */
    @Scheduled(fixedRate = 300000)  // 5분 = 300,000ms
    @Transactional
    public void syncViewCounts() {
        Set<String> keys = viewCountService.getPostIdsWithPendingViewCounts();
        if (keys == null || keys.isEmpty()) {
            return;
        }

        log.info("조회수 동기화 시작: {} 건", keys.size());

        int successCount = 0;
        for (String key : keys) {
            try {
                Long postId = viewCountService.extractPostId(key);
                long count = viewCountService.getAndResetViewCount(postId);

                if (count > 0) {
                    postRepository.findById(postId).ifPresent(post -> {
                        post.addViewCount(count);
                    });
                    successCount++;
                }
            } catch (Exception e) {
                log.error("조회수 동기화 실패 - key: {}", key, e);
            }
        }

        log.info("조회수 동기화 완료: {}/{} 건", successCount, keys.size());
    }
}