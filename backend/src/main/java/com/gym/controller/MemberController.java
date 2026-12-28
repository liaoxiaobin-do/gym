package com.gym.controller;

import com.gym.common.ApiResponse;
import com.gym.dto.MemberDtos.MemberProfileUpdateRequest;
import com.gym.dto.MemberDtos.MemberProfileView;
import com.gym.security.SecurityUtils;
import com.gym.service.MemberService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/member/profile")
public class MemberController {

    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    public ApiResponse<MemberProfileView> profile() {
        return ApiResponse.ok(memberService.getProfile(SecurityUtils.currentUserId()));
    }

    @PutMapping
    public ApiResponse<MemberProfileView> update(@Valid @RequestBody MemberProfileUpdateRequest request) {
        return ApiResponse.ok(memberService.updateProfile(SecurityUtils.currentUserId(), request));
    }
}
