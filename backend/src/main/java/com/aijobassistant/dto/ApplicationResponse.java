package com.aijobassistant.dto;

import com.aijobassistant.enums.ApplicationStatus;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.UUID;

public record ApplicationResponse(
        UUID id,
        String companyName,
        String jobTitle,
        LocalDate applicationDate,
        ApplicationStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        String latestActivity) {
}
