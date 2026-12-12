package org.hr.rest.dto;

import org.hr.domain.organization.Role;

import java.time.LocalDate;
import java.util.Set;

/** DTO-uri de comanda pentru fluxurile de organizare (REST-RPC). */
public final class OrganizationWorkflowRequests {
    private OrganizationWorkflowRequests() {
    }

    public record CreateDepartmentCmd(Long adminId, String name, Long parentDepartmentId) {
    }

    public record CreateJobPositionCmd(Long adminId, String title, String grade) {
    }

    public record CreateEmployeeCmd(Long adminId, String firstName, String lastName, String email,
                                    String phone, LocalDate hireDate, Long departmentId,
                                    Long jobPositionId, Long managerId) {
    }

    public record CreateUserAccountCmd(Long adminId, Long employeeId, String username,
                                       String passwordHash, Set<Role> roles) {
    }

    public record ChangeRolesCmd(Long adminId, Set<Role> roles) {
    }
}
