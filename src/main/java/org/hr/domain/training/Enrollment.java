package org.hr.domain.training;

import com.fasterxml.jackson.annotation.JsonBackReference;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import jakarta.persistence.*;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.hr.domain.common.BaseEntity;
import org.hr.domain.organization.Employee;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Entitate componenta a agregatului {@link TrainingSession} (RQ-07): inscriere, rezultat, certificare. */
@Entity
@JsonRootName("enrollment")
@Getter @Setter @NoArgsConstructor
public class Enrollment extends BaseEntity {
    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "session_id")
    @JsonBackReference("session-enrollments")
    private TrainingSession session;
    @NotNull(message = "Employee is required!")
    @ManyToOne(optional = false)
    @JsonIgnoreProperties(value = {"manager", "department", "hibernateLazyInitializer", "handler"}, allowSetters = true)
    private Employee employee;
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private EnrollmentStatus status = EnrollmentStatus.ENROLLED;
    @DecimalMin(value = "0", message = "Result score cannot be negative!")
    @DecimalMax(value = "100", message = "Result score cannot exceed 100!")
    @Column(precision = 5, scale = 2)
    private BigDecimal resultScore;
    private boolean certified;
    /** Value Object stocat ca text prin {@link CertificateNumberConverter} (@Convert). */
    @Convert(converter = CertificateNumberConverter.class)
    @Column(name = "certificate_number", length = 100)
    @JsonProperty("certificateNumber")
    private CertificateNumber certificateNumber;
    private LocalDate certifiedOn;
}
