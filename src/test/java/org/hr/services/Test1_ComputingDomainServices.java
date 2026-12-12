package org.hr.services;

import org.hr.HrTestSupport;
import org.hr.domain.organization.Employee;
import org.hr.domain.recruitment.Offer;
import org.hr.domain.recruitment.OfferStatus;
import org.hr.domain.training.*;
import org.hr.infrastructure.IEmployeeEntityFactory;
import org.hr.infrastructure.ITrainingEntityFactory;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDate;
import java.time.Period;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/** COMPUTATION Business Service Tests (CR-05, CR-08, CR-10 + Value Object). Strategy: Simple-Facade. */
public class Test1_ComputingDomainServices extends HrTestSupport {

    @Autowired private IEmployeeComputingService employeeComputing;
    @Autowired private ITrainingComputingService trainingComputing;
    @Autowired private IRecruitmentComputingService recruitmentComputing;
    @Autowired private ITrainingEntityFactory trainingFactory;
    @Autowired private IEmployeeEntityFactory employeeFactory;


    @Test
    void cr05_availableSeatsCountEnrolledAndAttendedOnly() {
        Course course = trainingFactory.buildCourse("CR05-X", "t", 8, Set.of());
        TrainingSession s = trainingFactory.buildTrainingSession(course, java.time.LocalDateTime.now().plusDays(3),
                java.time.LocalDateTime.now().plusDays(4), "room", "trainer", 5, null);
        Employee e = employee(idOf("engineer1"));
        for (EnrollmentStatus st : new EnrollmentStatus[]{EnrollmentStatus.ENROLLED, EnrollmentStatus.ATTENDED,
                EnrollmentStatus.ABSENT, EnrollmentStatus.CANCELLED}) {
            Enrollment en = s.addEnrollment(trainingFactory.buildEnrollment(e));
            en.setStatus(st);
        }
        assertEquals(3, trainingComputing.computeAvailableSeats(s));                      // 5 - (ENROLLED + ATTENDED)
        assertEquals(3, trainingComputing.computeAvailableSeatsOf(s).getAvailableSeats());
        assertEquals(2, trainingComputing.toView(s).getEnrolledCount());
    }

    @Test
    void cr08_seniorityUsesTerminationDateOrToday() {
        Employee e = employeeFactory.buildEmployee("A", "B", "sen@test.example", null,
                LocalDate.of(2020, 1, 15), engineering(), softwareEngineer(), null);
        e.setTerminationDate(LocalDate.of(2022, 3, 20));
        assertEquals(Period.of(2, 2, 5), employeeComputing.computeSeniority(e));
        e.setTerminationDate(null);
        e.setHireDate(LocalDate.now().minusYears(3));
        assertEquals(Period.ofYears(3), employeeComputing.computeSeniorityOf(e).getSeniority());
    }

    @Test
    void cr10_offerExpiry() {
        Offer offer = new Offer();
        offer.setValidUntil(LocalDate.now().minusDays(1));
        offer.setStatus(OfferStatus.SENT);
        assertTrue(recruitmentComputing.isOfferExpired(offer));
        offer.setValidUntil(LocalDate.now());
        assertFalse(recruitmentComputing.isOfferExpired(offer));                         // azi nu este expirata
        offer.setValidUntil(LocalDate.now().minusDays(1));
        offer.setStatus(OfferStatus.ACCEPTED);
        assertFalse(recruitmentComputing.isOfferExpired(offer));                         // doar SENT expira
    }

    @Test
    void certificateNumberValueObjectFormatAndParsing() {
        assertEquals("CERT-JAVA-101-12-7", CertificateNumber.of("JAVA-101", 12L, 7L).toString());
        assertEquals(CertificateNumber.of("JAVA-101", 12L, 7L), CertificateNumber.parse("CERT-JAVA-101-12-7"));
        assertThrows(IllegalArgumentException.class, () -> CertificateNumber.parse("CERT-12"));
    }
}
