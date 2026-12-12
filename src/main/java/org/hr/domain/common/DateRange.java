package org.hr.domain.common;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.persistence.Embeddable;
import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.NoArgsConstructor;
import lombok.Value;

import java.io.Serializable;
import java.time.LocalDate;

/** Value Object (custom data type): interval calendaristic inclusiv. */
@Embeddable
@Value
@AllArgsConstructor
@NoArgsConstructor(access = AccessLevel.PRIVATE, force = true)
@JsonIgnoreProperties(ignoreUnknown = true)
public class DateRange implements Serializable {
    @NotNull(message = "Start date is required!")
    @JsonProperty("startDate")
    LocalDate startDate;

    @NotNull(message = "End date is required!")
    @JsonProperty("endDate")
    LocalDate endDate;

    @JsonCreator
    public static DateRange of(@JsonProperty("startDate") LocalDate startDate,
                               @JsonProperty("endDate") LocalDate endDate) {
        return new DateRange(startDate, endDate);
    }

    @JsonIgnore
    @AssertTrue(message = "End date must not be before start date!")
    public boolean isChronological() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }

    public boolean overlaps(DateRange other) {
        return !this.endDate.isBefore(other.startDate) && !other.endDate.isBefore(this.startDate);
    }

    public boolean contains(LocalDate date) {
        return !date.isBefore(startDate) && !date.isAfter(endDate);
    }
}
