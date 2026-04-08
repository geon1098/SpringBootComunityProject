package com.community.backend.member.controller;

import com.community.backend.common.dto.ApiResponse;
import com.community.backend.member.dto.MemberResponse;
import com.community.backend.member.service.MemberService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/members")
@RequiredArgsConstructor
public class MemberController {

    private final MemberService memberService;

    @GetMapping("/me")
    public ApiResponse<MemberResponse> getMyInfo(@AuthenticationPrincipal Long memberId) {
        MemberResponse response = memberService.getMember(memberId);
        return ApiResponse.success(response);
    }
}