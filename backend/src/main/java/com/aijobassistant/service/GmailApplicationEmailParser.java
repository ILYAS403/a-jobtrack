package com.aijobassistant.service;

import com.aijobassistant.dto.GmailMessageData;
import com.aijobassistant.enums.ApplicationStatus;
import org.springframework.stereotype.Service;

import java.text.Normalizer;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class GmailApplicationEmailParser {

    private static final Pattern EMAIL_ADDRESS = Pattern.compile("<([^>]+@[^>]+)>|([\\w.+%-]+@[\\w.-]+\\.[A-Za-z]{2,})");
    private static final Pattern COMPANY_IN_SUBJECT = Pattern.compile("(?i)\\b(?:chez|at)\\s+([\\p{L}0-9][\\p{L}0-9&.' -]{1,60})");
    private static final Pattern COMPANY_IN_BODY = Pattern.compile("(?imu)^.*\\b(?:candidature|application)\\b.*?\\b(?:envoyee|envoyÃ©e|sent|transmise)\\b.*?\\b(?:a|Ã |to|chez|at)\\s+([^\\r\\n]+)$");
    private static final Pattern JOB_TITLE = Pattern.compile("(?i)(?:\\b(?:poste|position|job|role)\\s*(?:de|for|as|:)?\\s*|\\bapplication\\s+for\\s+|\\b(?:candidature|application)\\s+(?:au|for)\\s+poste\\s+(?:de|for)\\s*)([\\p{L}0-9][\\p{L}0-9 &/().,'+-]{1,90}?)(?=\\s+(?:chez|at)\\b|[|;.]|$)");
    private static final Pattern CANDIDATE_MESSAGE = Pattern.compile(
            "(?i)\\b(candidature|thank you for applying|applied for|application received|application for|your application)\\b"
                    + "|\\b(?:invitation|convocation|proposition|planification|confirmation|organiser|proposer|planifier|confirmer|fixer|convier|inviter)\\b.{0,80}\\b(?:entretien|interview)\\b"
                    + "|\\b(?:entretien|interview)\\b.{0,80}\\b(?:candidature|poste|recrutement|embauche|recruteur|job|application)\\b");
    private static final Pattern DATE_IN_BODY = Pattern.compile("(?i)\\b(?:candidature\\s+)?(?:envoyee|transmise|sent|applied)\\s+(?:le|on)?\\s*(\\d{1,2})\\s+([a-z]+)\\s+(\\d{4})\\b");

    public Optional<ParsedApplicationEmail> parse(GmailMessageData message) {
        String text = searchableText(message);
        if (!CANDIDATE_MESSAGE.matcher(text).find()) {
            return Optional.empty();
        }

        String companyName = detectCompany(message.from(), message.subject(), message.body());
        if (companyName == null) {
            return Optional.empty();
        }

        LocalDate applicationDate = detectApplicationDate(message.body());
        if (applicationDate == null) {
            applicationDate = message.receivedAt().toLocalDate();
        }

        return Optional.of(new ParsedApplicationEmail(
                message,
                detectStatus(text),
                companyName,
                detectJobTitle(message.subject(), message.body()),
                applicationDate));
    }

    private String searchableText(GmailMessageData message) {
        return message.subject() + " " + message.body();
    }

    private ApplicationStatus detectStatus(String text) {
        String value = normalize(text);
        if (containsAny(value,
                "refus",
                "not selected",
                "not moving forward",
                "regret to inform",
                "unfortunately",
                "suite favorable",
                "regret de vous informer",
                "regret de vous annoncer",
                "profil ne repond pas aux qualifications",
                "pas ete retenue",
                "pas ete retenu",
                "pas retenue",
                "pas retenu")) {
            return ApplicationStatus.REFUS;
        }
        if (containsAny(value, "entretien", "interview", "schedule a call", "invite you to meet")) {
            return ApplicationStatus.ENTRETIEN;
        }
        if (containsAny(value, "informations complementaires", "additional information", "provide more information", "complete your application")) {
            return ApplicationStatus.DEMANDE_INFORMATION;
        }
        if (containsAny(value, "candidature a ete envoyee", "candidature envoyee", "application was sent", "application sent", "application submitted", "submitted your application", "your application has been submitted")) {
            return ApplicationStatus.CANDIDATURE_ENVOYEE;
        }
        if (containsAny(value, "candidature recue", "we received your application", "your application has been received", "application received", "thank you for applying")) {
            return ApplicationStatus.CANDIDATURE_CONFIRMEE;
        }
        return ApplicationStatus.CANDIDATURE_ENVOYEE;
    }

    private String detectCompany(String from, String subject, String body) {
        String companyFromLinkedInLayout = detectCompanyFromLinkedInLayout(body);
        if (companyFromLinkedInLayout != null) {
            return companyFromLinkedInLayout;
        }

        Matcher bodyMatcher = COMPANY_IN_BODY.matcher(body);
        if (bodyMatcher.find()) {
            String companyFromBody = cleanCompany(bodyMatcher.group(1).split("[Â·|]")[0]);
            if (companyFromBody != null) {
                return companyFromBody;
            }
        }

        Matcher subjectMatcher = COMPANY_IN_SUBJECT.matcher(subject);
        if (subjectMatcher.find()) {
            return cleanCompany(subjectMatcher.group(1));
        }

        String displayName = from;
        Matcher addressMatcher = EMAIL_ADDRESS.matcher(from);
        String emailAddress = null;
        if (addressMatcher.find()) {
            emailAddress = addressMatcher.group(1) != null ? addressMatcher.group(1) : addressMatcher.group(2);
            int angle = displayName.indexOf('<');
            displayName = angle >= 0 ? displayName.substring(0, angle) : "";
        }

        String cleanedDisplay = cleanCompany(displayName);
        if (cleanedDisplay != null && !isGenericSender(cleanedDisplay)) {
            return cleanedDisplay;
        }
        if (emailAddress == null) {
            return null;
        }

        String domain = emailAddress.substring(emailAddress.indexOf('@') + 1).toLowerCase(Locale.ROOT);
        if (List.of("gmail.com", "googlemail.com", "outlook.com", "hotmail.com", "yahoo.com", "icloud.com").contains(domain)) {
            return null;
        }
        String[] parts = domain.split("\\.");
        if (parts.length < 2) {
            return null;
        }
        String companyPart = parts.length >= 3 && List.of("co", "com", "org", "net").contains(parts[parts.length - 2])
                ? parts[parts.length - 3]
                : parts[parts.length - 2];
        return cleanCompany(companyPart.replace('-', ' '));
    }

    private String detectCompanyFromLinkedInLayout(String body) {
        String[] lines = body.split("\\R");
        for (int index = 0; index < lines.length; index++) {
            String heading = normalize(lines[index]);
            if (!heading.contains("candidature") || !(heading.contains("envoyee") || heading.contains("transmise"))) {
                continue;
            }

            int nonEmptyLine = 0;
            for (int next = index + 1; next < lines.length; next++) {
                String candidate = lines[next].trim();
                if (candidate.isBlank()) {
                    continue;
                }
                if (++nonEmptyLine == 2) {
                    String company = candidate.split("[Â·|]")[0].replaceAll("\\s*\\([^)]*\\)\\s*$", "");
                    return cleanCompany(company);
                }
            }
        }
        return null;
    }

    private String detectJobTitle(String subject, String body) {
        Matcher subjectMatcher = JOB_TITLE.matcher(subject);
        if (subjectMatcher.find()) {
            return trimValue(subjectMatcher.group(1));
        }

        String[] lines = body.split("\\R");
        for (int index = 0; index < lines.length; index++) {
            String line = lines[index].trim();
            String normalizedLine = normalize(line);
            if (normalizedLine.contains("candidature")
                    && (normalizedLine.contains("envoyee") || normalizedLine.contains("transmise") || normalizedLine.contains("sent"))) {
                for (int next = index + 1; next < lines.length; next++) {
                    String candidate = lines[next].trim();
                    if (!candidate.isBlank()) {
                        if (!candidate.contains("Â·") && candidate.length() <= 100) {
                            return trimValue(candidate);
                        }
                        break;
                    }
                }
            }

            Matcher bodyMatcher = JOB_TITLE.matcher(line);
            if (bodyMatcher.find()) {
                return trimValue(bodyMatcher.group(1));
            }
        }
        return null;
    }

    private LocalDate detectApplicationDate(String body) {
        Matcher matcher = DATE_IN_BODY.matcher(normalizeLines(body));
        if (!matcher.find()) {
            return null;
        }

        int day = Integer.parseInt(matcher.group(1));
        int year = Integer.parseInt(matcher.group(3));
        int month = monthNumber(matcher.group(2));
        if (month == 0) {
            return null;
        }
        try {
            return LocalDate.of(year, month, day);
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private int monthNumber(String monthName) {
        return switch (normalize(monthName)) {
            case "janvier", "january" -> 1;
            case "fevrier", "february" -> 2;
            case "mars", "march" -> 3;
            case "avril", "april" -> 4;
            case "mai", "may" -> 5;
            case "juin", "june" -> 6;
            case "juillet", "july" -> 7;
            case "aout", "august" -> 8;
            case "septembre", "september" -> 9;
            case "octobre", "october" -> 10;
            case "novembre", "november" -> 11;
            case "decembre", "december" -> 12;
            default -> 0;
        };
    }

    private String cleanCompany(String raw) {
        String value = trimValue(raw);
        if (value == null) {
            return null;
        }
        value = value.replaceAll("(?i)\\b(recruiting|recruitment|careers?|talent acquisition|human resources|hr team|hiring team|noreply)\\b", " ")
                .replaceAll("\\s+", " ").trim();
        return value.isBlank() ? null : value;
    }

    private String trimValue(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.replaceAll("^[\\s\\\"']+|[\\s\\\"']+$", "").trim();
        return trimmed.isBlank() ? null : trimmed;
    }

    private boolean isGenericSender(String value) {
        return containsAny(normalize(value), "recruiting", "recruitment", "careers", "talent", "human resources", "hr", "noreply");
    }

    private boolean containsAny(String value, String... words) {
        for (String word : words) {
            if (value.contains(normalize(word))) {
                return true;
            }
        }
        return false;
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

    private String normalizeLines(String value) {
        if (value == null) {
            return "";
        }
        return Normalizer.normalize(value, Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "")
                .toLowerCase(Locale.ROOT)
                .replaceAll("[ \\t]+", " ")
                .replaceAll(" *\\R *", "\n")
                .trim();
    }

    public record ParsedApplicationEmail(
            GmailMessageData message,
            ApplicationStatus status,
            String companyName,
            String jobTitle,
            LocalDate applicationDate) {
    }
}
