# Service Account setup (brief)

1. In Google Cloud Console create a service account for this project.
2. Grant it the "Editor" role for testing (restrict later as needed) or only the minimal scopes required.
3. Create and download a JSON key for the service account.
4. Place the JSON on the server, e.g. /home/ramachandra/keys/enrichpro-service-account.json
5. Share the target Google Sheet with the service account email (the JSON contains the service account client_email).
   - Open the spreadsheet in Google Sheets -> Share -> add the service account email with Editor permission.
6. Set `google.service.account.key.path` in application.properties to the JSON path (or provide via environment-specific config).
7. Restart the application.

Note: prefer service account for backend jobs. If you must use user OAuth, ensure refresh tokens are persisted and not revoked; otherwise the fallback above will be used.
