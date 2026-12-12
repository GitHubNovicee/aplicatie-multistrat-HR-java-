package org.hr.rest;

import org.hr.domain.common.HrAuditView;
import org.hr.domain.notification.Notification;
import org.hr.domain.organization.Role;
import org.hr.domain.organization.UserAccount;
import org.hr.infrastructure.INotificationEntityRepository;
import org.hr.infrastructure.IUserAccountEntityRepository;
import org.hr.rest.dto.RestResponses.CountResponse;
import org.hr.services.IHrAuditingService;
import org.hr.services.INotificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** Spring RESTful Resource Controller pentru conturi, notificari si jurnalul de audit. */
@RestController
@RequestMapping("/api")
public class AuditAndNotificationRestController {
    @Autowired
    private IUserAccountEntityRepository accountRepository;

    @Autowired
    private INotificationEntityRepository notificationRepository;

    @Autowired
    private INotificationService notificationService;

    @Autowired
    private IHrAuditingService auditingService;

    @GetMapping("/accounts")
    public List<UserAccount> getAccounts(@RequestParam(required = false) String username,
                                         @RequestParam(required = false) Role role) {
        if (username != null && !username.isBlank())
            return accountRepository.findByUsername(username).map(List::of).orElse(List.of());
        if (role != null)
            return accountRepository.findEnabledByRole(role);
        return accountRepository.findAll();
    }

    @GetMapping("/accounts/{id}")
    public UserAccount getAccountById(@PathVariable Long id) {
        return accountRepository.requireById(id);
    }

    @GetMapping("/notifications")
    public List<Notification> getNotifications(@RequestParam(required = false) Long employeeId) {
        if (employeeId != null)
            return notificationService.getNotificationsOf(employeeId);
        return notificationRepository.findAll();
    }

    @PostMapping("/notifications/{id}/read")
    public Notification markNotificationAsRead(@PathVariable Long id) {
        return notificationService.markAsRead(id);
    }

    @PostMapping("/notifications/generate-deadlines")
    public CountResponse generateDeadlines(@RequestParam(defaultValue = "7") int daysAhead) {
        return new CountResponse(notificationService.generateDeadlineNotifications(daysAhead));
    }

    @GetMapping("/audit")
    public List<HrAuditView> getAuditTrail(@RequestParam(required = false) String entityType,
                                           @RequestParam(required = false) Long entityId) {
        if (entityType != null && !entityType.isBlank() && entityId != null)
            return auditingService.getAuditTrailOf(entityType, entityId);
        return auditingService.getAuditTrail();
    }
}
