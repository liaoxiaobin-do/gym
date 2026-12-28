package com.gym.service;

import com.gym.common.BusinessException;
import com.gym.domain.CoachProfile;
import com.gym.domain.Course;
import com.gym.domain.CourseSchedule;
import com.gym.dto.BookingView;
import com.gym.dto.ScheduleDtos.ScheduleRequest;
import com.gym.dto.ScheduleView;
import com.gym.mapper.CoachProfileMapper;
import com.gym.mapper.CourseBookingMapper;
import com.gym.mapper.CourseMapper;
import com.gym.mapper.CourseScheduleMapper;
import com.gym.security.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

@Service
public class ScheduleService {

    private static final Set<String> ALLOWED_STATUS = Set.of("OPEN", "CLOSED", "CANCELLED");

    private final CourseScheduleMapper scheduleMapper;
    private final CourseMapper courseMapper;
    private final CoachProfileMapper coachProfileMapper;
    private final CourseBookingMapper bookingMapper;
    private final AuditService auditService;

    public ScheduleService(CourseScheduleMapper scheduleMapper,
                           CourseMapper courseMapper,
                           CoachProfileMapper coachProfileMapper,
                           CourseBookingMapper bookingMapper,
                           AuditService auditService) {
        this.scheduleMapper = scheduleMapper;
        this.courseMapper = courseMapper;
        this.coachProfileMapper = coachProfileMapper;
        this.bookingMapper = bookingMapper;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAuthority('schedule:manage')")
    public List<ScheduleView> adminList(String status, LocalDateTime from, LocalDateTime to, String keyword) {
        List<ScheduleView> views = scheduleMapper.findViews(null, null, from, to,
                trimToNull(keyword), null, trimToNull(status));
        views.forEach(this::enrich);
        return views;
    }

    @PreAuthorize("hasAuthority('schedule:view')")
    public List<ScheduleView> memberList(Long userId,
                                         LocalDateTime from,
                                         LocalDateTime to,
                                         String keyword,
                                         Long courseId) {
        LocalDateTime effectiveFrom = from == null ? LocalDateTime.now() : from;
        List<ScheduleView> views = scheduleMapper.findViews(userId, null, effectiveFrom, to,
                trimToNull(keyword), courseId, "OPEN");
        views.forEach(this::enrich);
        return views;
    }

    @PreAuthorize("hasAuthority('schedule:view')")
    public ScheduleView detail(Long userId, Long id) {
        ScheduleView view = scheduleMapper.findViewById(id, userId);
        if (view == null) {
            throw BusinessException.notFound("排期不存在");
        }
        enrich(view);
        return view;
    }

    @PreAuthorize("hasAuthority('schedule:manage')")
    @Transactional
    public ScheduleView create(ScheduleRequest request) {
        validateRequest(request, null);
        CourseSchedule schedule = new CourseSchedule();
        applyRequest(schedule, request);
        schedule.setBookedCount(0);
        schedule.setWaitlistSeq(0);
        schedule.setVersion(0);
        scheduleMapper.insert(schedule);
        auditService.log("SCHEDULE_CREATE", "SCHEDULE", schedule.getId(), "创建排期");
        return detail(null, schedule.getId());
    }

    @PreAuthorize("hasAuthority('schedule:manage')")
    @Transactional
    public ScheduleView update(Long id, ScheduleRequest request) {
        CourseSchedule schedule = scheduleMapper.findByIdForUpdate(id);
        if (schedule == null) {
            throw BusinessException.notFound("排期不存在");
        }
        validateRequest(request, id);
        if (request.capacity() < schedule.getBookedCount()) {
            throw BusinessException.conflict("容量不能小于当前已确认人数 " + schedule.getBookedCount());
        }
        applyRequest(schedule, request);
        scheduleMapper.update(schedule);
        auditService.log("SCHEDULE_UPDATE", "SCHEDULE", id, "更新排期");
        return detail(null, id);
    }

    @PreAuthorize("hasAuthority('schedule:manage')")
    public List<BookingView> adminRoster(Long scheduleId, String status) {
        if (scheduleMapper.findById(scheduleId) == null) {
            throw BusinessException.notFound("排期不存在");
        }
        List<BookingView> list = bookingMapper.findByScheduleId(scheduleId, trimToNull(status));
        list.forEach(this::enrichBooking);
        return list;
    }

    @PreAuthorize("hasAuthority('schedule:view')")
    public List<ScheduleView> coachSchedules(Long coachUserId) {
        List<ScheduleView> views = scheduleMapper.findViews(null, coachUserId, null, null, null, null, null);
        views.forEach(this::enrich);
        return views;
    }

    @PreAuthorize("hasAuthority('schedule:view')")
    public List<BookingView> coachRoster(Long scheduleId, Long coachUserId) {
        CourseSchedule schedule = scheduleMapper.findById(scheduleId);
        if (schedule == null) {
            throw BusinessException.notFound("排期不存在");
        }
        CoachProfile coach = coachProfileMapper.findByUserId(coachUserId);
        if (coach == null || !coach.getId().equals(schedule.getCoachId())) {
            throw BusinessException.forbidden("只能查看自己的授课名单");
        }
        List<BookingView> list = bookingMapper.findByScheduleId(scheduleId, null);
        list.forEach(this::enrichBooking);
        return list;
    }

    private void validateRequest(ScheduleRequest request, Long currentScheduleId) {
        Course course = courseMapper.findById(request.courseId());
        if (course == null) {
            throw BusinessException.badRequest("课程不存在");
        }
        CoachProfile coach = coachProfileMapper.findById(request.coachId());
        if (coach == null) {
            throw BusinessException.badRequest("教练不存在");
        }
        LocalDateTime now = LocalDateTime.now();
        if (request.startsAt().isBefore(now)) {
            throw BusinessException.badRequest("开始时间必须晚于当前时间");
        }
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw BusinessException.badRequest("结束时间必须晚于开始时间");
        }
        if (request.bookingDeadline().isAfter(request.startsAt())) {
            throw BusinessException.badRequest("报名截止时间不能晚于开始时间");
        }
        if (request.cancelDeadline().isAfter(request.startsAt())) {
            throw BusinessException.badRequest("取消截止时间不能晚于开始时间");
        }
        String status = request.status() == null || request.status().isBlank()
                ? "OPEN" : request.status().trim().toUpperCase();
        if (!ALLOWED_STATUS.contains(status)) {
            throw BusinessException.badRequest("排期状态只能是 OPEN、CLOSED 或 CANCELLED");
        }
    }

    private void applyRequest(CourseSchedule schedule, ScheduleRequest request) {
        schedule.setCourseId(request.courseId());
        schedule.setCoachId(request.coachId());
        schedule.setRoom(request.room().trim());
        schedule.setStartsAt(request.startsAt());
        schedule.setEndsAt(request.endsAt());
        schedule.setBookingDeadline(request.bookingDeadline());
        schedule.setCancelDeadline(request.cancelDeadline());
        schedule.setCapacity(request.capacity());
        schedule.setStatus(request.status() == null || request.status().isBlank()
                ? "OPEN" : request.status().trim().toUpperCase());
    }

    private void enrich(ScheduleView view) {
        boolean activeBooking = "CONFIRMED".equals(view.getMyBookingStatus())
                || "WAITLISTED".equals(view.getMyBookingStatus());
        view.setCancellable(activeBooking
                && view.getCancelDeadline() != null
                && !LocalDateTime.now().isAfter(view.getCancelDeadline()));
    }

    private void enrichBooking(BookingView view) {
        boolean active = "CONFIRMED".equals(view.getStatus()) || "WAITLISTED".equals(view.getStatus());
        view.setCancellable(active
                && view.getCancelDeadline() != null
                && !LocalDateTime.now().isAfter(view.getCancelDeadline()));
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
