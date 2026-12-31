package com.aijobassistant.controller;

import com.aijobassistant.dto.ApplicationResponse;
import com.aijobassistant.service.GmailImportService;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClient;
import org.springframework.security.oauth2.client.annotation.RegisteredOAuth2AuthorizedClient;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/gmail")
public class GmailController {

    private final GmailImportService gmailImportService;

    public GmailController(GmailImportService gmailImportService) {
        this.gmailImportService = gmailImportService;
    }

    @PostMapping("/applications/import")
    public List<ApplicationResponse> importApplications(
            @RegisteredOAuth2AuthorizedClient("google") OAuth2AuthorizedClient authorizedClient) {
        return gmailImportService.importRecentApplications(authorizedClient.getAccessToken().getTokenValue());
    }
}
