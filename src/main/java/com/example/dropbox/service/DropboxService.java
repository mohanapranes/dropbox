package com.example.dropbox.service;

import com.example.dropbox.config.AppConfig;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestTemplate;

import java.util.Base64;
import java.util.Map;

@Slf4j
@Service
public class DropboxService {

    private final RestTemplate restTemplate = new RestTemplate();
    private String accessToken;
    private String refreshToken;

    private AppConfig appConfig;

    public DropboxService(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    private static final String AUTH_URL = "https://www.dropbox.com/oauth2/authorize";
    private static final String TOKEN_URL = "https://api.dropboxapi.com/oauth2/token";
    private static final String TEAM_INFO_URL = "https://api.dropboxapi.com/2/team/get_info";

    /**
     * Get the authorization URL for user consent
     */
    public String getAuthorizationUrl() {
        log.debug("Generating authorization URL");
        String authUrl = AUTH_URL +
                "?client_id=" + appConfig.getClientId() +
                "&response_type=code" +
                "&redirect_uri=" + appConfig.getRedirectUri() +
                "&token_access_type=offline" +
                "&scope=team_info.read members.read";
        log.debug("Authorization URL generated: {}", authUrl);
        return authUrl;
    }

    /**
     * Exchange authorization code for access token
     */
    public void exchangeCodeForToken(String code) {
        log.info("Starting token exchange for authorization code");
        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            String auth = appConfig.getClientId() + ":" + appConfig.getClientSecret();
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
            headers.set("Authorization", "Basic " + encodedAuth);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("code", code);
            body.add("grant_type", "authorization_code");
            body.add("redirect_uri", appConfig.getRedirectUri());

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

            log.debug("Sending token exchange request to: {}", TOKEN_URL);
            ResponseEntity<Map> response = restTemplate.exchange(
                    TOKEN_URL, HttpMethod.POST, request, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> tokenResponse = response.getBody();
                accessToken = (String) tokenResponse.get("access_token");
                refreshToken = (String) tokenResponse.get("refresh_token");

                log.info("Successfully obtained access token");
                log.debug("Access Token prefix: {}...", accessToken.substring(0, Math.min(10, accessToken.length())));
                log.debug("Refresh Token available: {}", refreshToken != null);
            } else {
                log.error("Token exchange failed with status: {}", response.getStatusCode());
                throw new RuntimeException("Token exchange failed: " + response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("Failed to exchange code for token", e);
            throw new RuntimeException("Failed to exchange code for token: " + e.getMessage(), e);
        }
    }

    /**
     * Refresh access token using refresh token
     */
    private void refreshAccessToken() {
        log.info("Starting access token refresh");
        if (refreshToken == null) {
            log.error("No refresh token available for token refresh");
            throw new RuntimeException("No refresh token available");
        }

        try {
            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_FORM_URLENCODED);

            String auth = appConfig.getClientId() + ":" + appConfig.getClientSecret();
            String encodedAuth = Base64.getEncoder().encodeToString(auth.getBytes());
            headers.set("Authorization", "Basic " + encodedAuth);

            MultiValueMap<String, String> body = new LinkedMultiValueMap<>();
            body.add("grant_type", "refresh_token");
            body.add("refresh_token", refreshToken);

            HttpEntity<MultiValueMap<String, String>> request = new HttpEntity<>(body, headers);

            log.debug("Sending token refresh request to: {}", TOKEN_URL);
            ResponseEntity<Map> response = restTemplate.exchange(
                    TOKEN_URL, HttpMethod.POST, request, Map.class);

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> tokenResponse = response.getBody();
                accessToken = (String) tokenResponse.get("access_token");
                log.info("Access token refreshed successfully");
            } else {
                log.error("Token refresh failed with status: {}", response.getStatusCode());
                throw new RuntimeException("Token refresh failed: " + response.getStatusCode());
            }
        } catch (Exception e) {
            log.error("Failed to refresh token", e);
            throw new RuntimeException("Failed to refresh token: " + e.getMessage(), e);
        }
    }

    /**
     * Check if user is authenticated
     */
    public boolean isAuthenticated() {
        boolean authenticated = accessToken != null;
        log.debug("Authentication status: {}", authenticated);
        return authenticated;
    }

    public Map<String, Object> fetchTeamInfo() {
        log.info("Starting fetchTeamInfo()");
        validateAccessToken();

        try {
            log.debug("Attempting team info request with null body");
            return attemptTeamInfoRequest();
        } catch (HttpClientErrorException e) {
            log.warn("HTTP error occurred, handling error response");
            return handleHttpError(e);
        } catch (Exception e) {
            log.error("Unexpected exception in fetchTeamInfo: {}", e.getClass().getSimpleName(), e);
            throw new RuntimeException("Team info API call failed: " + e.getMessage(), e);
        }
    }

    private void validateAccessToken() {
        log.debug("Validating access token");
        if (accessToken == null) {
            log.error("No access token available");
            throw new RuntimeException("No access token available");
        }
        log.debug("Access token validation passed - token prefix: {}...",
                accessToken.substring(0, Math.min(10, accessToken.length())));
    }

    private Map<String, Object> attemptTeamInfoRequest() {
        log.debug("Creating team info request");
        HttpEntity<String> request = createTeamInfoRequest();

        log.info("Sending request to Dropbox API - URL: {}, Method: POST", TEAM_INFO_URL);

        ResponseEntity<Map> response = restTemplate.exchange(TEAM_INFO_URL, HttpMethod.POST, request, Map.class);

        log.debug("Received response from Dropbox API - status: {}", response.getStatusCode());

        return validateAndExtractResponse(response);
    }

    private HttpEntity<String> createTeamInfoRequest() {
        log.debug("Creating HTTP headers");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.setBearerAuth(accessToken);

        log.debug("Headers created - Content-Type: {}, Authorization: Bearer {}...",
                headers.getContentType(),
                accessToken.substring(0, Math.min(10, accessToken.length())));

        // The API expects null, so send "null" as the JSON string
        String requestBody = "null";
        log.debug("Request body: {}", requestBody);

        HttpEntity<String> request = new HttpEntity<>(requestBody, headers);
        log.debug("HTTP request entity created successfully");

        return request;
    }

    private Map<String, Object> validateAndExtractResponse(ResponseEntity<Map> response) {
        log.debug("Validating API response");
        log.debug("Status code: {}, Has response body: {}", response.getStatusCode(), response.getBody() != null);

        if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
            log.debug("Response validation successful - response body keys: {}", response.getBody().keySet());
            log.info("fetchTeamInfo() completed successfully");
            return response.getBody();
        }

        log.error("Response validation failed - Status: {}, Body: {}", response.getStatusCode(), response.getBody());
        throw new RuntimeException("Failed to fetch team info with status: " + response.getStatusCode());
    }

    private Map<String, Object> handleHttpError(HttpClientErrorException e) {
        log.warn("Handling HTTP Error - status: {}, response: {}, class: {}",
                e.getStatusCode(), e.getResponseBodyAsString(), e.getClass().getSimpleName());

        if (isNullBodyExpectedError(e)) {
            log.info("Detected 'expected null' error - attempting retry without content-type");
            return retryWithoutContentType();
        }

        log.error("Non-recoverable error type - throwing exception");
        throw new RuntimeException("Team info API call failed: " + e.getStatusCode() + " - " + e.getResponseBodyAsString(), e);
    }

    private boolean isNullBodyExpectedError(HttpClientErrorException e) {
        boolean isNullError = e.getResponseBodyAsString().contains("expected null, got value");
        log.debug("Checking if 'expected null' error: {}", isNullError);
        return isNullError;
    }

    private Map<String, Object> retryWithoutContentType() {
        log.info("Starting retry attempt without content-type");
        try {
            log.debug("Creating request without content-type header");
            HttpEntity<Void> request = createRequestWithoutContentType();

            log.debug("Sending retry request to Dropbox API");
            ResponseEntity<Map> response = restTemplate.exchange(TEAM_INFO_URL, HttpMethod.POST, request, Map.class);

            log.debug("Received retry response - status: {}", response.getStatusCode());

            Map<String, Object> result = validateAndExtractResponse(response);
            log.info("Retry attempt successful");
            return result;

        } catch (Exception ex) {
            log.error("Retry attempt failed - exception: {}, message: {}", ex.getClass().getSimpleName(), ex.getMessage(), ex);
            throw new RuntimeException("Retry attempt failed: " + ex.getMessage(), ex);
        }
    }

    private HttpEntity<Void> createRequestWithoutContentType() {
        log.debug("Creating headers for request without content-type");
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(accessToken);
        // Don't set Content-Type at all

        log.debug("Headers for retry request - Authorization: Bearer {}..., Content-Type: (not set)",
                accessToken.substring(0, Math.min(10, accessToken.length())));

        HttpEntity<Void> request = new HttpEntity<>(headers);
        log.debug("Request without content-type created successfully");

        return request;
    }
}