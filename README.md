# WorkBridge

WorkBridge is a Spring Boot service marketplace application for connecting users with workers for service requests, quotations, payments, ratings, and admin operations.

## Features
- User and worker signup/login
- JWT-based authentication and refresh flow
- Service request creation and processing
- Quotation approval and rejection flows
- Payment integration with Razorpay
- Rating and review flow
- Admin dashboards and operational monitoring
- Email/SMS notifications
- Thymeleaf-based transactional pages for confirmations and actions

## Tech stack
- Java 17+
- Spring Boot 4.0.7
- Spring Security
- JWT + refresh-token flow
- MongoDB
- Redis (sessions / cache / readiness ready in config)
- Thymeleaf templates
- Maven
- Actuator for health/metrics

## Project structure
- `src/main/java/net/workBridge/WorkBridge` — main application code
- `src/main/resources/templates` — HTML email / action pages
- `src/main/resources/static` — static assets
- `src/main/resources/application.yml` — base configuration
- `src/main/resources/application-prod.yml` — production-specific settings
- `src/test/java` — unit and integration tests
- `docker-compose.yml` — local MongoDB + Redis
- `.env.example` — environment variable template

## Prerequisites
- Java 17+
- Maven Wrapper included (`./mvnw`)
- MongoDB running locally or via Docker
- Redis running locally or via Docker
- Optional: Razorpay, Twilio, Geoapify, SMTP credentials for full feature parity

## Setup
1. Copy `.env.example` to `.env` and fill in real values.
2. Start dependencies:
   ```bash
   docker compose up -d
   ```
3. Run the app:
   ```bash
   ./mvnw spring-boot:run
   ```
4. Visit:
   - App: `http://localhost:8080`
   - Actuator health: `http://localhost:8080/actuator/health`

## Development configuration
The project includes safe local defaults for development, but production should never rely on defaults for secrets. Use environment variables or a secrets manager.

### Required environment variables for production
- `WORKBRIDGE_MONGO_URI`
- `WORKBRIDGE_JWT_SECRET`
- `WORKBRIDGE_ALLOWED_ORIGINS`
- `APP_BASE_URL` — used to build every emailed link (password reset, worker-accept, quotation-accept, completion-confirm, payment). Fails to start under the `prod` profile if unset; do not leave it pointing at localhost in production.
- `RAZORPAY_KEY_ID`
- `RAZORPAY_KEY_SECRET`
- `RAZORPAY_WEBHOOK_SECRET`
- `WORKBRIDGE_MAIL_USERNAME`
- `WORKBRIDGE_MAIL_PASSWORD`
- `GEOAPIFY_API_KEY`

### Optional environment variables worth knowing about
- `WORKBRIDGE_TRUSTED_PROXIES` — only needed if your reverse proxy/load balancer's IP falls outside standard private network ranges. The app resolves the real client IP (for login rate-limiting and audit logs) via Tomcat's RemoteIpValve, which by default trusts standard private ranges (10.x, 172.16–31.x, 192.168.x, 127.x). Without a correctly configured trusted-proxy range, every login attempt in production would appear to come from the proxy itself instead of the real client.
- `WORKBRIDGE_OTP_VALIDITY_MINUTES` / `WORKBRIDGE_OTP_MAX_ATTEMPTS` — worker arrival-OTP validity window and attempt limit. Default 10 minutes / 3 attempts if unset.
- `WORKBRIDGE_PLATFORM_CHARGE_PERCENT` / `WORKBRIDGE_MIN_SERVICE_PRICE` / `WORKBRIDGE_MAX_SERVICE_PRICE` — the platform's commission and the allowed quotation price range. Default 10% / no minimum / 1,000,000 if unset.

## Production profile
Run with:
```bash
SPRING_PROFILES_ACTIVE=prod ./mvnw spring-boot:run
```
This profile expects required external values to be present.

## Testing
```bash
./mvnw test
```

## Security checklist for production
- Store secrets in environment variables or a secret manager
- Rotate JWT secret and payment credentials before deployment
- Restrict `WORKBRIDGE_ALLOWED_ORIGINS` to real frontend domains
- Use HTTPS and proper reverse-proxy termination in production
- Enforce strong admin access rules and audit logging
- Keep MongoDB/Redis credentials off source control

## Deployment notes
- Use a managed MongoDB/Redis service in production
- Add a reverse proxy (Nginx/Traefik/CloudFront) in front of the Spring app
- Expose only necessary ports and enable health checks
- Keep `actuator/health` available for orchestrators and monitoring systems
- Consider CI/CD with automated tests and deployment gates

## Useful commands
```bash
./mvnw clean test
./mvnw spring-boot:run
./mvnw package
```

## Important files
- `src/main/resources/application.yml` — base defaults
- `src/main/resources/application-prod.yml` — production profile
- `.env.example` — environment template
- `docker-compose.yml` — MongoDB + Redis local runtime
- `src/main/java/net/workBridge/WorkBridge/config/SpringSecurity.java` — security configuration
