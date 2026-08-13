package com.example.enrichpro.service;

import com.example.enrichpro.dto.EnrichmentRequest;
import com.example.enrichpro.Entity.EnrichmentLog;
import com.example.enrichpro.Repo.EnrichmentLogRepo;
import com.google.api.services.sheets.v4.Sheets;
import com.google.api.services.sheets.v4.model.AppendValuesResponse;
import com.google.api.services.sheets.v4.model.ValueRange;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class GoogleSheetsService {

    private final Sheets sheetsService;

    @Value("${google.sheets.spreadsheet-id}")
    private String spreadsheetId;

    @Value("${google.sheets.sheet-range:Sheet1!A:G}")
    private String sheetRange;

    public void appendTestRow() {

        try {

            List<List<Object>> testData =
                    createTestRowData();

            appendRowsToSheet(testData);

            log.info(
                    "Test row appended successfully"
            );

        } catch (IOException e) {

            log.error(
                    "Error appending test row to Google Sheet",
                    e
            );

            throw new RuntimeException(
                    "Failed to append test row to Google Sheet",
                    e
            );
        }
    }

    public void appendEnrichmentRow(
            EnrichmentRequest request
    ) {

        try {

            String linkedinUrl =
                    request.getLinkedinUrl();

            log.info(
                    "Incoming LinkedIn URL: {}",
                    linkedinUrl
            );

            List<List<Object>> enrichmentData =
                    createEnrichmentRowData(request);

            log.info(
                    "Appending row to Google Sheets"
            );

            appendRowsToSheet(enrichmentData);

            log.info(
                    "Google Sheets row append successful for LinkedIn URL: {}",
                    linkedinUrl
            );

        } catch (IOException e) {

            log.error(
                    "Error appending enrichment row to Google Sheet for LinkedIn URL: {}",
                    request.getLinkedinUrl(),
                    e
            );

            throw new RuntimeException(
                    "Failed to append enrichment row to Google Sheet",
                    e
            );

        } catch (Exception e) {

            log.error(
                    "Unexpected error appending enrichment row to Google Sheet for LinkedIn URL: {}",
                    request.getLinkedinUrl(),
                    e
            );

            throw new RuntimeException(
                    "Failed to append enrichment row to Google Sheet",
                    e
            );
        }
    }

    private List<List<Object>> createTestRowData() {

        List<List<Object>> values =
                new ArrayList<>();

        List<Object> testRow =
                Arrays.asList(
                        "test-linkedin",
                        "John Doe",
                        "OpenAI",
                        "john@test.com",
                        "9999999999",
                        "SUCCESS"
                );

        values.add(testRow);

        log.debug(
                "Created test row data: {}",
                testRow
        );

        return values;
    }

    private List<List<Object>> createEnrichmentRowData(
            EnrichmentRequest request
    ) {

        List<List<Object>> values =
                new ArrayList<>();

        String linkedinUrl =
                request.getLinkedinUrl();

        log.debug(
                "Building enrichment row with LinkedIn URL: {}",
                linkedinUrl
        );

        /*
            Dynamic values from request DTO
         */

        String fullName =
                request.getFullName() != null
                        ? request.getFullName()
                        : "N/A";

        String company =
                request.getCompany() != null
                        ? request.getCompany()
                        : "N/A";

        String email =
                request.getEmail() != null
                        ? request.getEmail()
                        : "N/A";

        String phone =
                request.getPhone() != null
                        ? request.getPhone()
                        : "N/A";

        String status =
                request.getStatus() != null
                        ? request.getStatus()
                        : "SUCCESS";

        List<Object> enrichmentRow =
                Arrays.asList(
                        linkedinUrl,
                        fullName,
                        company,
                        email,
                        phone,
                        status
                );

        values.add(enrichmentRow);

        log.debug(
                "Dynamic enrichment row built successfully: {}",
                enrichmentRow
        );

        return values;
    }

    public void appendRow(
            String linkedinUrl,
            String name,
            String company,
            String email,
            String phone,
            String status
    ) {

        try {

            List<List<Object>> values =
                    new ArrayList<>();

            values.add(
                    Arrays.asList(
                            linkedinUrl,
                            name,
                            company,
                            email,
                            phone,
                            status
                    )
            );

            appendRowsToSheet(values);

            log.info(
                    "Row appended successfully for LinkedIn URL: {}",
                    linkedinUrl
            );

        } catch (IOException e) {

            log.error(
                    "Error appending row to Google Sheet for LinkedIn URL: {}",
                    linkedinUrl,
                    e
            );

            throw new RuntimeException(
                    "Failed to append row to Google Sheet",
                    e
            );
        }
    }

    private void appendRowsToSheet(
            List<List<Object>> values
    ) throws IOException {

        log.debug(
                "Preparing to append {} rows to spreadsheet ID: {}",
                values.size(),
                spreadsheetId
        );

        log.debug(
                "Target sheet range: {}",
                sheetRange
        );

        ValueRange body =
                new ValueRange()
                        .setValues(values);

        log.debug(
                "Executing Google Sheets append API call"
        );

        AppendValuesResponse result =
                sheetsService.spreadsheets()
                        .values()
                        .append(
                                spreadsheetId,
                                sheetRange,
                                body
                        )
                        .setValueInputOption("USER_ENTERED")
                        .execute();

        log.info(
                "Successfully appended {} rows to sheet. Updates: {}",
                values.size(),
                result.getUpdates()
        );
    }

    public List<List<Object>> readRows(
            String range
    ) {

        try {

            ValueRange response =
                    sheetsService.spreadsheets()
                            .values()
                            .get(
                                    spreadsheetId,
                                    range
                            )
                            .execute();

            List<List<Object>> values =
                    response.getValues();

            if (values == null || values.isEmpty()) {

                log.warn(
                        "No data found in range: {}",
                        range
                );

                return new ArrayList<>();
            }

            log.info(
                    "Read {} rows from Google Sheet",
                    values.size()
            );

            return values;

        } catch (IOException e) {

            log.error(
                    "Error reading rows from Google Sheet",
                    e
            );

            throw new RuntimeException(
                    "Failed to read rows from Google Sheet",
                    e
            );
        }
    }

    public void updateCell(
            String cellRange,
            Object value
    ) {

        try {

            List<List<Object>> values =
                    new ArrayList<>();

            values.add(
                    Arrays.asList(value)
            );

            ValueRange body =
                    new ValueRange()
                            .setValues(values);

            sheetsService.spreadsheets()
                    .values()
                    .update(
                            spreadsheetId,
                            cellRange,
                            body
                    )
                    .setValueInputOption("USER_ENTERED")
                    .execute();

            log.info(
                    "Cell updated successfully at range: {}",
                    cellRange
            );

        } catch (IOException e) {

            log.error(
                    "Error updating cell in Google Sheet at range: {}",
                    cellRange,
                    e
            );

            throw new RuntimeException(
                    "Failed to update cell in Google Sheet",
                    e
            );
        }
    }

    public void saveEnrichmentToDatabase(
            EnrichmentRequest request,
            EnrichmentLogRepo enrichmentLogRepo
    ) {

        try {

            log.info(
                    "Building EnrichmentLog entity from request"
            );

            /*
             * Convert String status to enum
             */
            String statusString = request.getStatus() != null
                    ? request.getStatus()
                    : "UNKNOWN";

            com.example.enrichpro.Entity.EnrichmentStatus enrichmentStatus;

            try {

                enrichmentStatus = com.example.enrichpro.Entity.EnrichmentStatus.valueOf(
                        statusString.toUpperCase()
                );

            } catch (IllegalArgumentException e) {

                log.warn(
                        "Invalid status: {}, defaulting to FAILED",
                        statusString
                );

                enrichmentStatus = com.example.enrichpro.Entity.EnrichmentStatus.FAILED;
            }

            /*
             * Create EnrichmentLog entity
             * with enriched data
             */
            EnrichmentLog enrichmentLog =
                    EnrichmentLog.builder()
                            .linkedinUrl(
                                    request.getLinkedinUrl()
                            )
                            .fullName(
                                    request.getFullName()
                            )
                            .company(
                                    request.getCompany()
                            )
                            .email(
                                    request.getEmail()
                            )
                            .phone(
                                    request.getPhone()
                            )
                            .status(
                                    enrichmentStatus
                            )
                            .provider("LUSHA")
                            .requestedAt(
                                    LocalDateTime.now()
                            )
                            .completedAt(
                                    LocalDateTime.now()
                            )
                            .build();

            log.debug(
                    "EnrichmentLog entity built: LinkedIn={}, Name={}, Company={}, Email={}, Phone={}, Status={}",
                    enrichmentLog.getLinkedinUrl(),
                    enrichmentLog.getFullName(),
                    enrichmentLog.getCompany(),
                    enrichmentLog.getEmail(),
                    enrichmentLog.getPhone(),
                    enrichmentLog.getStatus()
            );

            /*
             * Save to database
             */
            EnrichmentLog savedLog =
                    enrichmentLogRepo.save(
                            enrichmentLog
                    );

            log.info(
                    "Successfully saved enrichment data to database. ID: {}, LinkedIn: {}, Name: {}, Company: {}, Email: {}, Phone: {}, Status: {}",
                    savedLog.getId(),
                    savedLog.getLinkedinUrl(),
                    savedLog.getFullName(),
                    savedLog.getCompany(),
                    savedLog.getEmail(),
                    savedLog.getPhone(),
                    savedLog.getStatus()
            );

        } catch (
                Exception e
        ) {

            log.error(
                    "Error saving enrichment data to database for LinkedIn URL: {}",
                    request.getLinkedinUrl(),
                    e
            );

            throw new RuntimeException(
                    "Failed to save enrichment data to database",
                    e
            );
        }
    }
}
