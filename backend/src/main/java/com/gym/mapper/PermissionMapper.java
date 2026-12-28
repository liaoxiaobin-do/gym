package com.gym.mapper;

import com.gym.domain.SysPermission;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface PermissionMapper {

    List<SysPermission> findAll();

    List<SysPermission> findByIds(@Param("ids") List<Long> ids);
}
