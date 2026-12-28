package com.gym.config;

import com.gym.domain.CoachProfile;
import com.gym.domain.Course;
import com.gym.domain.CourseSchedule;
import com.gym.domain.MemberProfile;
import com.gym.domain.SysRole;
import com.gym.domain.SysUser;
import com.gym.mapper.CoachProfileMapper;
import com.gym.mapper.CourseMapper;
import com.gym.mapper.CourseScheduleMapper;
import com.gym.mapper.MemberProfileMapper;
import com.gym.mapper.RoleMapper;
import com.gym.mapper.UserMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.demo", name = "enabled", havingValue = "true")
public class DemoDataInitializer implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataInitializer.class);

    private final UserMapper userMapper;
    private final RoleMapper roleMapper;
    private final MemberProfileMapper memberProfileMapper;
    private final CoachProfileMapper coachProfileMapper;
    private final CourseMapper courseMapper;
    private final CourseScheduleMapper scheduleMapper;
    private final PasswordEncoder passwordEncoder;
    private final String demoPassword;

    public DemoDataInitializer(UserMapper userMapper,
                               RoleMapper roleMapper,
                               MemberProfileMapper memberProfileMapper,
                               CoachProfileMapper coachProfileMapper,
                               CourseMapper courseMapper,
                               CourseScheduleMapper scheduleMapper,
                               PasswordEncoder passwordEncoder,
                               @Value("${app.demo.password:Gym@123456}") String demoPassword) {
        this.userMapper = userMapper;
        this.roleMapper = roleMapper;
        this.memberProfileMapper = memberProfileMapper;
        this.coachProfileMapper = coachProfileMapper;
        this.courseMapper = courseMapper;
        this.scheduleMapper = scheduleMapper;
        this.passwordEncoder = passwordEncoder;
        this.demoPassword = demoPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        SysUser admin = ensureUser("admin", "系统管理员", "13800000001", List.of("ADMIN"));
        SysUser coach = ensureUser("coach01", "林教练", "13800000002", List.of("COACH"));
        SysUser member = ensureUser("member01", "陈小北", "13800000003", List.of("MEMBER"));

        if (coachProfileMapper.findByUserId(coach.getId()) == null) {
            CoachProfile coachProfile = new CoachProfile();
            coachProfile.setUserId(coach.getId());
            coachProfile.setSpecialty("力量训练、体态纠正");
            coachProfile.setBio("国家认证健身教练，擅长新手力量训练与运动损伤预防。");
            coachProfileMapper.insert(coachProfile);
        }
        if (memberProfileMapper.findByUserId(member.getId()) == null) {
            MemberProfile memberProfile = new MemberProfile();
            memberProfile.setUserId(member.getId());
            memberProfile.setGender("男");
            memberProfile.setBirthday(LocalDate.now().minusYears(26));
            memberProfile.setHeightCm(178);
            memberProfile.setWeightKg(new java.math.BigDecimal("72.50"));
            memberProfile.setMembershipLevel(2);
            memberProfile.setMembershipExpireAt(LocalDate.now().plusDays(120));
            memberProfileMapper.insert(memberProfile);
        }

        if (courseMapper.countAll() == 0) {
            Course hiit = createCourse(admin.getId(), "燃脂搏击操", "有氧训练", "中等",
                    "结合拳击与间歇训练，提升心肺耐力并高效燃脂。", 50, 12);
            Course strength = createCourse(admin.getId(), "新手力量入门", "力量训练", "入门",
                    "学习深蹲、硬拉、推举等基础动作，建立正确发力模式。", 60, 8);
            Course yoga = createCourse(admin.getId(), "流瑜伽", "瑜伽", "入门",
                    "通过呼吸与流动体式改善柔韧性、核心稳定与身体控制。", 60, 16);

            CoachProfile coachProfile = coachProfileMapper.findByUserId(coach.getId());
            LocalDate day = LocalDate.now();
            createSchedule(hiit.getId(), coachProfile.getId(), "团课教室 A",
                    day.plusDays(2).atTime(19, 0), 50, 12);
            createSchedule(strength.getId(), coachProfile.getId(), "力量训练区",
                    day.plusDays(3).atTime(18, 30), 60, 8);
            createSchedule(yoga.getId(), coachProfile.getId(), "静态教室",
                    day.plusDays(4).atTime(10, 0), 60, 16);
        }
        log.info("Demo data is ready. Accounts: admin / coach01 / member01");
    }

    private SysUser ensureUser(String username, String displayName, String phone, List<String> roleCodes) {
        SysUser existing = userMapper.findByUsername(username);
        if (existing != null) {
            return existing;
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPasswordHash(passwordEncoder.encode(demoPassword));
        user.setDisplayName(displayName);
        user.setPhone(phone);
        user.setStatus(1);
        userMapper.insert(user);
        for (SysRole role : roleMapper.findByCodes(roleCodes)) {
            userMapper.insertUserRole(user.getId(), role.getId());
        }
        return user;
    }

    private Course createCourse(Long adminId, String name, String category, String difficulty,
                                String description, int duration, int capacity) {
        Course course = new Course();
        course.setName(name);
        course.setCategory(category);
        course.setDescription(description);
        course.setDifficulty(difficulty);
        course.setDurationMinutes(duration);
        course.setDefaultCapacity(capacity);
        course.setStatus("ACTIVE");
        course.setCreatedBy(adminId);
        courseMapper.insert(course);
        return course;
    }

    private void createSchedule(Long courseId, Long coachId, String room, LocalDateTime startsAt,
                                int durationMinutes, int capacity) {
        CourseSchedule schedule = new CourseSchedule();
        schedule.setCourseId(courseId);
        schedule.setCoachId(coachId);
        schedule.setRoom(room);
        schedule.setStartsAt(startsAt);
        schedule.setEndsAt(startsAt.plusMinutes(durationMinutes));
        schedule.setBookingDeadline(startsAt.minusHours(1));
        schedule.setCancelDeadline(startsAt.minusHours(2));
        schedule.setCapacity(capacity);
        schedule.setBookedCount(0);
        schedule.setWaitlistSeq(0);
        schedule.setStatus("OPEN");
        schedule.setVersion(0);
        scheduleMapper.insert(schedule);
    }
}
