package org.hr.rest.dto;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Set;

/** DTO-uri de comanda pentru fluxurile de training (REST-RPC). */
public final class TrainingWorkflowRequests {
    private TrainingWorkflowRequests() {
    }

    public record CreateCourseCmd(Long coordinatorId, String code, String title,
                                  int durationHours, Set<Long> competencyIds) {
    }

    public record PlanSessionCmd(Long coordinatorId, Long courseId, LocalDateTime startsAt,
                                 LocalDateTime endsAt, String location, String trainer, int capacity) {
    }

    public record PlanOnlineSessionCmd(Long coordinatorId, Long courseId, LocalDateTime startsAt,
                                       LocalDateTime endsAt, String platform, String meetingUrl,
                                       String trainer, int capacity) {
    }

    public record RecordResultCmd(Long coordinatorId, Long employeeId, boolean attended,
                                  BigDecimal score, boolean certified) {
    }
}
