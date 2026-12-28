package com.gym.security;

import com.gym.domain.SysUser;
import com.gym.mapper.UserMapper;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;

@Component
public class JwtUserStateValidator implements OAuth2TokenValidator<Jwt> {

    private final UserMapper userMapper;

    public JwtUserStateValidator(UserMapper userMapper) {
        this.userMapper = userMapper;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        try {
            Long userId = Long.valueOf(token.getSubject());
            SysUser user = userMapper.findById(userId);
            Number tokenVersion = token.getClaim("ver");
            if (user == null
                    || !Integer.valueOf(1).equals(user.getStatus())
                    || tokenVersion == null
                    || user.getTokenVersion() == null
                    || user.getTokenVersion().intValue() != tokenVersion.intValue()) {
                return OAuth2TokenValidatorResult.failure(
                        new OAuth2Error("invalid_token", "账号状态或权限已变更，请重新登录", null));
            }
            return OAuth2TokenValidatorResult.success();
        } catch (Exception ex) {
            return OAuth2TokenValidatorResult.failure(
                    new OAuth2Error("invalid_token", "令牌状态校验失败", null));
        }
    }
}
