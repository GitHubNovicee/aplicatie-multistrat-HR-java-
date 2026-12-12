package org.hr.rest;

import org.hr.domain.common.HrAuditView;
import org.hr.domain.notification.Notification;
import org.hr.domain.organization.*;
import org.hr.domain.recruitment.*;
import org.hr.domain.training.*;
import org.hr.infrastructure.IHrSampleDataFactory;
import org.hr.rest.dto.OrganizationWorkflowRequests.*;
import org.hr.rest.dto.RecruitmentWorkflowRequests.*;
import org.hr.rest.dto.RestResponses.CountResponse;
import org.hr.rest.dto.RestResponses.IdResponse;
import org.hr.rest.dto.RestResponses.StatusResponse;
import org.hr.rest.dto.TrainingWorkflowRequests.*;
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

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Sprint 4 - teste REST-RPC cap-coadă pentru workflow services folosind {@link RestTemplate}.
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
public class Test10_RestWorkflowServices {
    private static final AtomicInteger SEQ = new AtomicInteger();

    @LocalServerPort
    private int port;

    @Autowired
    private RestTemplateBuilder restTemplateBuilder;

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

    private Long employeeIdOf(String username) {
        UserAccount[] accounts = restTemplate.getForObject(
                url("/api/accounts?username=" + username), UserAccount[].class);
        assertNotNull(accounts);
        assertEquals(1, accounts.length);
        return accounts[0].getEmployee().getId();
    }

    private Long engineeringId() {
        Department dept = restTemplate.getForObject(url("/api/departments/search?name=Engineering"), Department.class);
        assertNotNull(dept);
        return dept.getId();
    }

    private Long softwareEngineerId() {
        JobPosition pos = restTemplate.getForObject(
                url("/api/job-positions/by-title?title=Software Engineer"), JobPosition.class);
        assertNotNull(pos);
        return pos.getId();
    }

    @Test
    void organizationWorkflowLifecycleAndPermissionsOverRest() {
        Long adminId = employeeIdOf(IHrSampleDataFactory.ADMIN_USERNAME);
        Long employeeActor = employeeIdOf(IHrSampleDataFactory.ENGINEER_USERNAME_PREFIX + "1");
        String tag = uniqueTag();

        assertThrows(HttpClientErrorException.Forbidden.class, () -> restTemplate.postForEntity(
                url("/api/workflows/organization/departments"),
                new CreateDepartmentCmd(employeeActor, "ForbiddenDept-" + tag, null),
                IdResponse.class));

        ResponseEntity<IdResponse> deptResp = restTemplate.postForEntity(
                url("/api/workflows/organization/departments"),
                new CreateDepartmentCmd(adminId, "WorkflowDept-" + tag, engineeringId()),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, deptResp.getStatusCode());
        Long deptId = deptResp.getBody().id();

        ResponseEntity<IdResponse> posResp = restTemplate.postForEntity(
                url("/api/workflows/organization/job-positions"),
                new CreateJobPositionCmd(adminId, "Lead-" + tag, "G6"),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, posResp.getStatusCode());
        Long posId = posResp.getBody().id();

        ResponseEntity<IdResponse> empResp = restTemplate.postForEntity(
                url("/api/workflows/organization/employees"),
                new CreateEmployeeCmd(adminId, "Maria", "Wf" + tag, "maria." + tag + "@wf.example",
                        "0722000111", LocalDate.now().minusMonths(3), deptId, posId,
                        employeeIdOf(IHrSampleDataFactory.MANAGER_USERNAME)),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, empResp.getStatusCode());
        Long empId = empResp.getBody().id();

        ResponseEntity<Void> headResp = restTemplate.postForEntity(
                url("/api/workflows/organization/departments/" + deptId + "/head?adminId=" + adminId
                        + "&employeeId=" + empId),
                null, Void.class);
        assertEquals(HttpStatus.NO_CONTENT, headResp.getStatusCode());

        ResponseEntity<IdResponse> accResp = restTemplate.postForEntity(
                url("/api/workflows/organization/accounts"),
                new CreateUserAccountCmd(adminId, empId, "maria." + tag, "{hash}", Set.of(Role.EMPLOYEE)),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, accResp.getStatusCode());
        Long accountId = accResp.getBody().id();

        restTemplate.exchange(
                url("/api/workflows/organization/accounts/" + accountId + "/roles"),
                HttpMethod.PUT, new HttpEntity<>(new ChangeRolesCmd(adminId, Set.of(Role.MANAGER, Role.EMPLOYEE))),
                Void.class);
        restTemplate.put(
                url("/api/workflows/organization/accounts/" + accountId + "/enabled?adminId=" + adminId + "&enabled=false"),
                null);

        EmployeeProfileView archived = restTemplate.postForObject(
                url("/api/workflows/organization/employees/" + empId + "/archive?adminId=" + adminId),
                null, EmployeeProfileView.class);
        assertNotNull(archived);
        assertTrue(archived.isArchived());

        EmployeeProfileView fetchedProfile = restTemplate.getForObject(
                url("/api/workflows/organization/employees/" + empId + "/profile"), EmployeeProfileView.class);
        assertNotNull(fetchedProfile);
        assertTrue(fetchedProfile.isArchived());

        HrAuditView[] audit = restTemplate.getForObject(
                url("/api/audit?entityType=Employee&entityId=" + empId), HrAuditView[].class);
        assertNotNull(audit);
        assertTrue(Arrays.stream(audit).anyMatch(a -> a.getOperation() == HrAuditView.AuditOperation.CREATED));
        assertTrue(Arrays.stream(audit).anyMatch(a -> a.getOperation() == HrAuditView.AuditOperation.ARCHIVED));
    }

    @Test
    void recruitmentWorkflowEndToEndOverRest() {
        Long adminId = employeeIdOf(IHrSampleDataFactory.ADMIN_USERNAME);
        Long managerId = employeeIdOf(IHrSampleDataFactory.MANAGER_USERNAME);
        Long recruiterId = employeeIdOf(IHrSampleDataFactory.RECRUITER_USERNAME);
        Long interviewerId = employeeIdOf(IHrSampleDataFactory.INTERVIEWER_USERNAME);
        String tag = uniqueTag();

        ResponseEntity<IdResponse> reqResp = restTemplate.postForEntity(
                url("/api/workflows/recruitment/requests"),
                new CreateRecruitmentRequestCmd(managerId, engineeringId(), softwareEngineerId(), 1, "REST team"),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, reqResp.getStatusCode());
        Long requestId = reqResp.getBody().id();

        StatusResponse decision = restTemplate.postForObject(
                url("/api/workflows/recruitment/requests/" + requestId + "/decision?adminId=" + adminId + "&approve=true"),
                null, StatusResponse.class);
        assertNotNull(decision);
        assertEquals("APPROVED", decision.status());

        ResponseEntity<IdResponse> openingResp = restTemplate.postForEntity(
                url("/api/workflows/recruitment/openings"),
                new PublishOpeningCmd(recruiterId, requestId, "Backend Java " + tag, "Spring REST",
                        LocalDate.now().plusDays(20)),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, openingResp.getStatusCode());
        Long openingId = openingResp.getBody().id();

        String candidateEmail = "hire." + tag + "@cand.example";
        ResponseEntity<IdResponse> appResp = restTemplate.postForEntity(
                url("/api/workflows/recruitment/applications"),
                new RegisterApplicationCmd(recruiterId, openingId, "Alex", "Rest" + tag,
                        candidateEmail, "0755111222", "cv.pdf"),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, appResp.getStatusCode());
        Long applicationId = appResp.getBody().id();

        StatusResponse screened = restTemplate.postForObject(
                url("/api/workflows/recruitment/applications/" + applicationId + "/screen?recruiterId="
                        + recruiterId + "&passed=true"),
                null, StatusResponse.class);
        assertNotNull(screened);
        assertEquals("SCREENING", screened.status());

        ResponseEntity<IdResponse> interviewResp = restTemplate.postForEntity(
                url("/api/workflows/recruitment/interviews"),
                new ScheduleInterviewCmd(recruiterId, applicationId, LocalDateTime.now().plusDays(3),
                        "Room REST", Set.of(interviewerId)),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, interviewResp.getStatusCode());
        Long interviewId = interviewResp.getBody().id();

        ResponseEntity<IdResponse> feedbackResp = restTemplate.postForEntity(
                url("/api/workflows/recruitment/interviews/" + interviewId + "/feedbacks"),
                new SubmitFeedbackCmd(interviewerId, 9, "Strong Spring knowledge", Recommendation.STRONG_YES),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, feedbackResp.getStatusCode());

        assertThrows(HttpClientErrorException.BadRequest.class, () -> restTemplate.postForEntity(
                url("/api/workflows/recruitment/interviews/" + interviewId + "/feedbacks"),
                new SubmitFeedbackCmd(interviewerId, 8, "Duplicate", Recommendation.YES),
                IdResponse.class));

        Interview interview = restTemplate.getForObject(
                url("/api/recruitment/interviews/" + interviewId), Interview.class);
        assertNotNull(interview);
        assertEquals(1, interview.getFeedbacks().size());
        assertEquals(9, interview.getFeedbacks().get(0).getScore());

        ResponseEntity<Void> completed = restTemplate.postForEntity(
                url("/api/workflows/recruitment/interviews/" + interviewId + "/complete?recruiterId=" + recruiterId),
                null, Void.class);
        assertEquals(HttpStatus.NO_CONTENT, completed.getStatusCode());

        ApplicationScoreView scoreView = restTemplate.getForObject(
                url("/api/workflows/recruitment/applications/" + applicationId + "/score"),
                ApplicationScoreView.class);
        assertNotNull(scoreView);
        assertEquals(9.0, scoreView.getAverageScore());
        assertEquals(1, scoreView.getCompletedInterviews());

        ResponseEntity<IdResponse> offerResp = restTemplate.postForEntity(
                url("/api/workflows/recruitment/offers"),
                new IssueOfferCmd(recruiterId, applicationId, new BigDecimal("14000.00"),
                        LocalDate.now().plusDays(14), LocalDate.now().plusDays(3)),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, offerResp.getStatusCode());
        Long offerId = offerResp.getBody().id();

        CountResponse generated = restTemplate.postForObject(
                url("/api/notifications/generate-deadlines?daysAhead=7"), null, CountResponse.class);
        assertNotNull(generated);
        assertTrue(generated.count() >= 1);

        Notification[] recruiterNotifs = restTemplate.getForObject(
                url("/api/notifications?employeeId=" + recruiterId), Notification[].class);
        assertNotNull(recruiterNotifs);
        Notification offerNotif = Arrays.stream(recruiterNotifs)
                .filter(n -> "OFFER".equals(n.getReferenceType()) && offerId.equals(n.getReferenceId()))
                .findFirst()
                .orElseThrow();
        Notification readNotif = restTemplate.postForObject(
                url("/api/notifications/" + offerNotif.getId() + "/read"), null, Notification.class);
        assertNotNull(readNotif);
        assertTrue(readNotif.isRead());

        IdResponse hired = restTemplate.postForObject(
                url("/api/workflows/recruitment/offers/" + offerId + "/response?recruiterId="
                        + recruiterId + "&accepted=true"),
                null, IdResponse.class);
        assertNotNull(hired);
        assertNotNull(hired.id());

        Employee newHire = restTemplate.getForObject(url("/api/employees/" + hired.id()), Employee.class);
        assertNotNull(newHire);
        assertEquals(candidateEmail, newHire.getContactInfo().getEmail());
    }

    @Test
    void trainingWorkflowEndToEndOverRest_onlineSessionAndCertification() {
        Long trainerId = employeeIdOf(IHrSampleDataFactory.TRAINER_USERNAME);
        Long emp1 = employeeIdOf(IHrSampleDataFactory.ENGINEER_USERNAME_PREFIX + "2");
        Long emp2 = employeeIdOf(IHrSampleDataFactory.ENGINEER_USERNAME_PREFIX + "3");
        String tag = uniqueTag();
        String courseCode = "RESTWF-" + tag;

        assertThrows(HttpClientErrorException.Forbidden.class, () -> restTemplate.postForEntity(
                url("/api/workflows/training/courses"),
                new CreateCourseCmd(emp1, "NOPE-" + tag, "Unauthorized", 8, Set.of()),
                IdResponse.class));

        Competency[] comps = restTemplate.getForObject(url("/api/training/competencies"), Competency[].class);
        assertNotNull(comps);
        assertTrue(comps.length >= 1);

        ResponseEntity<IdResponse> courseResp = restTemplate.postForEntity(
                url("/api/workflows/training/courses"),
                new CreateCourseCmd(trainerId, courseCode, "REST Workflow Course", 16, Set.of(comps[0].getId())),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, courseResp.getStatusCode());
        Long courseId = courseResp.getBody().id();

        ResponseEntity<IdResponse> sessionResp = restTemplate.postForEntity(
                url("/api/workflows/training/sessions/online"),
                new PlanOnlineSessionCmd(trainerId, courseId, LocalDateTime.now().plusDays(5),
                        LocalDateTime.now().plusDays(6), "Zoom", "https://zoom.example/" + tag, "Trainer", 2),
                IdResponse.class);
        assertEquals(HttpStatus.CREATED, sessionResp.getStatusCode());
        Long sessionId = sessionResp.getBody().id();

        ResponseEntity<IdResponse> enrollResp = restTemplate.postForEntity(
                url("/api/workflows/training/sessions/" + sessionId + "/enrollments?actorId="
                        + emp1 + "&employeeId=" + emp1),
                null, IdResponse.class);
        assertEquals(HttpStatus.CREATED, enrollResp.getStatusCode());

        TrainingSessionView summary = restTemplate.getForObject(
                url("/api/workflows/training/sessions/" + sessionId + "/summary"), TrainingSessionView.class);
        assertNotNull(summary);
        assertEquals(1, summary.getAvailableSeats());
        assertEquals(1, summary.getEnrolledCount());

        StatusResponse started = restTemplate.postForObject(
                url("/api/workflows/training/sessions/" + sessionId + "/start?coordinatorId=" + trainerId),
                null, StatusResponse.class);
        assertNotNull(started);
        assertEquals("ONGOING", started.status());

        ResponseEntity<Void> resultResp = restTemplate.postForEntity(
                url("/api/workflows/training/sessions/" + sessionId + "/results"),
                new RecordResultCmd(trainerId, emp1, true, new BigDecimal("95.50"), true),
                Void.class);
        assertEquals(HttpStatus.NO_CONTENT, resultResp.getStatusCode());

        StatusResponse completed = restTemplate.postForObject(
                url("/api/workflows/training/sessions/" + sessionId + "/complete?coordinatorId=" + trainerId),
                null, StatusResponse.class);
        assertNotNull(completed);
        assertEquals("COMPLETED", completed.status());

        TrainingSession loaded = restTemplate.getForObject(
                url("/api/training/sessions/" + sessionId), TrainingSession.class);
        OnlineTrainingSession online = assertInstanceOf(OnlineTrainingSession.class, loaded);
        assertEquals(1, online.getEnrollments().size());
        Enrollment enrollment = online.getEnrollments().get(0);
        assertTrue(enrollment.isCertified());
        assertEquals(CertificateNumber.of(courseCode, sessionId, emp1), enrollment.getCertificateNumber());

        assertThrows(HttpClientErrorException.BadRequest.class, () -> restTemplate.postForEntity(
                url("/api/workflows/training/sessions/" + sessionId + "/enrollments?actorId="
                        + emp2 + "&employeeId=" + emp2),
                null, IdResponse.class));
    }
}
