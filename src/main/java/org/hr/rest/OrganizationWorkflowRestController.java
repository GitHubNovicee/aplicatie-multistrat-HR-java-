package org.hr.rest;

import org.hr.application.IOrganizationWorkflowService;
import org.hr.domain.organization.EmployeeProfileView;
import org.hr.rest.dto.OrganizationWorkflowRequests.*;
import org.hr.rest.dto.RestResponses.IdResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.Set;

/** Spring REST-RPC Controller pentru fluxurile de organizare (UC-01 .. UC-03). */
@RestController
@RequestMapping("/api/workflows/organization")
public class OrganizationWorkflowRestController {
    @Autowired
    private IOrganizationWorkflowService organizationWorkflow;

    @PostMapping("/departments")
    public ResponseEntity<IdResponse> createDepartment(@RequestBody CreateDepartmentCmd cmd) {
        Long id = organizationWorkflow.createDepartment(cmd.adminId(), cmd.name(), cmd.parentDepartmentId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/job-positions")
    public ResponseEntity<IdResponse> createJobPosition(@RequestBody CreateJobPositionCmd cmd) {
        Long id = organizationWorkflow.createJobPosition(cmd.adminId(), cmd.title(), cmd.grade());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/employees")
    public ResponseEntity<IdResponse> createEmployee(@RequestBody CreateEmployeeCmd cmd) {
        Long id = organizationWorkflow.createEmployee(
                cmd.adminId(), cmd.firstName(), cmd.lastName(), cmd.email(), cmd.phone(),
                cmd.hireDate(), cmd.departmentId(), cmd.jobPositionId(), cmd.managerId());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PostMapping("/departments/{departmentId}/head")
    public ResponseEntity<Void> assignDepartmentHead(@PathVariable Long departmentId,
                                                     @RequestParam Long adminId,
                                                     @RequestParam Long employeeId) {
        organizationWorkflow.assignDepartmentHead(adminId, departmentId, employeeId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/employees/{employeeId}/archive")
    public EmployeeProfileView archiveEmployee(
            @PathVariable Long employeeId,
            @RequestParam Long adminId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate terminationDate) {
        return organizationWorkflow.archiveEmployee(adminId, employeeId, terminationDate);
    }

    @GetMapping("/employees/{employeeId}/profile")
    public EmployeeProfileView getEmployeeProfile(@PathVariable Long employeeId) {
        return organizationWorkflow.getEmployeeProfile(employeeId);
    }

    @PostMapping("/accounts")
    public ResponseEntity<IdResponse> createUserAccount(@RequestBody CreateUserAccountCmd cmd) {
        Long id = organizationWorkflow.createUserAccount(
                cmd.adminId(), cmd.employeeId(), cmd.username(), cmd.passwordHash(),
                cmd.roles() == null ? Set.of() : cmd.roles());
        return ResponseEntity.status(HttpStatus.CREATED).body(new IdResponse(id));
    }

    @PutMapping("/accounts/{accountId}/roles")
    public ResponseEntity<Void> changeAccountRoles(@PathVariable Long accountId, @RequestBody ChangeRolesCmd cmd) {
        organizationWorkflow.changeAccountRoles(cmd.adminId(), accountId,
                cmd.roles() == null ? Set.of() : cmd.roles());
        return ResponseEntity.noContent().build();
    }

    @PutMapping("/accounts/{accountId}/enabled")
    public ResponseEntity<Void> setAccountEnabled(@PathVariable Long accountId,
                                                  @RequestParam Long adminId,
                                                  @RequestParam boolean enabled) {
        organizationWorkflow.setAccountEnabled(adminId, accountId, enabled);
        return ResponseEntity.noContent().build();
    }
}
