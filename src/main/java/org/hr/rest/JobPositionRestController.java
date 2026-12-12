package org.hr.rest;

import org.hr.domain.common.BusinessValidationException;
import org.hr.domain.common.ConcurrentUpdateException;
import org.hr.domain.common.EntityNotFoundException;
import org.hr.domain.organization.JobPosition;
import org.hr.infrastructure.IJobPositionEntityRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Spring RESTful Resource Controller pentru {@link JobPosition}. */
@RestController
@RequestMapping("/api/job-positions")
public class JobPositionRestController {
    @Autowired
    private IJobPositionEntityRepository jobPositionRepository;

    @GetMapping
    public List<JobPosition> getAll(@RequestParam(defaultValue = "false") boolean activeOnly) {
        return activeOnly ? jobPositionRepository.findByActiveTrue() : jobPositionRepository.findAll();
    }

    @GetMapping("/{id}")
    public JobPosition getById(@PathVariable Long id) {
        return jobPositionRepository.requireById(id);
    }

    @GetMapping("/by-title")
    public JobPosition findByTitle(@RequestParam String title) {
        return jobPositionRepository.findByTitle(title)
                .orElseThrow(() -> new EntityNotFoundException("JobPosition", title));
    }

    @PostMapping
    @Transactional
    public ResponseEntity<JobPosition> create(@RequestBody JobPosition payload) {
        if (payload.getTitle() == null || payload.getTitle().isBlank())
            throw new BusinessValidationException("Job position title is required!");
        payload.setId(null);
        payload.setVersion(null);
        JobPosition saved = jobPositionRepository.add(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(saved);
    }

    @PutMapping("/{id}")
    @Transactional
    public JobPosition update(@PathVariable Long id, @RequestBody JobPosition payload) {
        JobPosition existing = jobPositionRepository.requireById(id);
        if (payload.getVersion() != null && !payload.getVersion().equals(existing.getVersion()))
            throw new ConcurrentUpdateException("JobPosition", id, payload.getVersion(), existing.getVersion());
        if (payload.getTitle() == null || payload.getTitle().isBlank())
            throw new BusinessValidationException("Job position title is required!");
        existing.setTitle(payload.getTitle());
        existing.setDescription(payload.getDescription());
        existing.setGrade(payload.getGrade());
        existing.setActive(payload.isActive());
        return jobPositionRepository.add(existing);
    }

    @DeleteMapping("/{id}")
    @Transactional
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        JobPosition existing = jobPositionRepository.requireById(id);
        jobPositionRepository.remove(existing);
        return ResponseEntity.noContent().build();
    }
}
