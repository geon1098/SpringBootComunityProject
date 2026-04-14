package com.community.backend.post.entity;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import com.community.backend.comment.entity.Comment;
import com.community.backend.member.entity.Member;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "posts", indexes = {
		@Index(name = "idx_posts_member_id", columnList = "member_id"),
		@Index(name = "idx_posts_created_at", columnList = "createdAt"),
		@Index(name = "idx_posts_title", columnList = "title"),
		@Index(name = "idx_posts_view_count", columnList = "viewCount")
})
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Post {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@Column(nullable = false, length = 200)
	private String title;
	
	@Column(nullable = false, columnDefinition = "TEXT")
	private String content;
	
	@Column(nullable = false)
	private Long viewCount = 0L;
	
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "member_id", nullable = false)
	private Member member;
	
    @CreationTimestamp
    @Column(updatable = false)
    private LocalDateTime createdAt;
    
    @UpdateTimestamp
    private LocalDateTime updatedAt;

    @Builder
	public Post(String title, String content, Long viewCount, Member member) {
		this.title = title;
		this.content = content;
		this.viewCount = (viewCount != null) ? viewCount : 0L;
		this.member = member;
	}
    
    public void update(String title, String content) {
    	this.title = title;
    	this.content = content;
    }
    
    public void addViewCount(long count) {
    	this.viewCount += count;
    }
    
    public boolean isAuthor(Long memberId) {
    	return this.member.getId().equals(memberId);
    }
    
    @OneToMany(mappedBy = "post", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<Comment> comments = new ArrayList<>();
    
}
