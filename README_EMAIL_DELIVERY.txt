NexaMarket Outbound Gmail Delivery Overlay
==========================================

Purpose
-------
Adds outbound email as a second channel for every NotificationService event.
Existing in-app notifications remain the source of truth and are never rolled back if SMTP fails.

Files added
-----------
backend/src/main/java/com/example/backend/notification/NotificationEmailService.java
backend/src/main/java/com/example/backend/notification/AdminMailTestController.java
backend/patch_email_delivery.py
backend/test_email_delivery.sh

Install
-------
1. Unzip this overlay into the NexaMarket project root.
2. Run:
     cd backend
     python3 patch_email_delivery.py
     ./mvnw clean compile

Gmail setup
-----------
Use ONE Gmail account as the SMTP sender (the Admin Gmail is a sensible choice).
Enable 2-Step Verification on that Google account, then create a Google App Password.
DO NOT use the normal Gmail password.
DO NOT commit the App Password.

In backend/.env.local add:

export MAIL_ENABLED='true'
export MAIL_HOST='smtp.gmail.com'
export MAIL_PORT='587'
export MAIL_USERNAME='YOUR_SENDER_GMAIL'
export MAIL_PASSWORD='YOUR_16_CHARACTER_GOOGLE_APP_PASSWORD'
export MAIL_FROM='YOUR_SENDER_GMAIL'
export MAIL_TEST_ENDPOINT_ENABLED='true'

Restart the backend after sourcing .env.local.

Test
----
Generate a fresh ADMIN_TOKEN using the Admin's current database email, then run:

  ./test_email_delivery.sh

The script sends an in-app notification through NotificationService for user IDs 4,10,11,12.
The same events should produce outbound emails. Confirm the messages arrive in all four Gmail inboxes.
Check Spam if needed.

Security
--------
MAIL_TEST_ENDPOINT_ENABLED should be false outside local/test environments.
The test endpoint is ADMIN-only and exists only when the property is enabled.
