package com.gym.service;

import com.gym.domain.AuditLog;
import com.gym.mapper.AuditLogMapper;
import com.gym.security.SecurityUtils;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.MDC;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.web.context.request.RequestContextHolder;
import org.springframework.web.context.request.ServletRequestAttributes;

import java.util.List;

@Service
public class AuditService {

    private final AuditLogMapper auditLogMapper;

    public AuditService(AuditLogMapper auditLogMapper) {
        this.auditLogMapper = auditLogMapper;
    }

    public void log(String action, String resourceType, Object resourceId, String detail) {
        log(SecurityUtils.currentUserIdOrNull(), action, resourceType, resourceId, detail);
    }

    public void log(Long actorUserId, String action, String resourceType, Object resourceId, String detail) {
        AuditLog log = new AuditLog();
        log.setActorUserId(actorUserId);
        log.setAction(action);
        log.setResourceType(resourceType);
        log.setResourceId(resourceId == null ? null : String.valueOf(resourceId));
        log.setDetail(detail != null && detail.length() > 1000 ? detail.substring(0, 1000) : detail);
        log.setIp(resolveIp());
        log.setTraceId(MDC.get("traceId"));
        auditLogMapper.insert(log);
    }

    @PreAuthorize("hasAuthority('audit:view')")
    public List<AuditLog> recent(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 500));
        return auditLogMapper.findRecent(safeLimit);
    }

    private String resolveIp() {
        if (!(RequestContextHolder.getRequestAttributes() instanceof ServletRequestAttributes attributes)) {
            return null;
        }
        HttpServletRequest request = attributes.getRequest();
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.split(",")[0].trim();
        }
        return request.getRemoteAddr();
    }
}
