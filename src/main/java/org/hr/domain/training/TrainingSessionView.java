package org.hr.domain.training;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import lombok.Value;

/** Domain Entity View: sinteza unei sesiuni de training (CR-05). */
@Value
@JsonRootName("trainingSessionView")
@JsonIgnoreProperties(ignoreUnknown = true)
public class TrainingSessionView {
    Long sessionId;
    String courseCode;
    String courseTitle;
    SessionStatus status;
    int capacity;
    int availableSeats;
    int enrolledCount;

    @JsonCreator
    public static TrainingSessionView of(@JsonProperty("sessionId") Long sessionId,
                                         @JsonProperty("courseCode") String courseCode,
                                         @JsonProperty("courseTitle") String courseTitle,
                                         @JsonProperty("status") SessionStatus status,
                                         @JsonProperty("capacity") int capacity,
                                         @JsonProperty("availableSeats") int availableSeats,
                                         @JsonProperty("enrolledCount") int enrolledCount) {
        return new TrainingSessionView(sessionId, courseCode, courseTitle, status,
                capacity, availableSeats, enrolledCount);
    }
}
