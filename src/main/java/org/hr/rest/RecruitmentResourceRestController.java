package org.hr.rest;

import org.hibernate.Hibernate;
import org.hr.domain.common.ConcurrentUpdateException;
import org.hr.domain.common.EntityNotFoundException;
import org.hr.domain.recruitment.*;
import org.hr.infrastructure.*;
import org.hr.services.IRecruitmentComputingService;
import org.hr.services.IRecruitmentValidatingService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Spring RESTful Resource Controller pentru entitatile modulului de Recrutare. */
@RestController
@RequestMapping("/api/recruitment")
public class RecruitmentResourceRestController {
    @Autowired
    private IRecruitmentRequestEntityRepository requestRepository;

    @Autowired
    private IJobOpeningEntityRepository openingRepository;

    @Autowired
    private ICandidateEntityRepository candidateRepository;

    @Autowired
    private IApplicationEntityRepository applicationRepository;

    @Autowired
    private IInterviewEntityRepository interviewRepository;

    @Autowired
    private IOfferEntityRepository offerRepository;

    @Autowired
    private IRecruitmentValidatingService recruitmentValidator;

    @Autowired
    private IRecruitmentComputingService recruitmentComputing;

    // ------------------------------------------------------------------ RecruitmentRequest

    @GetMapping("/requests")
    @Transactional(readOnly = true)
    public List<RecruitmentRequest> getRequests(@RequestParam(required = false) RequestStatus status) {
        List<RecruitmentRequest> requests = status != null
                ? requestRepository.findByStatus(status)
                : requestRepository.findAll();
        requests.forEach(recruitmentComputing::computeRemainingPositionsOf);
        return requests;
    }

    @GetMapping("/requests/{id}")
    @Transactional(readOnly = true)
    public RecruitmentRequest getRequestById(@PathVariable Long id) {
        return recruitmentComputing.computeRemainingPositionsOf(requestRepository.requireById(id));
    }

    // ------------------------------------------------------------------ JobOpening

    @GetMapping("/openings")
    public List<JobOpening> getOpenings(@RequestParam(required = false) OpeningStatus status,
                                        @RequestParam(required = false) String reference) {
        if (reference != null && !reference.isBlank())
            return openingRepository.findByReference(reference).map(List::of).orElse(List.of());
        if (status != null)
            return openingRepository.findByStatus(status);
        return openingRepository.findAll();
    }

    @GetMapping("/openings/{id}")
    public JobOpening getOpeningById(@PathVariable Long id) {
        return openingRepository.requireById(id);
    }

    // ------------------------------------------------------------------ Candidate

    @GetMapping("/candidates")
    public List<Candidate> getCandidates(@RequestParam(required = false) String email) {
        if (email != null && !email.isBlank())
            return candidateRepository.findByContactInfoEmail(email).map(List::of).orElse(List.of());
        return candidateRepository.findAll();
    }

    @GetMapping("/candidates/{id}")
    public Candidate getCandidateById(@PathVariable Long id) {
        return candidateRepository.requireById(id);
    }

    @PostMapping("/candidates")
    @Transactional
    public ResponseEntity<Candidate> createCandidate(@RequestBody Candidate payload) {
        payload.setId(null);
        payload.setVersion(null);
        recruitmentValidator.validateCandidate(payload);
        return ResponseEntity.status(HttpStatus.CREATED).body(candidateRepository.add(payload));
    }

    @PutMapping("/candidates/{id}")
    @Transactional
    public Candidate updateCandidate(@PathVariable Long id, @RequestBody Candidate payload) {
        Candidate existing = candidateRepository.requireById(id);
        if (payload.getVersion() != null && !payload.getVersion().equals(existing.getVersion()))
            throw new ConcurrentUpdateException("Candidate", id, payload.getVersion(), existing.getVersion());
        existing.setFirstName(payload.getFirstName());
        existing.setLastName(payload.getLastName());
        existing.setContactInfo(payload.getContactInfo());
        existing.setCvPath(payload.getCvPath());
        recruitmentValidator.validateCandidate(existing);
        return candidateRepository.add(existing);
    }

    @DeleteMapping("/candidates/{id}")
    @Transactional
    public ResponseEntity<Void> deleteCandidate(@PathVariable Long id) {
        Candidate existing = candidateRepository.requireById(id);
        candidateRepository.remove(existing);
        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------ Application

    @GetMapping("/applications")
    @Transactional(readOnly = true)
    public List<Application> getApplications(@RequestParam(required = false) ApplicationStatus status,
                                             @RequestParam(required = false) Long openingId) {
        List<Application> apps;
        if (openingId != null)
            apps = applicationRepository.findByJobOpening(openingRepository.requireById(openingId));
        else if (status != null)
            apps = applicationRepository.findByStatus(status);
        else
            apps = applicationRepository.findAll();
        apps.forEach(recruitmentComputing::computeAverageScoreOf);
        return apps;
    }

    @GetMapping("/applications/{id}")
    @Transactional(readOnly = true)
    public Application getApplicationById(@PathVariable Long id) {
        return recruitmentComputing.computeAverageScoreOf(applicationRepository.requireById(id));
    }

    // ------------------------------------------------------------------ Interview

    private static Interview initializeInterview(Interview interview) {
        Hibernate.initialize(interview.getInterviewers());
        Hibernate.initialize(interview.getFeedbacks());
        return interview;
    }

    @GetMapping("/interviews")
    @Transactional(readOnly = true)
    public List<Interview> getInterviews(@RequestParam(required = false) Long applicationId) {
        List<Interview> interviews = applicationId != null
                ? interviewRepository.findByApplication(applicationRepository.requireById(applicationId))
                : interviewRepository.findAll();
        interviews.forEach(RecruitmentResourceRestController::initializeInterview);
        return interviews;
    }

    @GetMapping("/interviews/{id}")
    @Transactional(readOnly = true)
    public Interview getInterviewById(@PathVariable Long id) {
        return initializeInterview(interviewRepository.requireById(id));
    }

    // ------------------------------------------------------------------ Offer

    @GetMapping("/offers")
    public List<Offer> getOffers(@RequestParam(required = false) Long applicationId) {
        if (applicationId != null)
            return offerRepository.findByApplication(applicationRepository.requireById(applicationId))
                    .map(List::of).orElse(List.of());
        return offerRepository.findAll();
    }

    @GetMapping("/offers/{id}")
    public Offer getOfferById(@PathVariable Long id) {
        return offerRepository.requireById(id);
    }
}
