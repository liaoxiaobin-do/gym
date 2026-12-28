package com.gym.service;

import com.gym.dto.DashboardDtos.AdminDashboard;
import com.gym.dto.DashboardDtos.MemberDashboard;
import com.gym.mapper.CourseBookingMapper;
import com.gym.mapper.CourseMapper;
import com.gym.mapper.CourseScheduleMapper;
import com.gym.mapper.UserMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class DashboardService {

    private final UserMapper userMapper;
    private final CourseMapper courseMapper;
    private final CourseScheduleMapper scheduleMapper;
    private final CourseBookingMapper bookingMapper;

    public DashboardService(UserMapper userMapper,
                            CourseMapper courseMapper,
                            CourseScheduleMapper scheduleMapper,
                            CourseBookingMapper bookingMapper) {
        this.userMapper = userMapper;
        this.courseMapper = courseMapper;
        this.scheduleMapper = scheduleMapper;
        this.bookingMapper = bookingMapper;
    }

    @PreAuthorize("hasAuthority('booking:manage')")
    public AdminDashboard adminDashboard() {
        return new AdminDashboard(
                userMapper.countUsersByRoleCode("MEMBER"),
                courseMapper.countAll(),
                scheduleMapper.countAll(),
                bookingMapper.countByStatus("CONFIRMED"),
                bookingMapper.countByStatus("WAITLISTED")
        );
    }

    @PreAuthorize("hasAuthority('booking:read:self')")
    public MemberDashboard memberDashboard(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        return new MemberDashboard(
                bookingMapper.countConfirmedByMember(userId),
                bookingMapper.countWaitlistedByMember(userId),
                scheduleMapper.countOpenUpcoming(now),
                scheduleMapper.countAll()
        );
    }
}
