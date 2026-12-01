# HealthDekho — Insurance Management System

A full-stack enterprise Insurance Management System built with **Java 21**, **Spring Boot 3.5.7**, **Spring Security (Stateless JWT)**, **Spring Data JPA**, **PostgreSQL 16**, **Spring AI (AWS Bedrock Converse)**, and **React.js**.

> **Scope Note:** Implements current-scope requirements **FR-1 through FR-5** (Customer Authentication & Dashboard, Available Policy Discovery, AI-Based Policy Recommendations, Policy Registration, Premium Payment Management, and Customer Insurance Policy Search). Future Enhancement **FE-1 (AI-Assisted Claim Assessment and Approval)** is intentionally excluded.

---

## Technology Stack

- **Backend:** Java 21, Spring Boot 3.5.7, Spring Web, Spring Security (JWT + BCrypt), Spring Data JPA, Bean Validation, Spring AI 1.1.2 (`spring-ai-starter-model-bedrock-converse`)
- **Database:** PostgreSQL 16 (`database/schema.sql`, `database/data.sql`)
- **Frontend:** React 18, Vite, React Router, Axios, Lucide React

---

## Project Structure

```
HealthDekho/
├── database/
│   ├── schema.sql         # PostgreSQL current-scope schema (customers, insurance_products, customer_policies, premium_installments, premium_payments, policy_recommendations)
│   └── data.sql           # Seed data aligned with provided data 1.sql
├── backend/               # Spring Boot 3.5.7 + Java 21 + Spring AI (AWS Bedrock)
│   ├── pom.xml
│   └── src/
│       ├── main/java/com/healthdekho/
│       └── test/java/com/healthdekho/
├── frontend/              # React.js + Axios UI
│   ├── package.json
│   └── src/
└── README.md
```

---

## Database Setup (PostgreSQL 16)

PostgreSQL 16 portable binaries are installed at `C:\Users\02kum\pgsql16` with database `healthdekho` initialized and seeded.
1. Start PostgreSQL 16 on `localhost:5432` anytime using:
   ```powershell
   powershell -ExecutionPolicy Bypass -File database/start-postgres.ps1
   ```
2. If re-initializing from scratch:
   ```powershell
   C:\Users\02kum\pgsql16\pgsql\bin\psql.exe -U postgres -h localhost -p 5432 -d healthdekho -f database/schema.sql
   C:\Users\02kum\pgsql16\pgsql\bin\psql.exe -U postgres -h localhost -p 5432 -d healthdekho -f database/data.sql
   ```

### Seeded Demo Accounts
All seeded customers use the shared password configured in the backend through `INSURANCE_ADMIN_PASSWORD`.
- `rahul@gmail.com` — Rahul Sharma (owns `HDK-2026-1001`)
- `priya@gmail.com` — Priya Verma (owns `HDK-2026-1002`)
- `amit@gmail.com` — Amit Kumar (owns `HDK-2026-1003`)
- `neha@gmail.com` — Neha Singh (0 policies — demonstrates empty dashboard state)
- `vikas@gmail.com` — Vikas Mehta (0 policies)

---

## Backend Configuration & Run

### Environment Variables
| Variable | Default | Description |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/healthdekho` | PostgreSQL JDBC URL |
| `DB_USERNAME` | `postgres` | PostgreSQL username |
| `DB_PASSWORD` | `postgres` | PostgreSQL password |
| `AWS_REGION` | `us-east-1` | AWS Bedrock region |
| `AWS_ACCESS_KEY_ID` | *(optional if IAM/profile used)* | AWS access key for Bedrock Converse |
| `AWS_SECRET_ACCESS_KEY` | *(optional if IAM/profile used)* | AWS secret key for Bedrock Converse |
| `BEDROCK_MODEL_ID` | `amazon.nova-lite-v1:0` | Bedrock Converse model ID |
| `INSURANCE_ADMIN_PASSWORD` | *(required)* | Shared customer password for sign-in and registration |
| `JWT_SECRET` | *(random per startup)* | Set a private HMAC signing secret (>= 256-bit) to keep tokens valid across restarts. |

> **AI Failure Handling:** If AWS Bedrock credentials are not configured or the AI call fails/times out, `/api/recommendations/generate` returns HTTP `503 Service Unavailable` (`AI_SERVICE_UNAVAILABLE`) and **never** fabricates recommendations.

### Build, Test & Run Backend
```powershell
cd backend
mvn test
$env:INSURANCE_ADMIN_PASSWORD = 'admin'
mvn spring-boot:run
```
Backend runs at `http://localhost:8080`.

---

## Frontend Setup & Run

```powershell
cd frontend
npm install
npm run dev
```
Frontend runs at `http://localhost:5173`.
