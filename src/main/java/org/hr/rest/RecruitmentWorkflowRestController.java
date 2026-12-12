package org.hr.rest;

import org.hr.application.IRecruitmentWorkflowService;
import org.hr.domain.recruitment.ApplicationScoreView;
import org.hr.domain.recruitment.ApplicationStatus;
import org.hr.domain.recruitment.RequestStatus;
import org.hr.rest.dto.RecruitmentWorkflowRequests.*;
import org.hr.rest.dto.RestResponses.CountResponse;
import org.hr.rest.dto.RestResponses.IdResponse;
import org.hr.rest.dto.RestResponses.StatusResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/** Spring REST-RPC Controller pentru fluxul de recrutare (UC-04 .. UC-12). */
@RestController
@RequestMapping("/api/workflows/recruitment")
public class RecruitmentWorkflowRestController {
    @Autowired
    private IRecruitmentWorkflowService recruitmentWorkflow;

    @PostMapping("/requests")
    public ResponseEntity<IdResponse> createRequest(@RequestBody CreateRecruitmentRequestCmd cmd) {
        Long id = recruitmentWorkflow.createAndSubmitRecruitmentRequest(
                cmd.managerId(), cmd.departmentId(), cmd.jobPositionId(),
                cmd.headcount(), cmd.justification());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/requests/{requestId}/decision")
    public StatusResponse decideRequest(@PathVariable Long requestId,
                                        @RequestParam Long adminId,
                                        @RequestParam boolean approve) {
        RequestStatus status = recruitmentWorkflow.decideRecruitmentRequest(adminId, requestId, approve);
        return new StatusResponse(status.name());
    }

    @PostMapping("/openings")
    public ResponseEntity<IdResponse> publishOpening(@RequestBody PublishOpeningCmd cmd) {
        Long id = recruitmentWorkflow.publishJobOpening(
                cmd.recruiterId(), cmd.requestId(), cmd.title(), cmd.description(), cmd.closingDate());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/applications")
    public ResponseEntity<IdResponse> registerApplication(@RequestBody RegisterApplicationCmd cmd) {
        Long id = recruitmentWorkflow.registerApplication(
                cmd.recruiterId(), cmd.openingId(), cmd.firstName(), cmd.lastName(),
                cmd.email(), cmd.phone(), cmd.cvPath());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/applications/{applicationId}/screen")
    public StatusResponse screenApplication(@PathVariable Long applicationId,
                                            @RequestParam Long recruiterId,
                                            @RequestParam boolean passed) {
        ApplicationStatus status = recruitmentWorkflow.screenApplication(recruiterId, applicationId, passed);
        return new StatusResponse(status.name());
    }

    @PostMapping("/interviews")
    public ResponseEntity<IdResponse> scheduleInterview(@RequestBody ScheduleInterviewCmd cmd) {
        Long id = recruitmentWorkflow.scheduleInterview(
                cmd.recruiterId(), cmd.applicationId(), cmd.scheduledAt(), cmd.location(),
                cmd.interviewerIds() == null ? Set.of() : cmd.interviewerIds());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/interviews/{interviewId}/feedbacks")
    public ResponseEntity<IdResponse> submitFeedback(@PathVariable Long interviewId,
                                                     @RequestBody SubmitFeedbackCmd cmd) {
        Long id = recruitmentWorkflow.submitInterviewFeedback(
                cmd.interviewerId(), interviewId, cmd.score(), cmd.comments(), cmd.recommendation());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/interviews/{interviewId}/complete")
    public ResponseEntity<Void> completeInterview(@PathVariable Long interviewId,
                                                  @RequestParam Long recruiterId) {
        recruitmentWorkflow.completeInterview(recruiterId, interviewId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/offers")
    public ResponseEntity<IdResponse> issueOffer(@RequestBody IssueOfferCmd cmd) {
        Long id = recruitmentWorkflow.issueOffer(
                cmd.recruiterId(), cmd.applicationId(), cmd.proposedSalary(),
                cmd.startDate(), cmd.validUntil());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/offers/{offerId}/response")
    public IdResponse registerOfferResponse(@PathVariable Long offerId,
                                            @RequestParam Long recruiterId,
                                            @RequestParam boolean accepted) {
        return new IdResponse(recruitmentWorkflow.registerOfferResponse(recruiterId, offerId, accepted));
    }

    @PostMapping("/offers/expire-overdue")
    public CountResponse expireOverdueOffers() {
        return new CountResponse(recruitmentWorkflow.expireOverdueOffers());
    }

    @GetMapping("/applications/{applicationId}/score")
    public ApplicationScoreView getApplicationScore(@PathVariable Long applicationId) {
        return recruitmentWorkflow.getApplicationScore(applicationId);
    }
}
