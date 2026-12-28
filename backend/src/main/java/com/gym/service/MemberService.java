package com.gym.service;

import com.gym.common.BusinessException;
import com.gym.domain.MemberProfile;
import com.gym.domain.SysUser;
import com.gym.dto.MemberDtos.MemberProfileUpdateRequest;
import com.gym.dto.MemberDtos.MemberProfileView;
import com.gym.mapper.MemberProfileMapper;
import com.gym.mapper.UserMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MemberService {

    private final UserMapper userMapper;
    private final MemberProfileMapper memberProfileMapper;
    private final AuditService auditService;

    public MemberService(UserMapper userMapper,
                         MemberProfileMapper memberProfileMapper,
                         AuditService auditService) {
        this.userMapper = userMapper;
        this.memberProfileMapper = memberProfileMapper;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAuthority('profile:view')")
    public MemberProfileView getProfile(Long userId) {
        SysUser user = requireUser(userId);
        MemberProfile profile = requireProfile(userId);
        return toView(user, profile);
    }

    @PreAuthorize("hasAuthority('profile:update')")
    @Transactional
    public MemberProfileView updateProfile(Long userId, MemberProfileUpdateRequest request) {
        SysUser user = requireUser(userId);
        MemberProfile profile = requireProfile(userId);
        profile.setGender(trimToNull(request.gender()));
        profile.setBirthday(request.birthday());
        profile.setHeightCm(request.heightCm());
        profile.setWeightKg(request.weightKg());
        profile.setEmergencyContact(trimToNull(request.emergencyContact()));
        memberProfileMapper.updateByUserId(profile);
        auditService.log("PROFILE_UPDATE", "MEMBER_PROFILE", userId, "会员更新个人资料");
        return toView(user, memberProfileMapper.findByUserId(userId));
    }

    private SysUser requireUser(Long userId) {
        SysUser user = userMapper.findById(userId);
        if (user == null) {
            throw BusinessException.notFound("用户不存在");
        }
        return user;
    }

    private MemberProfile requireProfile(Long userId) {
        MemberProfile profile = memberProfileMapper.findByUserId(userId);
        if (profile == null) {
            throw BusinessException.notFound("会员档案不存在");
        }
        return profile;
    }

    private MemberProfileView toView(SysUser user, MemberProfile profile) {
        return new MemberProfileView(
                user.getId(),
                user.getUsername(),
                user.getDisplayName(),
                user.getPhone(),
                profile.getGender(),
                profile.getBirthday(),
                profile.getHeightCm(),
                profile.getWeightKg(),
                profile.getMembershipLevel(),
                profile.getMembershipExpireAt(),
                profile.getEmergencyContact()
        );
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
