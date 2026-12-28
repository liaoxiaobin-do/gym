package com.gym.service;

import com.gym.common.BusinessException;
import com.gym.domain.Course;
import com.gym.dto.CourseDtos.CourseRequest;
import com.gym.mapper.CourseMapper;
import com.gym.security.SecurityUtils;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class CourseService {

    private final CourseMapper courseMapper;
    private final AuditService auditService;

    public CourseService(CourseMapper courseMapper, AuditService auditService) {
        this.courseMapper = courseMapper;
        this.auditService = auditService;
    }

    @PreAuthorize("hasAuthority('course:view')")
    public List<Course> list() {
        return courseMapper.findAll();
    }

    @PreAuthorize("hasAuthority('course:manage')")
    @Transactional
    public Course create(CourseRequest request) {
        Course course = new Course();
        applyRequest(course, request);
        course.setCreatedBy(SecurityUtils.currentUserId());
        courseMapper.insert(course);
        auditService.log("COURSE_CREATE", "COURSE", course.getId(), "创建课程 " + course.getName());
        return courseMapper.findById(course.getId());
    }

    @PreAuthorize("hasAuthority('course:manage')")
    @Transactional
    public Course update(Long id, CourseRequest request) {
        Course course = requireCourse(id);
        applyRequest(course, request);
        courseMapper.update(course);
        auditService.log("COURSE_UPDATE", "COURSE", id, "更新课程 " + course.getName());
        return courseMapper.findById(id);
    }

    @PreAuthorize("hasAuthority('course:manage')")
    @Transactional
    public void delete(Long id) {
        requireCourse(id);
        if (courseMapper.countSchedulesByCourseId(id) > 0) {
            throw BusinessException.conflict("该课程已有排期，不能删除，可将状态改为停用");
        }
        courseMapper.deleteById(id);
        auditService.log("COURSE_DELETE", "COURSE", id, "删除课程");
    }

    public Course requireCourse(Long id) {
        Course course = courseMapper.findById(id);
        if (course == null) {
            throw BusinessException.notFound("课程不存在");
        }
        return course;
    }

    private void applyRequest(Course course, CourseRequest request) {
        course.setName(request.name().trim());
        course.setCategory(trimToNull(request.category()));
        course.setDescription(trimToNull(request.description()));
        course.setDifficulty(trimToNull(request.difficulty()));
        course.setDurationMinutes(request.durationMinutes());
        course.setDefaultCapacity(request.defaultCapacity());
        String status = request.status() == null || request.status().isBlank()
                ? "ACTIVE" : request.status().trim().toUpperCase();
        if (!List.of("ACTIVE", "INACTIVE").contains(status)) {
            throw BusinessException.badRequest("课程状态只能是 ACTIVE 或 INACTIVE");
        }
        course.setStatus(status);
    }

    private String trimToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
