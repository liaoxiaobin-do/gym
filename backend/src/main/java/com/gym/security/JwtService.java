package com.gym.security;

import com.gym.config.AppProperties;
import com.gym.dto.AuthDtos.UserInfo;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class JwtService {

    private final JwtEncoder jwtEncoder;
    private final AppProperties properties;

    public JwtService(JwtEncoder jwtEncoder, AppProperties properties) {
        this.jwtEncoder = jwtEncoder;
        this.properties = properties;
    }

    public String issueAccessToken(UserInfo user, int tokenVersion) {
        Instant now = Instant.now();
        Instant expiresAt = now.plus(properties.getSecurity().getJwt().getAccessTokenTtl());
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer(properties.getSecurity().getJwt().getIssuer())
                .issuedAt(now)
                .expiresAt(expiresAt)
                .subject(String.valueOf(user.id()))
                .id(UUID.randomUUID().toString())
                .claim("username", user.username())
                .claim("displayName", user.displayName())
                .claim("roles", user.roles() == null ? List.of() : user.roles())
                .claim("authorities", user.permissions() == null ? List.of() : user.permissions())
                .claim("ver", tokenVersion)
                .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        return jwtEncoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
    }

    public long accessTokenTtlSeconds() {
        return properties.getSecurity().getJwt().getAccessTokenTtl().toSeconds();
    }
}
