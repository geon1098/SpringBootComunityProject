package com.community.backend.post.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import com.community.backend.post.entity.Post;

public interface PostRepository extends JpaRepository<Post, Long> {

}
