package com.gym.mapper;

import com.gym.domain.MemberProfile;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface MemberProfileMapper {

    MemberProfile findByUserId(Long userId);

    int insert(MemberProfile profile);

    int updateByUserId(MemberProfile profile);
}
