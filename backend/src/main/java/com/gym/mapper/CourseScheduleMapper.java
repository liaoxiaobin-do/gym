package com.gym.mapper;

import com.gym.domain.CourseSchedule;
import com.gym.dto.ScheduleView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CourseScheduleMapper {

    List<ScheduleView> findViews(@Param("userId") Long userId,
                                 @Param("coachUserId") Long coachUserId,
                                 @Param("from") LocalDateTime from,
                                 @Param("to") LocalDateTime to,
                                 @Param("keyword") String keyword,
                                 @Param("courseId") Long courseId,
                                 @Param("status") String status);

    ScheduleView findViewById(@Param("id") Long id, @Param("userId") Long userId);

    CourseSchedule findById(Long id);

    CourseSchedule findByIdForUpdate(Long id);

    int insert(CourseSchedule schedule);

    int update(CourseSchedule schedule);

    int incrementBookedCount(@Param("id") Long id, @Param("now") LocalDateTime now);

    int decrementBookedCount(@Param("id") Long id);

    int updateWaitlistSeq(@Param("id") Long id, @Param("waitlistSeq") Integer waitlistSeq);

    long countAll();

    long countOpenUpcoming(@Param("now") LocalDateTime now);
}
