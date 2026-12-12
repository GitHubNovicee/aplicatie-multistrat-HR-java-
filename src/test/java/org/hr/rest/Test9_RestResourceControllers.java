package org.hr.rest;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.hr.domain.common.ContactInfo;
import org.hr.domain.organization.*;
import org.hr.domain.recruitment.Candidate;
import org.hr.domain.training.*;
import org.hr.infrastructure.IHrSampleDataFactory;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprint 4 - teste REST pentru Spring RESTful Resource Controllers folosind {@link RestTemplate}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class Test9_RestResourceControllers {
    private static final AtomicInteger SEQ = new AtomicInteger();

    @LocalServerPort
    private int port;

    @Autowired
    private RestTemplateBuilder restTemplateBuilder;

    @Autowired
    private ObjectMapper objectMapper;

    private RestTemplate restTemplate;

    @BeforeEach
    void setUp() {
        restTemplate = restTemplateBuilder.build();
    }

    private String url(String path) {
        return "http://localhost:" + port + path;
    }

    private static String uniqueTag() {
        return SEQ.incrementAndGet() + "-" + System.nanoTime() % 100000;
    }

    private Department engineering() {
        return restTemplate.getForObject(url("/api/departments/search?name=Engineering"), Department.class);
    }

    private JobPosition softwareEngineer() {
        return restTemplate.getForObject(url("/api/job-positions/by-title?title=Software Engineer"), JobPosition.class);
    }

    private Employee sampleEmployee(String username) {
        UserAccount[] accounts = restTemplate.getForObject(
                url("/api/accounts?username=" + username), UserAccount[].class);
        assertNotNull(accounts);
        assertEquals(1, accounts.length);
        return accounts[0].getEmployee();
    }

    private Employee createEmployeeViaRest(String firstName, String lastName, String tag) {
        Employee emp = new Employee();
        emp.setFirstName(firstName);
        emp.setLastName(lastName);
        emp.setContactInfo(ContactInfo.of("emp." + tag + "@rest.example", "0744123456"));
        emp.setHireDate(LocalDate.now().minusMonths(6));
        emp.setDepartment(engineering());
        emp.setJobPosition(softwareEngineer());
        ResponseEntity<Employee> created = restTemplate.postForEntity(
                url("/api/employees"), emp, Employee.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        assertNotNull(created.getBody());
        return created.getBody();
    }

    @Test
    void departmentsCrudAndSearchOverRest() {
        Department[] initial = restTemplate.getForObject(url("/api/departments"), Department[].class);
        assertNotNull(initial);
        assertTrue(initial.length >= 2);

        String tag = uniqueTag();
        Department payload = new Department("Dept-" + tag, engineering());
        payload.setDescription("Created via REST");
        ResponseEntity<Department> created = restTemplate.postForEntity(
                url("/api/departments"), payload, Department.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        Department dept = created.getBody();
        assertNotNull(dept);
        assertNotNull(dept.getId());
        assertEquals("Dept-" + tag, dept.getName());

        Department fetched = restTemplate.getForObject(url("/api/departments/" + dept.getId()), Department.class);
        assertNotNull(fetched);
        assertEquals(dept.getId(), fetched.getId());

        Department byName = restTemplate.getForObject(
                url("/api/departments/search?name=" + dept.getName()), Department.class);
        assertNotNull(byName);
        assertEquals(dept.getId(), byName.getId());

        fetched.setName("DeptUpdated-" + tag);
        fetched.setDescription("Updated via REST");
        ResponseEntity<Department> updated = restTemplate.exchange(
                url("/api/departments/" + dept.getId()), HttpMethod.PUT, new HttpEntity<>(fetched), Department.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertNotNull(updated.getBody());
        assertEquals("DeptUpdated-" + tag, updated.getBody().getName());
        assertEquals(fetched.getVersion() + 1, updated.getBody().getVersion());

        restTemplate.delete(url("/api/departments/" + dept.getId()));
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForObject(url("/api/departments/" + dept.getId()), Department.class));
    }

    @Test
    void jobPositionsCrudOverRest() {
        String tag = uniqueTag();
        JobPosition payload = new JobPosition("Architect-" + tag, "G6");
        ResponseEntity<JobPosition> created = restTemplate.postForEntity(
                url("/api/job-positions"), payload, JobPosition.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        JobPosition pos = created.getBody();
        assertNotNull(pos);

        JobPosition[] active = restTemplate.getForObject(
                url("/api/job-positions?activeOnly=true"), JobPosition[].class);
        assertNotNull(active);
        assertTrue(Arrays.stream(active).anyMatch(p -> p.getId().equals(pos.getId())));

        JobPosition byTitle = restTemplate.getForObject(
                url("/api/job-positions/by-title?title=" + pos.getTitle()), JobPosition.class);
        assertNotNull(byTitle);
        assertEquals(pos.getId(), byTitle.getId());

        byTitle.setGrade("G7");
        ResponseEntity<JobPosition> updated = restTemplate.exchange(
                url("/api/job-positions/" + pos.getId()), HttpMethod.PUT, new HttpEntity<>(byTitle), JobPosition.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertNotNull(updated.getBody());
        assertEquals("G7", updated.getBody().getGrade());

        restTemplate.delete(url("/api/job-positions/" + pos.getId()));
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForObject(url("/api/job-positions/" + pos.getId()), JobPosition.class));
    }

    @Test
    void employeesResourceSerializationQueriesAndProfile() throws Exception {
        Employee[] all = restTemplate.getForObject(url("/api/employees"), Employee[].class);
        assertNotNull(all);
        assertTrue(all.length >= 9);

        String tag = uniqueTag();
        Employee created = createEmployeeViaRest("Rest", "Tester" + tag, tag);
        assertTrue(created.getEmployeeCode().startsWith("EMP-"));

        String rawJson = restTemplate.getForObject(url("/api/employees/" + created.getId()), String.class);
        JsonNode tree = objectMapper.readTree(rawJson);
        assertEquals("Rest Tester" + tag, tree.get("fullName").asText());
        assertNull(tree.get("terminationDateValid"));
        assertEquals("emp." + tag + "@rest.example", tree.get("contactInfo").get("email").asText());

        Employee byCode = restTemplate.getForObject(
                url("/api/employees/by-code/" + created.getEmployeeCode()), Employee.class);
        assertNotNull(byCode);
        assertEquals(created.getId(), byCode.getId());

        Employee byEmail = restTemplate.getForObject(
                url("/api/employees/by-email?email=" + created.getContactInfo().getEmail()), Employee.class);
        assertNotNull(byEmail);
        assertEquals(created.getId(), byEmail.getId());

        Employee[] byName = restTemplate.getForObject(
                url("/api/employees?name=Tester" + tag), Employee[].class);
        assertNotNull(byName);
        assertEquals(1, byName.length);
        assertEquals(created.getId(), byName[0].getId());

        Employee[] byDept = restTemplate.getForObject(
                url("/api/employees?departmentId=" + engineering().getId()), Employee[].class);
        assertNotNull(byDept);
        assertTrue(Arrays.stream(byDept).anyMatch(e -> e.getId().equals(created.getId())));

        EmployeeProfileView profile = restTemplate.getForObject(
                url("/api/employees/" + created.getId() + "/profile"), EmployeeProfileView.class);
        assertNotNull(profile);
        assertEquals(created.getEmployeeCode(), profile.getEmployeeCode());
        assertEquals("Engineering", profile.getDepartmentName());
        assertEquals("Software Engineer", profile.getJobTitle());
        assertNotNull(profile.getSeniority());
    }

    @Test
    void employeeOptimisticLockingAndNoPhysicalDeleteOverRest() {
        String tag = uniqueTag();
        Employee created = createEmployeeViaRest("Lock", "Test" + tag, tag);
        Employee stale = restTemplate.getForObject(url("/api/employees/" + created.getId()), Employee.class);
        assertNotNull(stale);

        created.setFirstName("LockUpdated");
        ResponseEntity<Employee> updated = restTemplate.exchange(
                url("/api/employees/" + created.getId()), HttpMethod.PUT, new HttpEntity<>(created), Employee.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertNotNull(updated.getBody());
        assertEquals(stale.getVersion() + 1, updated.getBody().getVersion());

        stale.setFirstName("StaleOverwrite");
        assertThrows(HttpClientErrorException.Conflict.class, () -> restTemplate.exchange(
                url("/api/employees/" + created.getId()), HttpMethod.PUT, new HttpEntity<>(stale), Employee.class));

        assertThrows(HttpClientErrorException.MethodNotAllowed.class,
                () -> restTemplate.delete(url("/api/employees/" + created.getId())));
    }

    @Test
    void userAccountDoesNotExposePasswordHashInJson() throws Exception {
        String raw = restTemplate.getForObject(
                url("/api/accounts?username=" + IHrSampleDataFactory.ADMIN_USERNAME), String.class);
        JsonNode array = objectMapper.readTree(raw);
        assertTrue(array.isArray());
        assertEquals(1, array.size());
        JsonNode adminJson = array.get(0);
        assertEquals(IHrSampleDataFactory.ADMIN_USERNAME, adminJson.get("username").asText());
        assertTrue(adminJson.has("roles"));
        assertFalse(adminJson.has("passwordHash"));

        UserAccount[] accounts = restTemplate.getForObject(
                url("/api/accounts?username=" + IHrSampleDataFactory.ADMIN_USERNAME), UserAccount[].class);
        assertNotNull(accounts);
        assertTrue(accounts[0].hasRole(Role.HR_ADMIN));
    }

    @Test
    void competenciesAndCoursesCrudOverRest() {
        String tag = uniqueTag();
        Competency compPayload = new Competency();
        compPayload.setName("Comp-" + tag);
        compPayload.setCategory("Backend");
        compPayload.setDescription("Spring REST");
        ResponseEntity<Competency> createdComp = restTemplate.postForEntity(
                url("/api/training/competencies"), compPayload, Competency.class);
        assertEquals(HttpStatus.CREATED, createdComp.getStatusCode());
        Competency comp = createdComp.getBody();
        assertNotNull(comp);

        Course coursePayload = new Course();
        coursePayload.setCode("REST-" + tag);
        coursePayload.setTitle("RESTful Spring Boot");
        coursePayload.setDurationHours(16);
        coursePayload.setTargetCompetencies(Set.of(comp));
        ResponseEntity<Course> createdCourse = restTemplate.postForEntity(
                url("/api/training/courses"), coursePayload, Course.class);
        assertEquals(HttpStatus.CREATED, createdCourse.getStatusCode());
        Course course = createdCourse.getBody();
        assertNotNull(course);
        assertEquals(1, course.getTargetCompetencies().size());

        Course fetched = restTemplate.getForObject(url("/api/training/courses/" + course.getId()), Course.class);
        assertNotNull(fetched);
        assertTrue(fetched.getTargetCompetencies().stream().anyMatch(c -> c.getId().equals(comp.getId())));

        fetched.setTitle("RESTful Spring Boot Advanced");
        ResponseEntity<Course> updated = restTemplate.exchange(
                url("/api/training/courses/" + course.getId()), HttpMethod.PUT, new HttpEntity<>(fetched), Course.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertNotNull(updated.getBody());
        assertEquals("RESTful Spring Boot Advanced", updated.getBody().getTitle());

        restTemplate.delete(url("/api/training/courses/" + course.getId()));
        restTemplate.delete(url("/api/training/competencies/" + comp.getId()));
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForObject(url("/api/training/courses/" + course.getId()), Course.class));
    }

    @Test
    void trainingSessionAggregatePolymorphismAndJsonManagedBackReference() throws Exception {
        Course[] courses = restTemplate.getForObject(
                url("/api/training/courses?code=" + IHrSampleDataFactory.SAMPLE_COURSE_CODE), Course[].class);
        assertNotNull(courses);
        assertEquals(1, courses.length);
        Employee participant = sampleEmployee(IHrSampleDataFactory.ENGINEER_USERNAME_PREFIX + "1");

        OnlineTrainingSession sessionPayload = new OnlineTrainingSession();
        sessionPayload.setCourse(courses[0]);
        sessionPayload.setStartsAt(LocalDateTime.now().plusDays(10));
        sessionPayload.setEndsAt(LocalDateTime.now().plusDays(11));
        sessionPayload.setLocation("Online");
        sessionPayload.setTrainer("REST Trainer");
        sessionPayload.setCapacity(5);
        sessionPayload.setPlatform("Teams");
        sessionPayload.setMeetingUrl("https://teams.example/meet/" + uniqueTag());

        Enrollment enrollment = new Enrollment();
        enrollment.setEmployee(participant);
        sessionPayload.addEnrollment(enrollment);

        ResponseEntity<TrainingSession> created = restTemplate.postForEntity(
                url("/api/training/sessions"), sessionPayload, TrainingSession.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        OnlineTrainingSession createdOnline = assertInstanceOf(OnlineTrainingSession.class, created.getBody());

        TrainingSession loaded = restTemplate.getForObject(
                url("/api/training/sessions/" + createdOnline.getId()), TrainingSession.class);
        OnlineTrainingSession loadedOnline = assertInstanceOf(OnlineTrainingSession.class, loaded);
        assertEquals("Teams", loadedOnline.getPlatform());
        assertEquals(1, loadedOnline.getEnrollments().size());
        assertNotNull(loadedOnline.getEnrollments().get(0).getId());
        assertEquals(4, loadedOnline.getAvailableSeats());

        String rawJson = restTemplate.getForObject(
                url("/api/training/sessions/" + createdOnline.getId()), String.class);
        JsonNode json = objectMapper.readTree(rawJson);
        assertEquals("ONLINE", json.get("deliveryMode").asText());
        assertEquals(1, json.get("enrollments").size());
        assertFalse(json.get("enrollments").get(0).has("session"));

        TrainingSession[] onlinePlanned = restTemplate.getForObject(
                url("/api/training/sessions?onlineStatus=PLANNED"), TrainingSession[].class);
        assertNotNull(onlinePlanned);
        assertTrue(Arrays.stream(onlinePlanned).anyMatch(s -> s.getId().equals(createdOnline.getId())));

        TrainingSession[] byParticipant = restTemplate.getForObject(
                url("/api/training/sessions?participantId=" + participant.getId()), TrainingSession[].class);
        assertNotNull(byParticipant);
        assertTrue(Arrays.stream(byParticipant).anyMatch(s -> s.getId().equals(createdOnline.getId())));

        restTemplate.delete(url("/api/training/sessions/" + createdOnline.getId()));
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForObject(url("/api/training/sessions/" + createdOnline.getId()), TrainingSession.class));
    }

    @Test
    void candidatesCrudAndValidationErrorOverRest() {
        String tag = uniqueTag();
        Candidate valid = new Candidate();
        valid.setFirstName("Elena");
        valid.setLastName("Candidat");
        valid.setContactInfo(ContactInfo.of("cand." + tag + "@mail.example", "0733000111"));
        valid.setCvPath("cv-elena.pdf");

        ResponseEntity<Candidate> created = restTemplate.postForEntity(
                url("/api/recruitment/candidates"), valid, Candidate.class);
        assertEquals(HttpStatus.CREATED, created.getStatusCode());
        Candidate saved = created.getBody();
        assertNotNull(saved);

        Candidate duplicate = new Candidate();
        duplicate.setFirstName("Dup");
        duplicate.setLastName("Cand");
        duplicate.setContactInfo(ContactInfo.of("cand." + tag + "@mail.example", null));
        assertThrows(HttpClientErrorException.BadRequest.class,
                () -> restTemplate.postForEntity(url("/api/recruitment/candidates"), duplicate, Candidate.class));

        Candidate invalidEmail = new Candidate();
        invalidEmail.setFirstName("Bad");
        invalidEmail.setLastName("Email");
        invalidEmail.setContactInfo(ContactInfo.of("not-an-email", "0733000111"));
        assertThrows(HttpClientErrorException.BadRequest.class,
                () -> restTemplate.postForEntity(url("/api/recruitment/candidates"), invalidEmail, Candidate.class));

        saved.setCvPath("cv-elena-v2.pdf");
        ResponseEntity<Candidate> updated = restTemplate.exchange(
                url("/api/recruitment/candidates/" + saved.getId()), HttpMethod.PUT, new HttpEntity<>(saved), Candidate.class);
        assertEquals(HttpStatus.OK, updated.getStatusCode());
        assertNotNull(updated.getBody());
        assertEquals("cv-elena-v2.pdf", updated.getBody().getCvPath());

        restTemplate.delete(url("/api/recruitment/candidates/" + saved.getId()));
        assertThrows(HttpClientErrorException.NotFound.class,
                () -> restTemplate.getForObject(url("/api/recruitment/candidates/" + saved.getId()), Candidate.class));
    }
}
