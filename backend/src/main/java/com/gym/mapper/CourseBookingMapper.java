package com.gym.mapper;

import com.gym.domain.CourseBooking;
import com.gym.dto.BookingView;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
public interface CourseBookingMapper {

    CourseBooking findForUpdate(@Param("scheduleId") Long scheduleId, @Param("memberId") Long memberId);

    CourseBooking findByScheduleAndMember(@Param("scheduleId") Long scheduleId, @Param("memberId") Long memberId);

    CourseBooking findNextWaitingForUpdate(Long scheduleId);

    int insert(CourseBooking booking);

    int updateBooking(@Param("id") Long id,
                      @Param("status") String status,
                      @Param("queueNo") Integer queueNo,
                      @Param("cancelledAt") LocalDateTime cancelledAt);

    List<BookingView> findByMemberId(Long memberId);

    List<BookingView> findByScheduleId(@Param("scheduleId") Long scheduleId, @Param("status") String status);

    long countConfirmedByMember(Long memberId);

    long countWaitlistedByMember(Long memberId);

    long countByStatus(String status);

    long countConfirmedBySchedule(Long scheduleId);

    long countWaitlistedBySchedule(Long scheduleId);

    BookingView findViewByScheduleAndMember(@Param("scheduleId") Long scheduleId, @Param("memberId") Long memberId);
}
