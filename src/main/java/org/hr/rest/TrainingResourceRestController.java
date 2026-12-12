package org.hr.rest;

import org.hibernate.Hibernate;
import org.hr.domain.common.ConcurrentUpdateException;
import org.hr.domain.training.*;
import org.hr.infrastructure.*;
import org.hr.services.ITrainingComputingService;
import org.hr.services.ITrainingValidatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Spring RESTful Resource Controller pentru entitatile modulului de Training si Competente. */
@RestController
@RequestMapping("/api/training")
public class TrainingResourceRestController {
    @Autowired
    private ICompetencyEntityRepository competencyRepository;

    @Autowired
    private ICourseEntityRepository courseRepository;

    @Autowired
    private ITrainingSessionEntityRepository sessionRepository;

    @Autowired
    private IEmployeeCompetencyEntityRepository employeeCompetencyRepository;

    @Autowired
    private ITrainingNeedEntityRepository needRepository;

    @Autowired
    private IEmployeeEntityRepository employeeRepository;

    @Autowired
    private ITrainingValidatingService trainingValidator;

    @Autowired
    private ITrainingComputingService computingService;

    // ------------------------------------------------------------------ Competency

    @GetMapping("/competencies")
    public List<Competency> getCompetencies(@RequestParam(required = false) String category) {
        return category != null && !category.isBlank()
                ? competencyRepository.findByCategory(category)
                : competencyRepository.findAll();
    }

    @GetMapping("/competencies/{id}")
    public Competency getCompetencyById(@PathVariable Long id) {
        return competencyRepository.requireById(id);
    }

    @PostMapping("/competencies")
    @Transactional
    public ResponseEntity<Competency> createCompetency(@RequestBody Competency payload) {
        payload.setId(null);
        payload.setVersion(null);
        trainingValidator.validateCompetency(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(competencyRepository.add(payload));
    }

    @PutMapping("/competencies/{id}")
    @Transactional
    public Competency updateCompetency(@PathVariable Long id, @RequestBody Competency payload) {
        Competency existing = competencyRepository.requireById(id);
        if (payload.getVersion() != null && !payload.getVersion().equals(existing.getVersion()))
            throw new ConcurrentUpdateException("Competency", id, payload.getVersion(), existing.getVersion());
        existing.setName(payload.getName());
        existing.setCategory(payload.getCategory());
        existing.setDescription(payload.getDescription());
        trainingValidator.validateCompetency(existing);
        return competencyRepository.add(existing);
    }

    @DeleteMapping("/competencies/{id}")
    @Transactional
    public ResponseEntity<Void> deleteCompetency(@PathVariable Long id) {
        Competency existing = competencyRepository.requireById(id);
        competencyRepository.remove(existing);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ Course

    private static Course initializeCourse(Course course) {
        Hibernate.initialize(course.getTargetCompetencies());
        return course;
    }

    private Set<Competency> resolveCompetencies(Set<Competency> incoming) {
        Set<Competency> resolved = new HashSet<>();
        if (incoming != null) {
            for (Competency c : incoming) {
                if (c != null && c.getId() != null)
                    resolved.add(competencyRepository.requireById(c.getId()));
            }
        }
        return resolved;
    }

    @GetMapping("/courses")
    @Transactional(readOnly = true)
    public List<Course> getCourses(@RequestParam(defaultValue = "false") boolean activeOnly,
                                   @RequestParam(required = false) String code) {
        List<Course> courses;
        if (code != null && !code.isBlank())
            courses = courseRepository.findByCode(code).map(List::of).orElse(List.of());
        else if (activeOnly)
            courses = courseRepository.findByActiveTrue();
        else
            courses = courseRepository.findAll();
        courses.forEach(TrainingResourceRestController::initializeCourse);
        return courses;
    }

    @GetMapping("/courses/{id}")
    @Transactional(readOnly = true)
    public Course getCourseById(@PathVariable Long id) {
        return initializeCourse(courseRepository.requireById(id));
    }

    @PostMapping("/courses")
    @Transactional
    public ResponseEntity<Course> createCourse(@RequestBody Course payload) {
        payload.setId(null);
        payload.setVersion(null);
        payload.setTargetCompetencies(resolveCompetencies(payload.getTargetCompetencies()));
        trainingValidator.validateCourse(payload);
        Course saved = courseRepository.add(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(initializeCourse(saved));
    }

    @PutMapping("/courses/{id}")
    @Transactional
    public Course updateCourse(@PathVariable Long id, @RequestBody Course payload) {
        Course existing = courseRepository.requireById(id);
        if (payload.getVersion() != null && !payload.getVersion().equals(existing.getVersion()))
            throw new ConcurrentUpdateException("Course", id, payload.getVersion(), existing.getVersion());
        existing.setCode(payload.getCode());
        existing.setTitle(payload.getTitle());
        existing.setDescription(payload.getDescription());
        existing.setDurationHours(payload.getDurationHours());
        existing.setActive(payload.isActive());
        if (payload.getTargetCompetencies() != null)
            existing.setTargetCompetencies(resolveCompetencies(payload.getTargetCompetencies()));
        trainingValidator.validateCourse(existing);
        return initializeCourse(courseRepository.add(existing));
    }

    @DeleteMapping("/courses/{id}")
    @Transactional
    public ResponseEntity<Void> deleteCourse(@PathVariable Long id) {
        Course existing = courseRepository.requireById(id);
        courseRepository.remove(existing);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ TrainingSession (polymorphic ONSITE / ONLINE)

    private TrainingSession initializeSession(TrainingSession session) {
        if (session.getCourse() != null)
            Hibernate.initialize(session.getCourse().getTargetCompetencies());
        Hibernate.initialize(session.getEnrollments());
        computingService.computeAvailableSeatsOf(session);
        return session;
    }

    @GetMapping("/sessions")
    @Transactional(readOnly = true)
    public List<TrainingSession> getSessions(@RequestParam(required = false) Long courseId,
                                             @RequestParam(required = false) Long participantId,
                                             @RequestParam(required = false) SessionStatus onlineStatus) {
        List<? extends TrainingSession> sessions;
        if (onlineStatus != null)
            sessions = sessionRepository.findOnlineByStatus(onlineStatus);
        else if (participantId != null)
            sessions = sessionRepository.findWithParticipant(participantId);
        else if (courseId != null)
            sessions = sessionRepository.findByCourse(courseRepository.requireById(courseId));
        else
            sessions = sessionRepository.findAll();
        return sessions.stream().map(this::initializeSession).toList();
    }

    @GetMapping("/sessions/{id}")
    @Transactional(readOnly = true)
    public TrainingSession getSessionById(@PathVariable Long id) {
        return initializeSession(sessionRepository.requireById(id));
    }

    @PostMapping("/sessions")
    @Transactional
    public ResponseEntity<TrainingSession> createSession(@RequestBody TrainingSession payload) {
        payload.setId(null);
        payload.setVersion(null);
        if (payload.getCourse() != null && payload.getCourse().getId() != null)
            payload.setCourse(courseRepository.requireById(payload.getCourse().getId()));
        if (payload.getCoordinator() != null && payload.getCoordinator().getId() != null)
            payload.setCoordinator(employeeRepository.requireById(payload.getCoordinator().getId()));
        else
            payload.setCoordinator(null);
        if (payload.getEnrollments() != null) {
            for (Enrollment enrollment : payload.getEnrollments()) {
                enrollment.setId(null);
                enrollment.setVersion(null);
                enrollment.setSession(payload);
                if (enrollment.getEmployee() != null && enrollment.getEmployee().getId() != null)
                    enrollment.setEmployee(employeeRepository.requireById(enrollment.getEmployee().getId()));
            }
        }
        trainingValidator.validateSession(payload);
        TrainingSession saved = sessionRepository.add(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(initializeSession(saved));
    }

    @PutMapping("/sessions/{id}")
    @Transactional
    public TrainingSession updateSession(@PathVariable Long id, @RequestBody TrainingSession payload) {
        TrainingSession existing = sessionRepository.requireById(id);
        if (payload.getVersion() != null && !payload.getVersion().equals(existing.getVersion()))
            throw new ConcurrentUpdateException("TrainingSession", id, payload.getVersion(), existing.getVersion());
        if (payload.getCourse() != null && payload.getCourse().getId() != null)
            existing.setCourse(courseRepository.requireById(payload.getCourse().getId()));
        existing.setStartsAt(payload.getStartsAt());
        existing.setEndsAt(payload.getEndsAt());
        existing.setLocation(payload.getLocation());
        existing.setTrainer(payload.getTrainer());
        existing.setCapacity(payload.getCapacity());
        existing.setCoordinator(payload.getCoordinator() != null && payload.getCoordinator().getId() != null
                ? employeeRepository.requireById(payload.getCoordinator().getId()) : null);
        if (payload.getStatus() != null)
            existing.setStatus(payload.getStatus());
        if (existing instanceof OnlineTrainingSession onlineExisting
                && payload instanceof OnlineTrainingSession onlinePayload) {
            onlineExisting.setPlatform(onlinePayload.getPlatform());
            onlineExisting.setMeetingUrl(onlinePayload.getMeetingUrl());
        }
        trainingValidator.validateSession(existing);
        return initializeSession(sessionRepository.add(existing));
    }

    @DeleteMapping("/sessions/{id}")
    @Transactional
    public ResponseEntity<Void> deleteSession(@PathVariable Long id) {
        TrainingSession existing = sessionRepository.requireById(id);
        sessionRepository.remove(existing);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ EmployeeCompetency & TrainingNeed

    @GetMapping("/employee-competencies")
    public List<EmployeeCompetency> getEmployeeCompetencies(@RequestParam(required = false) Long employeeId) {
        if (employeeId != null)
            return employeeCompetencyRepository.findByEmployee(employeeRepository.requireById(employeeId));
        return employeeCompetencyRepository.findAll();
    }

    @GetMapping("/needs")
    @Transactional(readOnly = true)
    public List<TrainingNeed> getNeeds(@RequestParam(required = false) Long employeeId,
                                       @RequestParam(required = false) TrainingNeedStatus status) {
        List<TrainingNeed> needs;
        if (employeeId != null)
            needs = needRepository.findByEmployee(employeeRepository.requireById(employeeId));
        else if (status != null)
            needs = needRepository.findByStatus(status);
        else
            needs = needRepository.findAll();
        needs.forEach(n -> {
            if (n.getSuggestedCourse() != null)
                Hibernate.initialize(n.getSuggestedCourse().getTargetCompetencies());
        });
        return needs;
    }
}
