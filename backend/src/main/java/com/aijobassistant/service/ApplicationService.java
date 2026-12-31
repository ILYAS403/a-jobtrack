package com.aijobassistant.service;

import com.aijobassistant.dto.ApplicationResponse;
import com.aijobassistant.entity.Email;
import com.aijobassistant.entity.JobApplication;
import com.aijobassistant.enums.ApplicationStatus;
import com.aijobassistant.enums.EmailType;
import com.aijobassistant.repository.JobApplicationRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class ApplicationService {

    private final JobApplicationRepository repository;

    public ApplicationService(JobApplicationRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<ApplicationResponse> listApplications() {
        return repository.findAll().stream()
                .sorted(Comparator.comparing(JobApplication::getApplicationDate,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .map(application -> new ApplicationResponse(
                        application.getId(),
                        application.getCompanyName(),
                        application.getJobTitle(),
                        application.getApplicationDate(),
                        application.getStatus(),
                        application.getCreatedAt(),
                        application.getUpdatedAt(),
                        latestActivity(application)))
                .toList();
    }

    private String latestActivity(JobApplication application) {
        return application.getEmails().stream()
                .max(Comparator.comparing(Email::getReceivedAt,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(email -> activityLabel(email.getEmailType()))
                .orElseGet(() -> switch (application.getStatus()) {
                    case CANDIDATURE_ENVOYEE -> "Candidature envoyée";
                    case CANDIDATURE_CONFIRMEE -> "Candidature reçue";
                    case ENTRETIEN -> "Entretien proposé";
                    case REFUS -> "Réponse négative";
                    case DEMANDE_INFORMATION -> "Informations demandées";
                    case AUTRE -> "En attente";
                });
    }

    private String activityLabel(EmailType type) {
        if (type == null) return "Email reçu";
        return switch (type) {
            case CANDIDATURE_ENVOYEE -> "Candidature envoyée";
            case CANDIDATURE_CONFIRMEE -> "Candidature reçue";
            case ENTRETIEN -> "Entretien proposé";
            case REFUS -> "Réponse négative";
            case DEMANDE_INFORMATION -> "Informations demandées";
            case AUTRE -> "Email reçu";
        };
    }
}
