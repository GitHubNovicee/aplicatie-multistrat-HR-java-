package org.hr.rest;

import org.hr.domain.common.BusinessValidationException;
import org.hr.domain.common.ConcurrentUpdateException;
import org.hr.domain.common.EntityNotFoundException;
import org.hr.domain.organization.Department;
import org.hr.infrastructure.IDepartmentEntityRepository;
import org.hr.infrastructure.IEmployeeEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Spring RESTful Resource Controller pentru {@link Department}. */
@RestController
@RequestMapping("/api/departments")
public class DepartmentRestController {
    @Autowired
    private IDepartmentEntityRepository departmentRepository;

    @Autowired
    private IEmployeeEntityRepository employeeRepository;

    @GetMapping
    public List<Department> getAll() {
        return departmentRepository.findAll();
    }

    @GetMapping("/{id}")
    public Department getById(@PathVariable Long id) {
        return departmentRepository.requireById(id);
    }

    @GetMapping("/search")
    public Department findByName(@RequestParam String name) {
        return departmentRepository.findByName(name)
                .orElseThrow(() -> new EntityNotFoundException("Department", name));
    }

    @GetMapping("/{id}/subdepartments")
    public List<Department> getSubdepartments(@PathVariable Long id) {
        return departmentRepository.findByParent(departmentRepository.requireById(id));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<Department> create(@RequestBody Department payload) {
        if (payload.getName() == null || payload.getName().isBlank())
            throw new BusinessValidationException("Department name is required!");
        payload.setId(null);
        payload.setVersion(null);
        if (payload.getParent() != null && payload.getParent().getId() != null)
            payload.setParent(departmentRepository.requireById(payload.getParent().getId()));
        else
            payload.setParent(null);
        if (payload.getHead() != null && payload.getHead().getId() != null)
            payload.setHead(employeeRepository.requireById(payload.getHead().getId()));
        else
            payload.setHead(null);
        Department saved = departmentRepository.add(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    @Transactional
    public Department update(@PathVariable Long id, @RequestBody Department payload) {
        Department existing = departmentRepository.requireById(id);
        if (payload.getVersion() != null && !payload.getVersion().equals(existing.getVersion()))
            throw new ConcurrentUpdateException("Department", id, payload.getVersion(), existing.getVersion());
        if (payload.getName() == null || payload.getName().isBlank())
            throw new BusinessValidationException("Department name is required!");
        existing.setName(payload.getName());
        existing.setDescription(payload.getDescription());
        existing.setActive(payload.isActive());
        existing.setParent(payload.getParent() != null && payload.getParent().getId() != null
                ? departmentRepository.requireById(payload.getParent().getId()) : null);
        existing.setHead(payload.getHead() != null && payload.getHead().getId() != null
                ? employeeRepository.requireById(payload.getHead().getId()) : null);
        return departmentRepository.add(existing);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        Department existing = departmentRepository.requireById(id);
        departmentRepository.remove(existing);
        return ResponseEntity.noContent().build();
    }
}
