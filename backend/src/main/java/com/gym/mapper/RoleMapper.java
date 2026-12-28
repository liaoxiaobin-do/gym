package com.gym.mapper;

import com.gym.domain.SysRole;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface RoleMapper {

    List<SysRole> findAll();

    SysRole findById(Long id);

    List<SysRole> findByCodes(@Param("codes") List<String> codes);

    List<Long> findPermissionIdsByRoleId(Long roleId);

    int deleteRolePermissions(Long roleId);

    int insertRolePermissions(@Param("roleId") Long roleId, @Param("permissionIds") List<Long> permissionIds);
}
