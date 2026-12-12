package org.hr.infrastructure;

import org.hr.domain.organization.Employee;

import java.util.List;

/** (Bonus Sprint 3) Repository JPA complet pentru vizualizarea angajatilor (CRUD + interogari de citire). */
public interface IEmployeeJpaRepository extends IRepository<Employee, Long> {
    /** Toti angajatii, cu departamentul, functia si managerul incarcati dintr-o singura interogare (fara N+1). */
    List<Employee> findAllWithDetails();

    /** Angajatii activi (nearhivati) ai unui departament, ordonati alfabetic. */
    List<Employee> findActiveByDepartment(Long departmentId);
}
