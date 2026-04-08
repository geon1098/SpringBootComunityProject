package com.community.backend.post.dto;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class PostSearchCondition {

    private String keyword;        // 검색어
    private String searchType;     // TITLE, CONTENT, AUTHOR
}