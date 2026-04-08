package com.community.backend.member.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "members")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Member {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;
	
	@Column(nullable = false, unique = true, length = 100)
	private String email;
	
	@Column(nullable = false)
	private String password;
	
	@Column(nullable = false, unique = true, length = 30)
	private String nickname;
	
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
	private Role role;
	
    @CreationTimestamp
    @Column(updatable = false)
	private LocalDateTime createdAt;
	
    @UpdateTimestamp
	private LocalDateTime updatedAt;

    @Builder
	public Member(String email, String password, String nickname, Role role) {
		super();
		this.email = email;
		this.password = password;
		this.nickname = nickname;
		this.role = role;
	}
	
	public enum Role {
		USER,ADMIN
	}
	
	
	
	
}
