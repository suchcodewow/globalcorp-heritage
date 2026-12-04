# globalcorp-heritage

The Globalcorp web UI: one login, three business areas (Finance, Insurance and Retail).
It is part of the Globalcorp demo estate, which exists to show Harness building, securing and
deploying a realistic multi-language microservice application.

- **Stack:** Java 21, Spring Boot 4.1, Thymeleaf + htmx, Bootstrap 5.3 (served as WebJars), Maven wrapper
- **Tests:** JUnit 5 + MockMvc (Harness Test Intelligence supported)
- **Runs standalone:** every backend has a built-in stub, so the UI works with no other services

## Quick start

```bash
./mvnw spring-boot:run          # http://localhost:8080
./mvnw test                     # unit + web tests
docker build -t globalcorp-heritage .
docker run -p 8080:8080 globalcorp-heritage
```

Sign in with any username. The password is not checked. The first time a username is seen,
Globalcorp generates a customer for it: bank accounts and transactions, insurance policies
and claims, order history, a shipping address and a demo card (only its last four digits exist).
The generation is seeded from the username, so `jdoe` is always the same customer, even after a
restart. Transfers, claims and orders made during a session are kept.

In Retail, click a product for a quick view with its picture, then add it to the cart with a
quantity. The cart is kept in the session. Checkout shows the shipping form filled in with the
address on file and the card as `**** **** **** 1234`. Placing the order adds it to the order history.

## Configuration

| Env var | Default | Purpose |
|---|---|---|
| `GLOBALCORP_THEME` | `heritage` | Skin: `heritage`, `horizon`, `midnight` (or your own) |
| `GLOBALCORP_THEME_FONTS` | *(theme default)* | Force a font set: `classic`, `modern`, `humanist`, `system` |
| `GLOBALCORP_THEME_USER_SWITCH` | `true` | Let users pick a theme under *Appearance* |
| `GLOBALCORP_THEME_WEB_FONTS` | `true` | Load Google Fonts (turn off for air-gapped demos) |
| `GLOBALCORP_BRAND_NAME` / `_TAGLINE` | `Globalcorp` | Re-brand without code changes |
| `FINANCE_MODE` / `FINANCE_URL` | `stub` | `stub` = in-process data, `http` = call globalcorp-finance |
| `INSURANCE_MODE` / `INSURANCE_URL` | `stub` | same, for globalcorp-insurance |
| `RETAIL_MODE` / `RETAIL_URL` | `stub` | same, for globalcorp-retail |

## Layout

```
src/main/java/com/globalcorp/heritage/
  auth/        fake login, session user, auth interceptor
  theme/       theme + font catalog, resolution, Appearance page
  finance/     FinanceClient (Stub + Http), controller, DTOs
  insurance/   InsuranceClient (Stub + Http), controller, DTOs
  retail/      RetailClient (Stub + Http), controller, DTOs
  web/         dashboard, shared model attributes, errors, formatting
src/main/resources/
  templates/   Thymeleaf pages; fragments/layout.html is the page shell
  static/css/globalcorp.css   base styles: tokens only, no colors
  static/themes/<id>.css      one file per skin
chart/heritage/   Helm chart (plain Helm or a Harness Deploy stage)
.harness/         Harness pipeline YAML
docs/             theming, API contracts, Harness setup
```

## More

- [docs/theming.md](docs/theming.md): how to restyle the app or add a skin
- [docs/api-contracts.md](docs/api-contracts.md): the REST API each backend service must implement
- [docs/harness.md](docs/harness.md): building and deploying this repo with Harness
