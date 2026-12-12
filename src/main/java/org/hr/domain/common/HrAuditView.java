package org.hr.domain.common;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import lombok.Value;

import java.time.Instant;

/** Domain Entity View pentru auditul fluxurilor de business (analog ProjectAuditView). */
@Value
@JsonRootName("auditEvent")
@JsonIgnoreProperties(ignoreUnknown = true)
public class HrAuditView {
    String entityType;
    Long entityId;
    AuditOperation operation;
    String details;
    Instant at;

    @JsonCreator
    public static HrAuditView of(@JsonProperty("entityType") String entityType,
                                 @JsonProperty("entityId") Long entityId,
                                 @JsonProperty("operation") AuditOperation operation,
                                 @JsonProperty("details") String details,
                                 @JsonProperty("at") Instant at) {
        return new HrAuditView(entityType, entityId, operation, details, at);
    }

    public enum AuditOperation {
        CREATED, UPDATED, SUBMITTED, APPROVED, REJECTED, CANCELLED, PUBLISHED,
        SCHEDULED, COMPLETED, HIRED, ARCHIVED, ASSIGNED, RESOLVED, CLOSED, EXPIRED
    }
}
