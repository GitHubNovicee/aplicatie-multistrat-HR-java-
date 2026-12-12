package org.hr.rest.dto;

import org.hr.domain.recruitment.Recommendation;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Set;

/** DTO-uri de comanda pentru fluxurile de recrutare (REST-RPC). */
public final class RecruitmentWorkflowRequests {
    private RecruitmentWorkflowRequests() {
    }

    public record CreateRecruitmentRequestCmd(Long managerId, Long departmentId, Long jobPositionId,
                                              int headcount, String justification) {
    }

    public record PublishOpeningCmd(Long recruiterId, Long requestId, String title,
                                    String description, LocalDate closingDate) {
    }

    public record RegisterApplicationCmd(Long recruiterId, Long openingId, String firstName,
                                         String lastName, String email, String phone, String cvPath) {
    }

    public record ScheduleInterviewCmd(Long recruiterId, Long applicationId, LocalDateTime scheduledAt,
                                       String location, Set<Long> interviewerIds) {
    }

    public record SubmitFeedbackCmd(Long interviewerId, int score, String comments,
                                    Recommendation recommendation) {
    }

    public record IssueOfferCmd(Long recruiterId, Long applicationId, BigDecimal proposedSalary,
                                LocalDate startDate, LocalDate validUntil) {
    }
}
