package com.gym.mapper;

import com.gym.domain.Course;
import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface CourseMapper {

    List<Course> findAll();

    Course findById(Long id);

    int insert(Course course);

    int update(Course course);

    int deleteById(Long id);

    long countAll();

    long countSchedulesByCourseId(Long courseId);
}
