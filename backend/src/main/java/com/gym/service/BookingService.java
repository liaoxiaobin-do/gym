package com.gym.service;

import com.gym.common.BusinessException;
import com.gym.config.AppProperties;
import com.gym.domain.CourseBooking;
import com.gym.domain.CourseSchedule;
import com.gym.dto.BookingDtos.BookingResult;
import com.gym.dto.BookingDtos.CancelResult;
import com.gym.dto.BookingDtos.ConsistencyReport;
import com.gym.dto.BookingView;
import com.gym.dto.ScheduleView;
import com.gym.mapper.CourseBookingMapper;
import com.gym.mapper.CourseScheduleMapper;
import com.gym.mapper.MemberProfileMapper;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class BookingService {

    private final CourseScheduleMapper scheduleMapper;
    private final CourseBookingMapper bookingMapper;
    private final MemberProfileMapper memberProfileMapper;
    private final AppProperties properties;
    private final AuditService auditService;

    public BookingService(CourseScheduleMapper scheduleMapper,
                          CourseBookingMapper bookingMapper,
                          MemberProfileMapper memberProfileMapper,
                          AppProperties properties,
                          AuditService auditService) {
        this.scheduleMapper = scheduleMapper;
        this.bookingMapper = bookingMapper;
        this.memberProfileMapper = memberProfileMapper;
        this.properties = properties;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAuthority('booking:create:self')")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public BookingResult book(Long memberId, Long scheduleId) {
        if (memberProfileMapper.findByUserId(memberId) == null) {
            throw BusinessException.forbidden("仅会员账号可以预约课程");
        }
        LocalDateTime now = LocalDateTime.now();

        // 同一排期的写入全部先争抢这一行锁，跨应用实例仍然由数据库保证串行化。
        CourseSchedule schedule = scheduleMapper.findByIdForUpdate(scheduleId);
        if (schedule == null) {
            throw BusinessException.notFound("排期不存在");
        }
        if (!"OPEN".equals(schedule.getStatus())) {
            throw BusinessException.conflict("课程当前不接受报名");
        }
        if (now.isAfter(schedule.getBookingDeadline())) {
            throw BusinessException.conflict("已超过报名截止时间");
        }
        if (!now.isBefore(schedule.getStartsAt())) {
            throw BusinessException.conflict("课程已经开始");
        }

        CourseBooking existing = bookingMapper.findByScheduleAndMember(scheduleId, memberId);
        if (existing != null && "CONFIRMED".equals(existing.getStatus())) {
            return new BookingResult(existing.getId(), scheduleId, existing.getStatus(), null, "你已报名该课程");
        }
        if (existing != null && "WAITLISTED".equals(existing.getStatus())) {
            return new BookingResult(existing.getId(), scheduleId, existing.getStatus(), existing.getQueueNo(),
                    "你已在候补队列中，候补号 #" + existing.getQueueNo());
        }

        if (schedule.getBookedCount() < schedule.getCapacity()) {
            if (scheduleMapper.incrementBookedCount(scheduleId, now) != 1) {
                throw BusinessException.conflict("名额状态已变化，请刷新后重试");
            }
            CourseBooking booking = saveOrReuse(existing, scheduleId, memberId, "CONFIRMED", null);
            auditService.log("BOOKING_CONFIRMED", "SCHEDULE", scheduleId,
                    "会员 " + memberId + " 预约成功，预约编号 " + booking.getId());
            return new BookingResult(booking.getId(), scheduleId, "CONFIRMED", null, "预约成功");
        }

        long waitlistSize = bookingMapper.countWaitlistedBySchedule(scheduleId);
        if (waitlistSize >= properties.getBooking().getMaxWaitlistSize()) {
            throw BusinessException.conflict("课程名额已满，候补队列也已达到上限");
        }
        int nextQueueNo = Math.max(0, schedule.getWaitlistSeq()) + 1;
        scheduleMapper.updateWaitlistSeq(scheduleId, nextQueueNo);
        CourseBooking booking = saveOrReuse(existing, scheduleId, memberId, "WAITLISTED", nextQueueNo);
        auditService.log("BOOKING_WAITLISTED", "SCHEDULE", scheduleId,
                "会员 " + memberId + " 进入候补，候补号 " + nextQueueNo);
        return new BookingResult(booking.getId(), scheduleId, "WAITLISTED", nextQueueNo,
                "课程已满，已进入候补队列，候补号 #" + nextQueueNo);
    }

    @PreAuthorize("hasAuthority('booking:cancel:self')")
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class)
    public CancelResult cancel(Long memberId, Long scheduleId) {
        LocalDateTime now = LocalDateTime.now();
        CourseSchedule schedule = scheduleMapper.findByIdForUpdate(scheduleId);
        if (schedule == null) {
            throw BusinessException.notFound("排期不存在");
        }
        CourseBooking current = bookingMapper.findForUpdate(scheduleId, memberId);
        if (current == null) {
            throw BusinessException.notFound("没有找到预约记录");
        }
        if ("CANCELLED".equals(current.getStatus())) {
            return new CancelResult(current.getId(), scheduleId, "CANCELLED", false, "报名已取消");
        }
        if (!List.of("CONFIRMED", "WAITLISTED").contains(current.getStatus())) {
            throw BusinessException.conflict("当前预约状态不能取消");
        }
        if (now.isAfter(schedule.getCancelDeadline())) {
            throw BusinessException.conflict("已超过取消截止时间");
        }

        if ("WAITLISTED".equals(current.getStatus())) {
            bookingMapper.updateBooking(current.getId(), "CANCELLED", null, now);
            auditService.log("WAITLIST_CANCEL", "SCHEDULE", scheduleId,
                    "会员 " + memberId + " 取消候补");
            return new CancelResult(current.getId(), scheduleId, "CANCELLED", false, "已取消候补");
        }

        bookingMapper.updateBooking(current.getId(), "CANCELLED", null, now);
        CourseBooking next = bookingMapper.findNextWaitingForUpdate(scheduleId);
        boolean promoted = false;
        if (next != null) {
            bookingMapper.updateBooking(next.getId(), "CONFIRMED", null, null);
            promoted = true;
            auditService.log("WAITLIST_PROMOTED", "SCHEDULE", scheduleId,
                    "会员 " + memberId + " 取消后，候补会员 " + next.getMemberId() + " 自动递补");
        } else {
            scheduleMapper.decrementBookedCount(scheduleId);
            auditService.log("BOOKING_CANCEL", "SCHEDULE", scheduleId,
                    "会员 " + memberId + " 取消预约，释放 1 个名额");
        }

        return new CancelResult(current.getId(), scheduleId, "CANCELLED", promoted,
                promoted ? "已取消预约，候补会员已自动递补" : "已取消预约，名额已释放");
    }

    @PreAuthorize("hasAuthority('booking:read:self')")
    public List<BookingView> myBookings(Long memberId) {
        List<BookingView> list = bookingMapper.findByMemberId(memberId);
        list.forEach(this::enrich);
        return list;
    }

    @PreAuthorize("hasAuthority('booking:manage')")
    public List<ConsistencyReport> checkConsistency() {
        List<ScheduleView> schedules = scheduleMapper.findViews(null, null, null, null, null, null, null);
        List<ConsistencyReport> reports = new ArrayList<>();
        for (ScheduleView schedule : schedules) {
            long confirmed = bookingMapper.countConfirmedBySchedule(schedule.getId());
            int bookedCount = schedule.getBookedCount() == null ? 0 : schedule.getBookedCount();
            if (bookedCount != confirmed) {
                reports.add(new ConsistencyReport(schedule.getId(), bookedCount, confirmed, false));
            }
        }
        return reports;
    }

    private CourseBooking saveOrReuse(CourseBooking existing,
                                      Long scheduleId,
                                      Long memberId,
                                      String status,
                                      Integer queueNo) {
        if (existing == null) {
            CourseBooking booking = new CourseBooking();
            booking.setScheduleId(scheduleId);
            booking.setMemberId(memberId);
            booking.setStatus(status);
            booking.setQueueNo(queueNo);
            bookingMapper.insert(booking);
            return booking;
        }
        bookingMapper.updateBooking(existing.getId(), status, queueNo, null);
        existing.setStatus(status);
        existing.setQueueNo(queueNo);
        existing.setCancelledAt(null);
        return existing;
    }

    private void enrich(BookingView view) {
        boolean active = "CONFIRMED".equals(view.getStatus()) || "WAITLISTED".equals(view.getStatus());
        view.setCancellable(active
                && view.getCancelDeadline() != null
                && !LocalDateTime.now().isAfter(view.getCancelDeadline()));
    }
}
