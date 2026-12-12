package org.hr.infrastructure;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import org.hr.HrTestSupport;
import org.hr.application.ITrainingWorkflowService;
import org.hr.domain.organization.Employee;
import org.hr.domain.organization.Role;
import org.hr.domain.organization.UserAccount;
import org.hr.domain.common.ConcurrentUpdateException;
import org.hr.domain.training.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.InvalidDataAccessApiUsageException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprint 3 - teste pentru modelul de persistenta JPA si pentru serviciile de repository (Spring Data JPA):
 * mapari (@Entity, @Embeddable, @Convert, @Enumerated), agregate (cascade + orphanRemoval),
 * operatii personalizate (findByXxx, @Query) si entity listener (@PrePersist / @PreUpdate).
 */
public class Test8_JpaRepositories extends HrTestSupport {
    @PersistenceContext private EntityManager em;

    @Autowired private ITrainingSessionEntityRepository sessionRepository;
    @Autowired private ITrainingEntityFactory trainingFactory;
    @Autowired private ICourseEntityRepository courseRepository;
    @Autowired private IEmployeeJpaRepository employeeJpaRepository;      // (bonus) repository JPA complet
    @Autowired private ITrainingWorkflowService trainingWorkflow;

    /** Sincronizeaza cu baza de date si goleste contextul de persistenta: urmatoarele citiri vin din DB. */
    private void flushAndClear() {
        em.flush();
        em.clear();
    }

    // ------------------------------------------------------------------ entitati si Value Objects

    @Test
    void entityIsPersistedWithGeneratedIdVersionAndAuditFields() {
        Long id = newEmployee(Role.EMPLOYEE);
        flushAndClear();

        Employee e = employeeRepository.requireById(id);
        assertNotNull(e.getId());
        assertEquals(0L, e.getVersion());
        assertNotNull(e.getCreatedAt());
        assertNotNull(e.getUpdatedAt());
        assertNotNull(e.getContactInfo().getEmail());                      // Value Object @Embeddable
        assertEquals("0722222222", e.getContactInfo().getPhone());
    }

    @Test
    void auditListenerUpdatesUpdatedAtAndVersionOnlyOnModification() throws InterruptedException {
        Employee e = employee(newEmployee(Role.EMPLOYEE));
        var createdAt = e.getCreatedAt();
        long version = e.getVersion();

        Thread.sleep(5);
        e.setLastName("Renamed");
        employeeRepository.add(e);                                          // @PreUpdate

        assertEquals(createdAt, e.getCreatedAt());
        assertTrue(e.getUpdatedAt().isAfter(createdAt));
        assertEquals(version + 1, e.getVersion());

        var updatedAt = e.getUpdatedAt();
        employeeRepository.add(e);                                          // fara modificari: nu se actualizeaza nimic
        assertEquals(updatedAt, e.getUpdatedAt());
        assertEquals(version + 1, e.getVersion());
    }

    @Test
    void enumRolesAreMappedAsElementCollection() {
        Long id = newEmployee(Role.MANAGER, Role.EMPLOYEE);
        flushAndClear();

        UserAccount account = accountRepository.findByEmployeeAndEnabledTrue(employee(id)).orElseThrow();
        assertEquals(Set.of(Role.MANAGER, Role.EMPLOYEE), account.getRoles());
    }

    @Test
    void certificateNumberValueObjectIsStoredWithConverter() {
        Long trainer = idOf(IHrSampleDataFactory.TRAINER_USERNAME);
        Long participant = newEmployee(Role.EMPLOYEE);
        Long sessionId = trainingWorkflow.planSession(trainer,
                courseRepository.findByCode(IHrSampleDataFactory.SAMPLE_COURSE_CODE).orElseThrow().getId(),
                LocalDateTime.now().plusDays(7), LocalDateTime.now().plusDays(8), "Room 2", "Trainer", 5);
        trainingWorkflow.enrollEmployee(participant, sessionId, participant);
        trainingWorkflow.startSession(trainer, sessionId);
        trainingWorkflow.recordResult(trainer, sessionId, participant, true, new BigDecimal("95"), true);
        flushAndClear();

        Enrollment enrollment = sessionRepository.requireById(sessionId).getEnrollments().get(0);
        CertificateNumber number = enrollment.getCertificateNumber();                  // @Convert -> Value Object
        assertEquals(CertificateNumber.of(IHrSampleDataFactory.SAMPLE_COURSE_CODE, sessionId, participant), number);
        assertEquals(EnrollmentStatus.ATTENDED, enrollment.getStatus());               // @Enumerated(STRING)
        assertEquals(number.toString(), em.createNativeQuery(
                        "select certificate_number from enrollment where id = :id")
                .setParameter("id", enrollment.getId()).getSingleResult());
    }

    // ------------------------------------------------------------------ agregate

    @Test
    void rootEntityCascadesToComponentEntitiesAndRemovesOrphans() {
        Employee a = employee(newEmployee(Role.EMPLOYEE));
        Employee b = employee(newEmployee(Role.EMPLOYEE));
        Course course = courseRepository.findByCode(IHrSampleDataFactory.SAMPLE_COURSE_CODE).orElseThrow();
        TrainingSession session = trainingFactory.buildTrainingSession(course, LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(6), "Room 3", "Trainer", 5, null);
        session.addEnrollment(trainingFactory.buildEnrollment(a));
        session.addEnrollment(trainingFactory.buildEnrollment(b));
        sessionRepository.add(session);                                      // cascade = ALL: inscrierile se salveaza cu sesiunea
        flushAndClear();

        TrainingSession loaded = sessionRepository.requireById(session.getId());
        assertEquals(2, loaded.getEnrollments().size());
        Enrollment first = loaded.getEnrollments().get(0);
        assertNotNull(first.getId());
        assertSame(loaded, first.getSession());                              // mappedBy = "session"
        assertEquals(EnrollmentStatus.ENROLLED, first.getStatus());

        loaded.getEnrollments().remove(first);                               // orphanRemoval = true
        sessionRepository.add(loaded);
        flushAndClear();

        assertEquals(1, sessionRepository.requireById(session.getId()).getEnrollments().size());
        assertEquals(1L, em.createQuery("select count(e) from Enrollment e where e.session.id = :id", Long.class)
                .setParameter("id", session.getId()).getSingleResult());
    }

    @Test
    void deletingTheRootDeletesTheWholeAggregate() {
        Employee participant = employee(newEmployee(Role.EMPLOYEE));
        Course course = courseRepository.findByCode(IHrSampleDataFactory.SAMPLE_COURSE_CODE).orElseThrow();
        TrainingSession session = trainingFactory.buildTrainingSession(course, LocalDateTime.now().plusDays(5),
                LocalDateTime.now().plusDays(6), "Room 4", "Trainer", 5, null);
        session.addEnrollment(trainingFactory.buildEnrollment(participant));
        sessionRepository.add(session);
        flushAndClear();

        TrainingSession loaded = sessionRepository.requireById(session.getId());
        assertTrue(sessionRepository.remove(loaded));
        flushAndClear();
        assertNull(sessionRepository.getById(session.getId()));
        assertEquals(0L, em.createQuery("select count(e) from Enrollment e where e.session.id = :id", Long.class)
                .setParameter("id", session.getId()).getSingleResult());
    }

    // ------------------------------------------------------------------ mostenire (@Inheritance)

    @Test
    void onlineSessionIsStoredInTheSameTableWithADiscriminator() {
        Long trainer = idOf(IHrSampleDataFactory.TRAINER_USERNAME);
        Long courseId = courseRepository.findByCode(IHrSampleDataFactory.SAMPLE_COURSE_CODE).orElseThrow().getId();
        Long onlineId = trainingWorkflow.planOnlineSession(trainer, courseId, LocalDateTime.now().plusDays(3),
                LocalDateTime.now().plusDays(4), "Zoom", "https://zoom.example/j/123", "Trainer", 10);
        Long onsiteId = trainingWorkflow.planSession(trainer, courseId, LocalDateTime.now().plusDays(3),
                LocalDateTime.now().plusDays(4), "Room 5", "Trainer", 10);
        flushAndClear();

        TrainingSession online = sessionRepository.requireById(onlineId);
        assertInstanceOf(OnlineTrainingSession.class, online);                      // polimorfism la incarcare
        assertEquals("Zoom", ((OnlineTrainingSession) online).getPlatform());
        assertFalse(sessionRepository.requireById(onsiteId) instanceof OnlineTrainingSession);

        assertEquals("ONLINE", em.createNativeQuery("select delivery_mode from training_session where id = :id")
                .setParameter("id", onlineId).getSingleResult());
        assertEquals("ONSITE", em.createNativeQuery("select delivery_mode from training_session where id = :id")
                .setParameter("id", onsiteId).getSingleResult());

        List<OnlineTrainingSession> onlineOnly = sessionRepository.findOnlineByStatus(SessionStatus.PLANNED);
        assertTrue(onlineOnly.stream().anyMatch(s -> s.getId().equals(onlineId)));
        assertTrue(onlineOnly.stream().noneMatch(s -> s.getId().equals(onsiteId)));
        // enrollment-urile functioneaza identic pe subclasa (agregat mostenit)
        Long participant = newEmployee(Role.EMPLOYEE);
        trainingWorkflow.enrollEmployee(participant, onlineId, participant);
        assertEquals(9, trainingWorkflow.getSessionSummary(onlineId).getAvailableSeats());
    }

    // ------------------------------------------------------------------ operatii personalizate (Spring Data)

    @Test
    void derivedQueriesFindByPropertyName() {
        Long id = newEmployee(Role.EMPLOYEE);
        Employee e = employee(id);
        String email = e.getContactInfo().getEmail();
        flushAndClear();

        assertEquals(id, employeeRepository.findByContactInfoEmail(email).orElseThrow().getId());
        assertTrue(employeeRepository.existsByContactInfoEmail(email));
        assertEquals(id, employeeRepository.findByEmployeeCode(e.getEmployeeCode()).orElseThrow().getId());
        assertTrue(employeeRepository.findByDepartmentAndArchivedFalse(engineering()).stream()
                .anyMatch(x -> x.getId().equals(id)));
        assertTrue(employeeRepository.findByManager(employee(idOf(IHrSampleDataFactory.MANAGER_USERNAME))).stream()
                .anyMatch(x -> x.getId().equals(id)));
        assertEquals(IHrSampleDataFactory.ADMIN_USERNAME,
                accountRepository.findByUsername(IHrSampleDataFactory.ADMIN_USERNAME).orElseThrow().getUsername());
        assertTrue(employeeRepository.findByEmployeeCode("NOPE").isEmpty());
    }

    @Test
    void customQueryFiltersWithQueryAnnotation() {
        Long id = newEmployee(Role.HR_RECRUITER);
        Employee e = employee(id);
        e.setLastName("Zanzibarescu");
        employeeRepository.add(e);

        assertEquals(List.of(id), employeeRepository.searchActiveByName("zanzibar").stream().map(Employee::getId).toList());

        assertTrue(accountRepository.findEnabledByRole(Role.HR_RECRUITER).stream()
                .anyMatch(a -> a.getEmployee().getId().equals(id)));
        assertTrue(accountRepository.findEnabledByRole(Role.HR_RECRUITER).stream()
                .allMatch(a -> a.hasRole(Role.HR_RECRUITER) && a.isEnabled()));
    }



    @Test
    void trainingSessionAggregateAndParticipantQuery() {
        Employee participant = employee(newEmployee(Role.EMPLOYEE));
        Course course = courseRepository.findByCode(IHrSampleDataFactory.SAMPLE_COURSE_CODE).orElseThrow();
        TrainingSession session = trainingFactory.buildTrainingSession(course, LocalDateTime.now().plusDays(7),
                LocalDateTime.now().plusDays(8), "Room 1", "Trainer", 5, null);
        session.addEnrollment(trainingFactory.buildEnrollment(participant));
        sessionRepository.add(session);
        flushAndClear();

        List<TrainingSession> found = sessionRepository.findWithParticipant(participant.getId());
        assertEquals(1, found.size());
        TrainingSession loaded = found.get(0);
        assertEquals(1, loaded.getEnrollments().size());
        Enrollment enrollment = loaded.getEnrollments().get(0);
        assertNotNull(enrollment.getId());
        assertSame(loaded, enrollment.getSession());
        assertEquals(course.getId(), loaded.getCourse().getId());
        assertTrue(loaded.getCourse().getTargetCompetencies().size() >= 1);   // @ManyToMany incarcat lazy

        assertTrue(sessionRepository.findByCourse(course).stream().anyMatch(s -> s.getId().equals(session.getId())));
        assertTrue(sessionRepository.findWithParticipant(-1L).isEmpty());
    }

    @Test
    void springRepositoryContractIsKeptOnTopOfJpaRepository() {
        long before = employeeRepository.count();
        newEmployee(Role.EMPLOYEE);
        assertEquals(before + 1, employeeRepository.count());
        assertEquals(employeeRepository.size(), employeeRepository.toCollection().size());
        assertEquals(employeeRepository.findAll().size(), employeeRepository.find(x -> true).size());
        assertTrue(employeeRepository.findFirst(x -> x.getEmployeeCode() != null).isPresent());
    }

    // ------------------------------------------------------------------ (bonus) repository JPA complet

    @Test
    void completeJpaRepositoryProvidesCrudAndEmployeeViews() {
        Long id = newEmployee(Role.EMPLOYEE);
        flushAndClear();

        Employee loaded = employeeJpaRepository.read(id).orElseThrow();                  // find
        assertEquals(id, loaded.getId());
        assertTrue(employeeJpaRepository.readAll().stream().anyMatch(e -> e.getId().equals(id)));
        assertEquals(employeeRepository.count(), employeeJpaRepository.count());

        loaded.setLastName("Updated");
        Employee updated = employeeJpaRepository.update(loaded);                         // merge + flush
        assertEquals("Updated", updated.getLastName());

        assertTrue(employeeJpaRepository.findAllWithDetails().stream().anyMatch(e -> e.getId().equals(id)));
        assertTrue(employeeJpaRepository.findActiveByDepartment(engineering().getId()).stream()
                .anyMatch(e -> e.getId().equals(id)));
        assertTrue(employeeJpaRepository.findActiveByDepartment(-1L).isEmpty());

        assertThrows(UnsupportedOperationException.class, () -> employeeJpaRepository.delete(id));   // VR-28
        assertTrue(employeeJpaRepository.read(-1L).isEmpty());
    }

    @Test
    void completeJpaRepositoryRejectsStaleVersionAndDuplicateCreate() {
        Employee e = employee(newEmployee(Role.EMPLOYEE));
        InvalidDataAccessApiUsageException dup = assertThrows(InvalidDataAccessApiUsageException.class,
                () -> employeeJpaRepository.create(e));                                                  // deja persistata
        assertInstanceOf(IllegalArgumentException.class, dup.getCause());
        flushAndClear();

        Employee stale = employeeJpaRepository.read(e.getId()).orElseThrow();
        em.detach(stale);
        stale.setVersion(stale.getVersion() - 1);                                                    // versiune invechita
        assertThrows(ConcurrentUpdateException.class, () -> employeeJpaRepository.update(stale));
    }
}
