# DevConnect 👥

A Networking and Portfolio Platform for Developers – built with clean architecture and a focus on scalability and DDD best practices.

If you want to read in portuguese we have the [README-pt.md](./README-pt.md)

---

## ✨ Overview

**DevConnect** is a fullstack system focused on technical profiles, portfolios, and developer connections.  
Designed with **Java (Spring Boot)** using **hexagonal architecture**, **DDD**, and **domain-oriented values**.

---

## 🧱 Architecture

- ✅ **Isolated domain** (no technical dependencies)
- ✅ **Rich Value Objects** (`Password`, `Address`)
- ✅ Separated layers: `application`, `adapters`

---

## 🛠️ Technologies

- **Java 25+**, Spring Boot 3.x
- JPA (in `adapters/persistence`)
- Docker
- PostgreSQL
- Gradle
- JUnit 5
- Jacoco
- diff-coverage

---

## 📂 Project Structure

```
src/
├── application/
│   ├── domain/              # Pure entities and value objects
│   ├── repositories/        # Output ports
│   ├── usecases/            # Use case interfaces
│   ├── services/            # Use case implementations
│   └── shared/              # Generic types like PaginatedResult
├── adapters/
│   ├── inbound/          # REST APIs + consumers entry points
│   ├── outbound/         # Persistence + publishers exit points
│   └── config/              # Technical configs (Spring, Swagger)
```

---

## 🔧 Running Locally
To run this application locally you have two options: 
- Without Docker
- With Docker

But first of all you have to:
- Clone the repository

### Without Docker
If you want to run without Docker you have to have:
- Java 25
- PostgreSQL running on port `5432`
- Kafka
And run on the root of the project this command: 

```bash
./gradlew bootRun
```
### With Docker

From the repository root, start the shared Kafka infrastructure first, then build
and start the API and PostgreSQL:

```bash
docker compose -f docker-compose-infra.yml up -d
docker compose up -d --build
docker compose logs -f devconnect
```

The API is available at `http://localhost:8080` once Spring Boot finishes
starting with the `docker` profile. Press Ctrl+C to stop following the logs
without stopping the containers.

To stop and remove the containers, run the commands in reverse order. The
database volume is kept:

```bash
docker compose down
docker compose -f docker-compose-infra.yml down
```

---

## 📄 Technical Decisions

All design or architecture decisions are documented inside the **/adrs** folder.

---

## 🤝 Contributions

Contributions are welcome! Feel free to open issues or PRs with improvements, tests, or new features.

---

## 📄 License

MIT
### Developer discovery

`GET /v1/dev-profiles/discovery` requires a JWT cookie. Optional filters: `name` (case-insensitive substring), `city` (case-insensitive exact), repeated `stack` (any exact technology). Combine filters with AND; use `number` (zero-based, default 0), `size` (1–100, default 5). Only active accounts, unique profiles ordered by ID. The response includes professional fields and city/state/country, never email, street or postal code. Legacy endpoints are unchanged. The discovery integration test runs with Docker and is explicitly skipped without it.

### Current profile

`GET /v1/dev-profiles/profile` resolves the authenticated account's profile through
`DevProfile.userId` and preserves the response shape. A missing profile returns
404; ambiguous profile ownership or an inactive account returns 403. This lookup
does not rewrite legacy profile or project IDs.
