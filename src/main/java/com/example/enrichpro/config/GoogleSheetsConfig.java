package com.example.enrichpro.config;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.json.JsonFactory;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.SheetsScopes;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.security.GeneralSecurityException;
import java.util.Collections;
import java.util.List;

@Configuration
@Slf4j
public class GoogleSheetsConfig {

    private static final String APPLICATION_NAME = "EnrichPro";
    private static final JsonFactory JSON_FACTORY = GsonFactory.getDefaultInstance();
    private static final String TOKENS_DIRECTORY_PATH = "tokens";
    private static final String CREDENTIALS_FILE_PATH = "client_secret.json";

    @Value("${google.sheets.client-secret:client_secret.json}")
    private String clientSecretFile;

    @Value("${google.sheets.tokens-path:tokens}")
    private String tokensPath;

    private static final List<String> SCOPES = Collections.singletonList(SheetsScopes.SPREADSHEETS);

    @Bean
    public Credential googleCredential() throws GeneralSecurityException, IOException {
        ensureTokensDirectory();

        Credential credential = getCredentials();
        log.info("Google Credential loaded and authenticated successfully");
        return credential;
    }

    @Bean
    public Sheets sheetsService(Credential credential) throws GeneralSecurityException, IOException {
        Sheets sheetsService = new Sheets.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                JSON_FACTORY,
                credential
        )
                .setApplicationName(APPLICATION_NAME)
                .build();

        log.info("Google Sheets API service initialized successfully");
        return sheetsService;
    }

    private Credential getCredentials() throws IOException, GeneralSecurityException {
        InputStream in = new ClassPathResource(CREDENTIALS_FILE_PATH).getInputStream();
        GoogleClientSecrets clientSecrets = GoogleClientSecrets.load(JSON_FACTORY, new InputStreamReader(in));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                GoogleNetHttpTransport.newTrustedTransport(),
                JSON_FACTORY,
                clientSecrets,
                SCOPES
        )
                .setDataStoreFactory(new FileDataStoreFactory(Paths.get(tokensPath).toFile()))
                .setAccessType("offline")
                .build();

        LocalServerReceiver receiver = new LocalServerReceiver.Builder()
                .setPort(8888)
                .build();

        AuthorizationCodeInstalledApp installedApp = new AuthorizationCodeInstalledApp(flow, receiver);
        Credential credential = installedApp.authorize("user");

        log.info("OAuth token stored at: {}", tokensPath);
        return credential;
    }

    private void ensureTokensDirectory() {
        try {
            Files.createDirectories(Paths.get(tokensPath));
            log.debug("Tokens directory ensured at: {}", tokensPath);
        } catch (IOException e) {
            log.warn("Error creating tokens directory", e);
        }
    }
}
