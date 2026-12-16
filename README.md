# FormaWerk

FormaWerk is a university demonstration of custom furniture ordering and workshop coordination. This is the official final submission with the approved modern UI, persistent light/dark mode, English and Simplified Chinese. It connects dealer configuration and quotations to material reservation, production milestones and final invoices.

## Objectives and scope

The project checks whether a custom piece can be built before confirming an order. It coordinates stock, production capacity and an internal deposit across separate backend services. Role permissions let dealers and workshop staff work on the same order while keeping dealership records private.

Implemented features include four furniture collections, dimensions and finish selection, price breakdowns, seven-day quotes, order placement, two free amendments before cutting, cancellation/refund rules, quality inspection and rework, shipment/installation milestones, final invoices and an assistant with authorized data actions. All monetary amounts are **DEMO CNY values**, not commercial prices. The original scope did not supply actual prices.

Default business rules: 21-day standard or 14-day express lead time, 15% express surcharge, 30% deposit, seven-day quote validity and 8% material waste. All prices, option premiums, the custom-dimension rate and freight zones live in `sql/formawerk.properties`, published to Nacos. Business services refresh that configuration. Both Workshop Planner and Production Supervisor may record quality results, resolving the conflicting role assignments in the source scope.

## Technologies and architecture

| Layer | Implementation |
| --- | --- |
| Frontend | Vue 3, Vite 5, Vue Router, Pinia, Element Plus, Vue I18n, Axios |
| Backend | Java 17, Maven, Spring Boot 3.0.2, Spring Cloud 2022.0.0, Alibaba 2022.0.0.0 |
| Service coordination | OpenFeign, LoadBalancer, Nacos 2.2.1, Sentinel, Spring Cache |
| Data and identity | H2 in MySQL compatibility mode, MyBatis-Plus 3.5.7, JDBC, JWT 0.11.5 |
| Tests | JUnit and Node API checks, Playwright with local Chrome |

The browser calls Gateway on port 7000. Gateway validates JWTs and signs downstream identity. Work Order coordinates Dealer, Catalogue and Material through APIs. Each business service owns a separate database. Local transactions and compensation handle multi-service operations. Catalogue runs on two ports to demonstrate load balancing. Nacos supplies discovery and configuration.

| Service | Port | Responsibility |
| --- | --- | --- |
| Dealer | 8061 | Accounts, balances, deposits, invoices |
| Catalogue | 8062 and 8063 | Templates, options, BOM and DEMO pricing |
| Material | 8064 | Batches, stock and reservations |
| Work Order | 8093 | Quotes, orders, capacity, milestones, assistant |
| Gateway | 7000 | Browser API entry point |
| Frontend | 5173 | Modern partner portal |
| Nacos | 8848, 9848, 9849 | Discovery/configuration and gRPC |

## Folder structure

```text
FormaWerk_GitHub_Submission/
  frontend/       Vue source, local photos, package.json and package-lock.json
  backend/        Maven parent, common library and five service modules
  sql/            Schema copies and centralized DEMO configuration
  PPT/            New editable presentation with modern UI screenshots
  video/          Recording script and instructions
  docs/           API reference, image licenses and verification notes
  tests/          Repeatable API, browser and hot-refresh checks
  README.md
  .gitignore
  .env.example
  start.ps1
  stop.ps1
```

Dependencies are declared in Maven POMs and the npm lockfile. Install them using the commands below. `node_modules`, build outputs and local logs are deliberately excluded.

## Prerequisites

Use Windows PowerShell 7, JDK 17, Maven 3.9.x and Node.js with npm. Ensure `java`, `mvn` and `node` are on PATH. Internet access is needed for the first Maven/npm installation. The instructions were tested on the prepared Windows host, not a second clean computer.

Start a standalone **Nacos 2.2.1** instance before the application. On this prepared host the existing container is named `nacos`:

```powershell
docker start nacos
curl.exe http://localhost:8848/nacos/v1/console/health/readiness
```

Expect `OK`. Do not create a duplicate Nacos instance on this host. On a new Windows machine, download Nacos 2.2.1 from the [official release](https://github.com/alibaba/nacos/releases/tag/2.2.1), extract it, and run `startup.cmd -m standalone` from its `bin` directory. Keep HTTP 8848 and gRPC 9848/9849 available. The local demonstration expects an accessible standalone instance without authentication. Configure secure infrastructure separately before any deployment beyond this local demo.

## Database setup

No external MySQL installation or manual database import is required. Each business service initializes an in-memory H2 database from `backend/service-*/src/main/resources/schema.sql`. The copies under `sql/` are for inspection. Do not combine them into one shared database.

Java startup seed code in `Accounts.java`, `Catalog.java`, `Stock.java` and `Orders.java` creates demo users, product options, material batches and production lines. H2 MySQL mode is a compatibility setting. **All order and accounting data disappears when the services stop.** Restart the full application together.

## Install and start

Open PowerShell in this folder. Build the backend:

```powershell
Set-Location backend
mvn -B -ntp package
Set-Location ..
```

Install and verify the frontend:

```powershell
Set-Location frontend
npm ci
npm run build
Set-Location ..
```

Start all backend services and the frontend development server:

```powershell
.\start.ps1
```

Open [http://localhost:5173](http://localhost:5173). The launcher checks port conflicts, starts each Java service, waits for health, then starts Vite. Logs and process IDs go in ignored `.runtime/`. Use the top-right appearance control to select light/dark mode. Use the language selector for Chinese.

The launcher publishes `sql/formawerk.properties` only if the Nacos data ID is absent. To restore default DEMO configuration deliberately, stop this copy, then use `./start.ps1 -ResetDemoConfiguration`. Existing Nacos configuration otherwise remains in effect.

Stop this copy before rebuilding JARs or switching versions:

```powershell
.\stop.ps1
```

Only one complete FormaWerk version can use the standard ports at a time. Stop the active version with its own `stop.ps1`. Do not kill unrelated processes or stop Nacos to switch versions. To run only Vite while the backend is already running, use `npm run dev` from `frontend/`. `npm run build` creates deployment assets, but `start.ps1` uses the development server so local demo shortcuts remain available.

## Environment and demo accounts

`.env.example` contains names and safe placeholders only. It is a reference, **not an automatically loaded configuration file**. The launcher reads process environment values and optionally the Gemini key from Windows user environment settings. It generates a local demo password, JWT signing secret and internal signing secret when those values are absent. It does not print or save them.

| Identifier | Role | Dealership |
| --- | --- | --- |
| 13900000001 | Dealer Sales, Oak & Form Studio | 3 |
| 13900000002 | Dealer Manager, Northline Interiors | 3 |
| 13900000003 | Dealer Sales, zero balance | 5 |
| 13800000002 | Workshop Planner | 2 |
| 13800000003 | Production Supervisor | 6 |
| 13800000001 | Operations Administrator | 1 |

Click the desired demo role below the login form, then **Sign in**. The shortcut fills local credentials. Do not publish or record the password. The numbers above are demo identifiers, not credentials.

To choose your own local password, set `FORMAWERK_DEMO_PASSWORD` in the PowerShell process before launching (at least 12 characters). Use distinct random values for `FORMAWERK_JWT_SECRET` and `FORMAWERK_INTERNAL_SECRET` if supplying them yourself. `start.ps1 -DisableDemoShortcuts` disables the backend demo-account endpoint. Production frontend builds omit the shortcut UI. These demo conveniences are not a production identity-provisioning system.

Gemini is optional. Set `GEMINI_API_KEY` privately in Windows user environment settings and restart the application. Never put it in a `VITE_` variable or commit it. The current model is `gemini-flash-latest`. Greetings and role data actions work without Gemini. External open-ended responses depend on provider availability; a previous live check timed out.

## Demonstrate and test

Follow `video/Video_Testing_Script.docx` for the exact buttons and role transitions in the final UI. It covers a walnut chair from quotation to rework, shipment and final invoice. The presentation in `PPT/` uses screenshots captured from this final copy.

Maven's package command runs the Java tests. For the API/browser regression suites, start with a fresh coordinated application startup and enabled demo shortcuts:

```powershell
node tests/targeted-tests.mjs
node tests/targeted-ui.cjs
node tests/targeted-ratio.mjs
```

Run in this order. The browser suite requires Chrome at `C:/Program Files/Google/Chrome/Application/chrome.exe`; change that executable path in the test on another machine. The tests obtain local credentials from the demo endpoint. They create/cancel/settle demonstration records. Do not rerun the API suite against the same populated database, because it creates a fixed test user. Restart the full application to reset data. The ratio test temporarily uses 32.5% and restores the original configuration.

The final package was built and exercised on this host. See `docs/FINAL_VERIFICATION.md` for the exact checks and limitations. These tests do not establish production scalability or disaster recovery.

## Known limitations

- H2 data is volatile. Production durability and independent crash recovery are unverified.
- Deposit deductions and final invoices are internal accounting records. No bank payment, carrier booking or tax integration exists.
- Images are licensed illustrative furniture photographs. They do not recolor automatically or depict the exact custom dimensions. Source and license details appear in `docs/PHOTO_LICENSES.json` and the in-app Photo credits link.
- No separate saved-draft or manual pause/resume workspace exists. An unsuccessful amendment rebind can leave an order On hold.
- Dependency installation currently reports six advisories (one moderate and five high), and Vue I18n v10 is unsupported. Vite also reports a large bundle. Dependency upgrades are outside this packaging task.
- The pinned Gateway configuration import disables live refresh for its shared business configuration to avoid a framework rebinding issue. Business services retain pricing/rate hot refresh.

## Submit to GitHub

Create your own repository and upload the contents of this folder. Include hidden `.gitignore` and `.env.example` files. Do not upload `.runtime`, `node_modules`, `target`, `dist`, local environment files or recordings containing credentials. No GitHub upload has been performed. Previous project folders remain separate backups.
