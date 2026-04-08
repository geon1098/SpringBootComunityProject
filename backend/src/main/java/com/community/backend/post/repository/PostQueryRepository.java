package com.community.backend.post.repository;

import com.community.backend.post.dto.PostSearchCondition;
import com.community.backend.post.entity.Post;
import com.community.backend.post.entity.QPost;
import com.querydsl.core.types.OrderSpecifier;
import com.querydsl.core.types.dsl.BooleanExpression;
import com.querydsl.jpa.impl.JPAQuery;
import com.querydsl.jpa.impl.JPAQueryFactory;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.support.PageableExecutionUtils;
import org.springframework.stereotype.Repository;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

@Repository
@RequiredArgsConstructor
public class PostQueryRepository {

    private final JPAQueryFactory queryFactory;

    public Page<Post> searchPosts(PostSearchCondition condition, Pageable pageable) {
        QPost post = QPost.post;

        List<Post> content = queryFactory
                .selectFrom(post)
                .join(post.member).fetchJoin()
                .where(searchCondition(condition))
                .orderBy(getOrderSpecifiers(pageable.getSort()))
                .offset(pageable.getOffset())
                .limit(pageable.getPageSize())
                .fetch();

        JPAQuery<Long> countQuery = queryFactory
                .select(post.count())
                .from(post)
                .where(searchCondition(condition));

        return PageableExecutionUtils.getPage(content, pageable, countQuery::fetchOne);
    }

    private BooleanExpression searchCondition(PostSearchCondition condition) {
        if (condition == null || !StringUtils.hasText(condition.getKeyword())) {
            return null;
        }

        QPost post = QPost.post;
        String keyword = condition.getKeyword();
        String searchType = condition.getSearchType();

        if ("TITLE".equalsIgnoreCase(searchType)) {
            return post.title.containsIgnoreCase(keyword);
        } else if ("CONTENT".equalsIgnoreCase(searchType)) {
            return post.content.containsIgnoreCase(keyword);
        } else if ("AUTHOR".equalsIgnoreCase(searchType)) {
            return post.member.nickname.containsIgnoreCase(keyword);
        } else {
            // 기본: 제목 + 내용
            return post.title.containsIgnoreCase(keyword)
                    .or(post.content.containsIgnoreCase(keyword));
        }
    }

    private OrderSpecifier<?>[] getOrderSpecifiers(Sort sort) {
        QPost post = QPost.post;
        List<OrderSpecifier<?>> orders = new ArrayList<>();

        sort.forEach(order -> {
            switch (order.getProperty()) {
                case "createdAt" -> orders.add(
                        order.isAscending() ? post.createdAt.asc() : post.createdAt.desc()
                );
                case "viewCount" -> orders.add(
                        order.isAscending() ? post.viewCount.asc() : post.viewCount.desc()
                );
                default -> orders.add(post.createdAt.desc());
            }
        });

        if (orders.isEmpty()) {
            orders.add(post.createdAt.desc());
        }

        return orders.toArray(new OrderSpecifier[0]);
    }
}