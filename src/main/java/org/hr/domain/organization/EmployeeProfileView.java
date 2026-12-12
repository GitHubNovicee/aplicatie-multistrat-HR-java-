package org.hr.domain.organization;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import lombok.Value;

import java.time.Period;

/** Domain Entity View: fisa sintetica a angajatului (include vechimea - CR-08). */
@Value
@JsonRootName("employeeProfile")
@JsonIgnoreProperties(ignoreUnknown = true)
public class EmployeeProfileView {
    String employeeCode;
    String fullName;
    String departmentName;
    String jobTitle;
    String managerName;
    boolean archived;
    Period seniority;

    @JsonCreator
    public static EmployeeProfileView of(@JsonProperty("employeeCode") String employeeCode,
                                         @JsonProperty("fullName") String fullName,
                                         @JsonProperty("departmentName") String departmentName,
                                         @JsonProperty("jobTitle") String jobTitle,
                                         @JsonProperty("managerName") String managerName,
                                         @JsonProperty("archived") boolean archived,
                                         @JsonProperty("seniority") Period seniority) {
        return new EmployeeProfileView(employeeCode, fullName, departmentName, jobTitle, managerName, archived, seniority);
    }
}
