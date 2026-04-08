package com.community.backend.member.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.community.backend.member.entity.Member;

public interface MemberRepository extends JpaRepository<Member, Long>{

	Optional<Member> findByEmail(String email);
	
	boolean existsByEmail(String email);
	
	boolean existsByNickname(String nickname);
}
