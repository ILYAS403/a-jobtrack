package com.aijobassistant.service;

import com.aijobassistant.dto.ApplicationResponse;
import com.aijobassistant.entity.Email;
import com.aijobassistant.entity.JobApplication;
import com.aijobassistant.enums.EmailType;
import com.aijobassistant.repository.EmailRepository;
import com.aijobassistant.repository.JobApplicationRepository;
import com.aijobassistant.service.GmailApplicationEmailParser.ParsedApplicationEmail;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

@Service
public class GmailImportService {

    private static final LocalDate IMPORT_START_DATE = LocalDate.of(2026, 12, 1);
    private static final LocalDate IMPORT_END_DATE = LocalDate.of(2027, 1, 1);
    private static final int MAX_APPLICATION_EMAILS = 100;

    private final GmailMessageService gmailMessageService;
    private final GmailApplicationEmailParser emailParser;
    private final JobApplicationRepository applicationRepository;
    private final EmailRepository emailRepository;
    private final ApplicationService applicationService;

    public GmailImportService(
            GmailMessageService gmailMessageService,
            GmailApplicationEmailParser emailParser,
            JobApplicationRepository applicationRepository,
            EmailRepository emailRepository,
            ApplicationService applicationService) {
        this.gmailMessageService = gmailMessageService;
        this.emailParser = emailParser;
        this.applicationRepository = applicationRepository;
        this.emailRepository = emailRepository;
        this.applicationService = applicationService;
    }

    @Transactional
    public List<ApplicationResponse> importRecentApplications(String accessToken) {
        List<ParsedApplicationEmail> parsedEmails = findRecentApplicationEmails(accessToken);
        List<JobApplication> existingApplications = new ArrayList<>(applicationRepository.findAll());

        for (ParsedApplicationEmail parsedEmail : parsedEmails) {
            Email existingEmail = emailRepository.findByGmailMessageId(parsedEmail.message().messageId()).orElse(null);
            JobApplication application = saveApplication(parsedEmail, existingEmail, existingApplications);
            saveEmail(parsedEmail, application, existingEmail);
        }

        return applicationService.listApplications();
    }

    private List<ParsedApplicationEmail> findRecentApplicationEmails(String accessToken) {
        return gmailMessageService.recentApplicationMessages(accessToken).stream()
                .map(emailParser::parse)
                .flatMap(java.util.Optional::stream)
                .filter(this::isWithinImportPeriod)
                .sorted(Comparator.comparing((ParsedApplicationEmail email) -> email.message().receivedAt()).reversed())
                .limit(MAX_APPLICATION_EMAILS)
                .sorted(Comparator.comparing(email -> email.message().receivedAt()))
                .toList();
    }

    private boolean isWithinImportPeriod(ParsedApplicationEmail email) {
        LocalDate applicationDate = email.applicationDate();
        return !applicationDate.isBefore(IMPORT_START_DATE) && applicationDate.isBefore(IMPORT_END_DATE);
    }

    private JobApplication saveApplication(
            ParsedApplicationEmail parsedEmail,
            Email existingEmail,
            List<JobApplication> existingApplications) {
        JobApplication application = findExistingApplication(parsedEmail, existingEmail, existingApplications);
        if (application == null) {
            application = createApplication(parsedEmail);
            existingApplications.add(application);
            return application;
        }

        updateApplication(application, parsedEmail);
        return applicationRepository.save(application);
    }

    private JobApplication findExistingApplication(
            ParsedApplicationEmail parsedEmail,
            Email existingEmail,
            List<JobApplication> existingApplications) {
        if (existingEmail != null && existingEmail.getApplication() != null) {
            return existingEmail.getApplication();
        }

        String companyName = normalize(parsedEmail.companyName());
        String jobTitle = normalize(parsedEmail.jobTitle());
        return existingApplications.stream()
                .filter(application -> normalize(application.getCompanyName()).equals(companyName))
                .filter(application -> normalize(application.getJobTitle()).equals(jobTitle))
                .findFirst()
                .orElse(null);
    }

    private JobApplication createApplication(ParsedApplicationEmail parsedEmail) {
        JobApplication application = new JobApplication();
        application.setCompanyName(parsedEmail.companyName());
        application.setJobTitle(parsedEmail.jobTitle());
        application.setApplicationDate(parsedEmail.applicationDate());
        application.setStatus(parsedEmail.status());
        return applicationRepository.save(application);
    }

    private void updateApplication(JobApplication application, ParsedApplicationEmail parsedEmail) {
        application.setCompanyName(parsedEmail.companyName());
        if (parsedEmail.jobTitle() != null) {
            application.setJobTitle(parsedEmail.jobTitle());
        }
        if (application.getApplicationDate() == null
                || parsedEmail.applicationDate().isBefore(application.getApplicationDate())) {
            application.setApplicationDate(parsedEmail.applicationDate());
        }
        application.setStatus(parsedEmail.status());
    }

    private void saveEmail(ParsedApplicationEmail parsedEmail, JobApplication application, Email existingEmail) {
        String messageId = parsedEmail.message().messageId();
        Email email = existingEmail == null ? new Email() : existingEmail;

        email.setGmailMessageId(messageId);
        email.setSubject(parsedEmail.message().subject());
        email.setSender(parsedEmail.message().from());
        email.setReceivedAt(parsedEmail.message().receivedAt());
        email.setEmailType(EmailType.valueOf(parsedEmail.status().name()));
        email.setExtractedContent(parsedEmail.message().body());
        email.setProcessed(true);
        email.setApplication(application);
        emailRepository.save(email);
    }

    private String normalize(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("\\s+", " ")
                .trim();
    }
}
