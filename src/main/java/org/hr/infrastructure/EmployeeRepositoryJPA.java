package org.hr.infrastructure;

import org.hr.domain.organization.Employee;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * (Bonus Sprint 3) {@link IEmployeeJpaRepository} implementat peste {@link EntityRepositoryJPA}.
 * VR-28 / RQ-01: angajatii nu se sterg fizic; se arhiveaza logic (Employee.archived).
 */
@Repository
public class EmployeeRepositoryJPA extends EntityRepositoryJPA<Employee> implements IEmployeeJpaRepository {
    public EmployeeRepositoryJPA() {
        super(Employee.class);
    }

    @Override
    public List<Employee> findAllWithDetails() {
        return entityManager.createQuery("""
                select e from Employee e
                join fetch e.department
                join fetch e.jobPosition
                left join fetch e.manager
                order by e.lastName, e.firstName
                """, Employee.class).getResultList();
    }

    @Override
    public List<Employee> findActiveByDepartment(Long departmentId) {
        return entityManager.createQuery("""
                select e from Employee e
                join fetch e.department d
                join fetch e.jobPosition
                where e.archived = false and d.id = :departmentId
                order by e.lastName, e.firstName
                """, Employee.class).setParameter("departmentId", departmentId).getResultList();
    }

    @Override
    public boolean delete(Long id) {
        throw new UnsupportedOperationException("Employees are never physically deleted; archive them instead!");
    }
}
