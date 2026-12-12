package org.hr.rest;

import org.hr.application.ITrainingWorkflowService;
import org.hr.domain.training.SessionStatus;
import org.hr.domain.training.TrainingSessionView;
import org.hr.rest.dto.RestResponses.IdResponse;
import org.hr.rest.dto.RestResponses.StatusResponse;
import org.hr.rest.dto.TrainingWorkflowRequests.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Set;

/** Spring REST-RPC Controller pentru fluxurile de training (UC-17, UC-20 .. UC-22). */
@RestController
@RequestMapping("/api/workflows/training")
public class TrainingWorkflowRestController {
    @Autowired
    private ITrainingWorkflowService trainingWorkflow;

    @PostMapping("/courses")
    public ResponseEntity<IdResponse> createCourse(@RequestBody CreateCourseCmd cmd) {
        Long id = trainingWorkflow.createCourse(
                cmd.coordinatorId(), cmd.code(), cmd.title(), cmd.durationHours(),
                cmd.competencyIds() == null ? Set.of() : cmd.competencyIds());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PutMapping("/courses/{courseId}/active")
    public ResponseEntity<Void> setCourseActive(@PathVariable Long courseId,
                                                @RequestParam Long coordinatorId,
                                                @RequestParam boolean active) {
        trainingWorkflow.setCourseActive(coordinatorId, courseId, active);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sessions")
    public ResponseEntity<IdResponse> planSession(@RequestBody PlanSessionCmd cmd) {
        Long id = trainingWorkflow.planSession(
                cmd.coordinatorId(), cmd.courseId(), cmd.startsAt(), cmd.endsAt(),
                cmd.location(), cmd.trainer(), cmd.capacity());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/sessions/online")
    public ResponseEntity<IdResponse> planOnlineSession(@RequestBody PlanOnlineSessionCmd cmd) {
        Long id = trainingWorkflow.planOnlineSession(
                cmd.coordinatorId(), cmd.courseId(), cmd.startsAt(), cmd.endsAt(),
                cmd.platform(), cmd.meetingUrl(), cmd.trainer(), cmd.capacity());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/sessions/{sessionId}/enrollments")
    public ResponseEntity<IdResponse> enrollEmployee(@PathVariable Long sessionId,
                                                     @RequestParam Long actorId,
                                                     @RequestParam Long employeeId) {
        Long id = trainingWorkflow.enrollEmployee(actorId, sessionId, employeeId);
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @DeleteMapping("/sessions/{sessionId}/enrollments/{employeeId}")
    public ResponseEntity<Void> cancelEnrollment(@PathVariable Long sessionId,
                                                 @PathVariable Long employeeId,
                                                 @RequestParam Long actorId) {
        trainingWorkflow.cancelEnrollment(actorId, sessionId, employeeId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sessions/{sessionId}/start")
    public StatusResponse startSession(@PathVariable Long sessionId, @RequestParam Long coordinatorId) {
        SessionStatus status = trainingWorkflow.startSession(coordinatorId, sessionId);
        return new StatusResponse(status.name());
    }

    @PostMapping("/sessions/{sessionId}/results")
    public ResponseEntity<Void> recordResult(@PathVariable Long sessionId, @RequestBody RecordResultCmd cmd) {
        trainingWorkflow.recordResult(
                cmd.coordinatorId(), sessionId, cmd.employeeId(),
                cmd.attended(), cmd.score(), cmd.certified());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/sessions/{sessionId}/complete")
    public StatusResponse completeSession(@PathVariable Long sessionId, @RequestParam Long coordinatorId) {
        SessionStatus status = trainingWorkflow.completeSession(coordinatorId, sessionId);
        return new StatusResponse(status.name());
    }

    @PostMapping("/sessions/{sessionId}/cancel")
    public StatusResponse cancelSession(@PathVariable Long sessionId, @RequestParam Long coordinatorId) {
        SessionStatus status = trainingWorkflow.cancelSession(coordinatorId, sessionId);
        return new StatusResponse(status.name());
    }

    @GetMapping("/sessions/{sessionId}/summary")
    public TrainingSessionView getSessionSummary(@PathVariable Long sessionId) {
        return trainingWorkflow.getSessionSummary(sessionId);
    }
}
