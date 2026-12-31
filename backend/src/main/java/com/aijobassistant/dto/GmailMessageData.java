package com.aijobassistant.dto;

import java.time.LocalDateTime;

public record GmailMessageData(
        String messageId,
        String from,
        String subject,
        LocalDateTime receivedAt,
        String body) {
}
