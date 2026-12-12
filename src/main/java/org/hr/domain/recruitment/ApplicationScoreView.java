package org.hr.domain.recruitment;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import lombok.Value;

/** Domain Entity View: scorul mediu al unei candidaturi (CR-06). */
@Value
@JsonRootName("applicationScore")
@JsonIgnoreProperties(ignoreUnknown = true)
public class ApplicationScoreView {
    Long applicationId;
    String candidateName;
    String openingReference;
    ApplicationStatus status;
    /** null daca nu exista feedback in interviuri COMPLETED */
    Double averageScore;
    int completedInterviews;

    @JsonCreator
    public static ApplicationScoreView of(@JsonProperty("applicationId") Long applicationId,
                                          @JsonProperty("candidateName") String candidateName,
                                          @JsonProperty("openingReference") String openingReference,
                                          @JsonProperty("status") ApplicationStatus status,
                                          @JsonProperty("averageScore") Double averageScore,
                                          @JsonProperty("completedInterviews") int completedInterviews) {
        return new ApplicationScoreView(applicationId, candidateName, openingReference,
                status, averageScore, completedInterviews);
    }
}
