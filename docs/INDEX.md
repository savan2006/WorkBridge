WorkBridge — Human-friendly INDEX

This file maps common features and user tasks to exact paths in the repository so non-technical users can find content quickly.

Common tasks
- Find API endpoints (controllers)
  Path example: src/main/java/net/workBridge/WorkBridge/<feature>/controller
  e.g., Login and auth endpoints: src/main/java/net/workBridge/WorkBridge/auth/controller

- Inspect business rules (services)
  Path example: src/main/java/net/workBridge/WorkBridge/<feature>/service
  e.g., Payment logic: src/main/java/net/workBridge/WorkBridge/payment/service

- See database models and schemas
  Entities: src/main/java/net/workBridge/WorkBridge/<feature>/entity
  Repositories (DB ops): src/main/java/net/workBridge/WorkBridge/<feature>/repository

- Request/response shapes
  DTOs: src/main/java/net/workBridge/WorkBridge/<feature>/dto

- App configuration and secrets
  Java config classes: src/main/java/net/workBridge/WorkBridge/config
  Environment properties: src/main/resources/application*.properties or application.yml

- Templates and UI
  HTML templates: src/main/resources/templates
  Static files (css/js/images): src/main/resources/static

- Logs and runtime files
  Logs folder: logs/ — note: logs are runtime-generated. Do not commit logs to source control.

- Build and run
  Build tool: pom.xml (Maven)
  To run locally: use the Maven wrapper (mvnw or mvnw.cmd) or `mvn spring-boot:run` from project root.

Search tips for non-technical users
- Use your code editor’s file search for keywords like "login", "register", "razorpay", or controller method names.
- If unsure, open src/main/java/net/workBridge/WorkBridge and look for a matching feature folder (admin, auth, payment, worker, user, etc.)

If you'd like, an optional "INDEX.html" can be added under docs/ for clickable navigation.