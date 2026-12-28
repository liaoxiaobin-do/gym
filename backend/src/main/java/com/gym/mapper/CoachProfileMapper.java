package com.gym.mapper;

import com.gym.domain.CoachProfile;
import com.gym.dto.CourseDtos.CoachOption;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface CoachProfileMapper {

    CoachProfile findByUserId(Long userId);

    CoachProfile findById(Long id);

    int insert(CoachProfile profile);

    List<CoachOption> findCoachOptions();
}
