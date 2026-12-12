package org.hr.domain.organization;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import jakarta.persistence.*;
import jakarta.validation.Valid;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Past;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hr.domain.common.BaseEntity;
import org.hr.domain.common.ContactInfo;

import java.time.Instant;
import java.time.LocalDate;
import java.time.Period;

/**
 * Entitate radacina (RQ-01). Nu se sterge fizic, ci se arhiveaza logic (archived, archivedAt) - VR-28.
 * Campul calculat {@code seniority} (CR-08) este completat de IEmployeeComputingService.
 */
@Entity
@JsonRootName("employee")
@Getter @Setter @NoArgsConstructor
public class Employee extends BaseEntity {
    @NotBlank(message = "Employee code is required!")
    @Size(max = 20, message = "Employee code is too long!")
    @Column(name = "employee_code", nullable = false, unique = true, length = 20)
    @JsonProperty("employeeCode")
    private String employeeCode;
    @NotBlank(message = "First name is required!")
    @Size(max = 100)
    @Column(nullable = false)
    private String firstName;
    @NotBlank(message = "Last name is required!")
    @Size(max = 100)
    @Column(nullable = false)
    private String lastName;
    @NotNull(message = "Contact info is required!")
    @Valid
    @Embedded
    private ContactInfo contactInfo;
    @Past(message = "Birth date must be in the past!")
    private LocalDate birthDate;
    @NotNull(message = "Hire date is required!")
    @Column(nullable = false)
    private LocalDate hireDate;
    private LocalDate terminationDate;
    @NotNull(message = "Department is required!")
    @ManyToOne(optional = false)
    @JsonIgnoreProperties(value = {"head", "parent", "hibernateLazyInitializer", "handler"}, allowSetters = true)
    private Department department;
    @NotNull(message = "Job position is required!")
    @ManyToOne(optional = false)
    @JsonIgnoreProperties(value = {"hibernateLazyInitializer", "handler"}, allowSetters = true)
    private JobPosition jobPosition;
    @ManyToOne(optional = true)
    @JsonIgnoreProperties(value = {"manager", "department", "hibernateLazyInitializer", "handler"}, allowSetters = true)
    private Employee manager;
    /** arhivare logica - niciodata stergere fizica */
    private boolean archived = false;
    private Instant archivedAt;
    /** computed field (CR-08) */
    @Transient
    private Period seniority;

    @JsonProperty(value = "fullName", access = JsonProperty.Access.READ_ONLY)
    public String getFullName() {
        return firstName + " " + lastName;
    }

    @JsonIgnore
    @AssertTrue(message = "Termination date must not be before hire date!")
    public boolean isTerminationDateValid() {
        return terminationDate == null || hireDate == null || !terminationDate.isBefore(hireDate);
    }
}
