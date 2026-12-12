package org.hr.rest;

import org.hr.domain.common.ConcurrentUpdateException;
import org.hr.domain.common.EntityNotFoundException;
import org.hr.domain.organization.Employee;
import org.hr.domain.organization.EmployeeProfileView;
import org.hr.infrastructure.IDepartmentEntityRepository;
import org.hr.infrastructure.IEmployeeEntityRepository;
import org.hr.infrastructure.IEmployeeJpaRepository;
import org.hr.infrastructure.IJobPositionEntityRepository;
import org.hr.services.IEmployeeComputingService;
import org.hr.services.IEmployeeValidatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Spring RESTful Resource Controller pentru {@link Employee}. */
@RestController
@RequestMapping("/api/employees")
public class EmployeeRestController {
    @Autowired
    private IEmployeeEntityRepository employeeRepository;

    @Autowired
    private IEmployeeJpaRepository employeeJpaRepository;

    @Autowired
    private IDepartmentEntityRepository departmentRepository;

    @Autowired
    private IJobPositionEntityRepository jobPositionRepository;

    @Autowired
    private IEmployeeValidatingService employeeValidator;

    @Autowired
    private IEmployeeComputingService computingService;

    @GetMapping
    @Transactional(readOnly = true)
    public List<Employee> getAll(@RequestParam(required = false) String name,
                                 @RequestParam(required = false) Long departmentId) {
        List<Employee> employees;
        if (name != null && !name.isBlank())
            employees = employeeRepository.searchActiveByName(name);
        else if (departmentId != null)
            employees = employeeJpaRepository.findActiveByDepartment(departmentId);
        else
            employees = employeeJpaRepository.findAllWithDetails();
        employees.forEach(computingService::computeSeniorityOf);
        return employees;
    }

    @GetMapping("/{id}")
    @Transactional(readOnly = true)
    public Employee getById(@PathVariable Long id) {
        return computingService.computeSeniorityOf(employeeRepository.requireById(id));
    }

    @GetMapping("/by-code/{code}")
    @Transactional(readOnly = true)
    public Employee getByCode(@PathVariable String code) {
        return employeeRepository.findByEmployeeCode(code)
                .map(computingService::computeSeniorityOf)
                .orElseThrow(() -> new EntityNotFoundException("Employee", code));
    }

    @GetMapping("/by-email")
    @Transactional(readOnly = true)
    public Employee getByEmail(@RequestParam String email) {
        return employeeRepository.findByContactInfoEmail(email)
                .map(computingService::computeSeniorityOf)
                .orElseThrow(() -> new EntityNotFoundException("Employee", email));
    }

    @GetMapping("/{id}/profile")
    @Transactional(readOnly = true)
    public EmployeeProfileView getProfile(@PathVariable Long id) {
        return computingService.toProfileView(employeeRepository.requireById(id));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Employee> create(@RequestBody Employee payload) {
        payload.setId(null);
        payload.setVersion(null);
        if (payload.getEmployeeCode() == null || payload.getEmployeeCode().isBlank())
            payload.setEmployeeCode(String.format("EMP-%04d", employeeRepository.count() + 1));
        if (payload.getDepartment() != null && payload.getDepartment().getId() != null)
            payload.setDepartment(departmentRepository.requireById(payload.getDepartment().getId()));
        if (payload.getJobPosition() != null && payload.getJobPosition().getId() != null)
            payload.setJobPosition(jobPositionRepository.requireById(payload.getJobPosition().getId()));
        if (payload.getManager() != null && payload.getManager().getId() != null)
            payload.setManager(employeeRepository.requireById(payload.getManager().getId()));
        else
            payload.setManager(null);
        employeeValidator.validateWithException(payload);
        Employee saved = employeeRepository.add(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(computingService.computeSeniorityOf(saved));
    }

    @PutMapping("/{id}")
    @Transactional
    public Employee update(@PathVariable Long id, @RequestBody Employee payload) {
        Employee existing = employeeRepository.requireById(id);
        if (payload.getVersion() != null && !payload.getVersion().equals(existing.getVersion()))
            throw new ConcurrentUpdateException("Employee", id, payload.getVersion(), existing.getVersion());
        if (payload.getEmployeeCode() != null)
            existing.setEmployeeCode(payload.getEmployeeCode());
        existing.setFirstName(payload.getFirstName());
        existing.setLastName(payload.getLastName());
        existing.setContactInfo(payload.getContactInfo());
        existing.setBirthDate(payload.getBirthDate());
        existing.setHireDate(payload.getHireDate());
        existing.setTerminationDate(payload.getTerminationDate());
        existing.setArchived(payload.isArchived());
        existing.setArchivedAt(payload.getArchivedAt());
        if (payload.getDepartment() != null && payload.getDepartment().getId() != null)
            existing.setDepartment(departmentRepository.requireById(payload.getDepartment().getId()));
        if (payload.getJobPosition() != null && payload.getJobPosition().getId() != null)
            existing.setJobPosition(jobPositionRepository.requireById(payload.getJobPosition().getId()));
        existing.setManager(payload.getManager() != null && payload.getManager().getId() != null
                ? employeeRepository.requireById(payload.getManager().getId()) : null);
        employeeValidator.validateWithException(existing);
        return computingService.computeSeniorityOf(employeeRepository.add(existing));
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Employee existing = employeeRepository.requireById(id);
        employeeRepository.remove(existing);
        return ResponseEntity.noContent().build();
    }
}
