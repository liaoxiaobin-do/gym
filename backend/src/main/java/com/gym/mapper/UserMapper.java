package com.gym.mapper;

import com.gym.domain.SysRole;
import com.gym.domain.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

@Mapper
public interface UserMapper {

    SysUser findById(Long id);

    SysUser findByUsername(String username);

    List<SysUser> findAll();

    List<SysRole> findRolesByUserId(Long userId);

    List<String> findRoleCodesByUserId(Long userId);

    List<String> findPermissionCodesByUserId(Long userId);

    int insert(SysUser user);

    int updateStatus(@Param("id") Long id, @Param("status") Integer status);

    int bumpTokenVersion(Long id);

    int bumpTokenVersionByRoleId(Long roleId);

    int deleteUserRoles(Long userId);

    int insertUserRole(@Param("userId") Long userId, @Param("roleId") Long roleId);

    int countByUsername(String username);

    int countUsersByRoleCode(String roleCode);
}
