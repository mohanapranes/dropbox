package com.example.dropbox.controller;

import com.example.dropbox.service.DropboxService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api")
public class DropboxController {

    private final DropboxService dropboxService;

    public DropboxController(DropboxService dropboxService) {
        this.dropboxService = dropboxService;
    }

    @GetMapping("/auth-url")
    public ResponseEntity<Map<String, String>> getAuthUrl() {
        String authUrl = dropboxService.getAuthorizationUrl();
        return ResponseEntity.ok(Map.of("auth_url", authUrl));
    }

    @PostMapping("/authenticate")
    public ResponseEntity<Map<String, String>> authenticate(@RequestParam("code") String code) {
        try {
            dropboxService.exchangeCodeForToken(code);
            return ResponseEntity.ok(Map.of("status", "success", "message", "Authentication successful"));
        } catch (Exception e) {
            return ResponseEntity.badRequest()
                    .body(Map.of("status", "error", "message", "Authentication failed: " + e.getMessage()));
        }
    }

    @GetMapping("/team-info")
    public ResponseEntity<Map<String, Object>> getTeamInfo() {
        try {
            if (!dropboxService.isAuthenticated()) {
                return ResponseEntity.badRequest()
                        .body(Map.of("error", "Not authenticated. Please call /api/auth-url first to get authorization URL, then /api/authenticate with the code"));
            }

            Map<String, Object> teamInfo = dropboxService.fetchTeamInfo();
            return ResponseEntity.ok(teamInfo);
        } catch (Exception e) {
            return ResponseEntity.internalServerError()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, String>> health() {
        return ResponseEntity.ok(Map.of("status", "running", "service", "Dropbox Team API"));
    }
}