package com.aijobassistant.repository;

import com.aijobassistant.entity.Email;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;
import java.util.UUID;

public interface EmailRepository extends JpaRepository<Email, UUID> {

    Optional<Email> findByGmailMessageId(String gmailMessageId);

}
