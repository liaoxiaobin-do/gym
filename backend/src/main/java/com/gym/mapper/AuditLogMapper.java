package com.gym.mapper;

import com.gym.domain.AuditLog;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface AuditLogMapper {

    int insert(AuditLog log);

    List<AuditLog> findRecent(int limit);
}
