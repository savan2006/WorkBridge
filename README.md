WorkBridge — quick index for maintainers and non-technical readers

Purpose
A backend service marketplace application (Spring Boot + Maven). This README helps non-technical people locate features and important files.

Quick file map (where to look)
- Source code: src/main/java/net/workBridge/WorkBridge
  - controller/   → API endpoints (e.g., src/.../auth/controller, admin/controller)
  - service/      → Business logic (e.g., .../payment/service)
  - repository/   → Database operations
  - entity/       → Database models
  - dto/          → Request/Response objects
  - config/       → Application configuration (also src/main/resources)
  - security/     → Authentication/authorization
  - exception/    → Error handling (common/exception)
  - mapper/       → Entity ↔ DTO conversion (if present)

Other important places
- Templates: src/main/resources/templates
- Static assets: src/main/resources/static
- App configuration: src/main/resources/application.properties / application.yml
- Build & manifest: pom.xml
- Logs: logs/ (runtime — usually ignored in git)
- Tests: src/test/java
- Build output: target/ (do not edit files here)

More help
- Human-friendly index and path examples: docs/INDEX.md
- Scripts: scripts/ (run/deploy helpers)
- Config examples: config/
- Deployment files: deployments/

Notes
- No source files have been moved. This commit only adds documentation and lightweight scaffolding to help navigation.
- To find a specific feature (e.g., "login"), open docs/INDEX.md or search for the keyword in the src directory.

Contact
If you want files reorganized on disk (move/rename), reply with which areas to change and approval.