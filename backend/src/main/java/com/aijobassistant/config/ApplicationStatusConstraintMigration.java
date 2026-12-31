package com.aijobassistant.config;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.stream.Collectors;

@Component
public class ApplicationStatusConstraintMigration implements ApplicationRunner {

    private static final List<String> STATUSES = List.of(
            "CANDIDATURE_ENVOYEE",
            "CANDIDATURE_CONFIRMEE",
            "ENTRETIEN",
            "REFUS",
            "DEMANDE_INFORMATION",
            "AUTRE");

    private final JdbcTemplate jdbcTemplate;

    public ApplicationStatusConstraintMigration(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(ApplicationArguments args) {
        ensureStatusConstraint("applications", "applications_status_check", "status");
        ensureStatusConstraint("emails", "emails_email_type_check", "email_type");
    }

    private void ensureStatusConstraint(String tableName, String constraintName, String columnName) {
        List<String> definitions = jdbcTemplate.queryForList(
                "SELECT pg_get_constraintdef(oid) "
                        + "FROM pg_constraint "
                        + "WHERE conrelid = to_regclass(?) AND conname = ?",
                String.class,
                tableName,
                constraintName);

        if (!definitions.isEmpty() && definitions.getFirst().contains("CANDIDATURE_ENVOYEE")) {
            return;
        }

        String allowedValues = STATUSES.stream()
                .map(status -> "'" + status + "'")
                .collect(Collectors.joining(", "));
        jdbcTemplate.execute("ALTER TABLE " + tableName
                + " DROP CONSTRAINT IF EXISTS " + constraintName
                + ", ADD CONSTRAINT " + constraintName
                + " CHECK (" + columnName + " IN (" + allowedValues + "))");
    }
}
