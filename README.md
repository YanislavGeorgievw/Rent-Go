# Rent-Go

A web system for renting out cars. Administrators manage rental companies and operators. Operators manage clients, cars, rentals and returns.

University course project, topic IX "Коли под наем".

## Technologies

- **Backend:** Java 21, Spring Boot, Spring Security, JPA / Hibernate, Flyway, Log4j2
- **Frontend:** React, TypeScript, Vite
- **Database:** PostgreSQL 18

## Structure

| Folder | Contents |
|---|---|
| `backend/` | Spring Boot REST API |
| `frontend/` | React application |
| `docs/` | Course documentation and diagrams |
| `scripts/` | Local database scripts |

## How to run

You need **Java 21**, **Node.js 24** and **PostgreSQL 17 or newer** (18 is tested) on Windows. Docker and Maven are not needed.

1. Double-click `start.cmd`. The first start takes a few minutes, because it downloads the libraries.
2. The website opens at http://localhost:5173.
3. Sign in. The passwords are generated on the first start and saved in `.local/app.env`:

| Username | Role | Password |
|---|---|---|
| `admin` | Administrator | `ADMIN_PASSWORD` |
| `maria`, `georgi` | Operators in "Морски бряг Рент" | `DEMO_PASSWORD` |
| `elena` | Operator in "Сити Мобил" | `DEMO_PASSWORD` |

To stop the system, close the two windows named "Rent-Go backend" and "Rent-Go website".

To start **without** demo data:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/start.ps1
```

API documentation, while the backend is running: http://localhost:8080/api/docs

## Database

The project runs its own PostgreSQL server, "Rent&Go", on port 5433. It does not touch the main server on port 5432. The data and the passwords are in `.local/`, which is not in Git.

| Command | Purpose |
|---|---|
| `powershell -ExecutionPolicy Bypass -File scripts/start-db.ps1` | Start only the database |
| `powershell -ExecutionPolicy Bypass -File scripts/stop-db.ps1` | Stop the database |
| `powershell -ExecutionPolicy Bypass -File scripts/add-to-pgadmin.ps1` | Add the server to pgAdmin (run it once) |

## Tests

Start the database first. The tests use only `car_rental_test`.

```powershell
cd backend; .\mvnw.cmd test
```

## AI features

- **Client risk prediction** works without any installation. The model is trained on generated data. To train it again, run the class `bg.rentgo.ai.training.RiskModelTrainer` from the `backend` folder.
- **Car recommendation** recognises keywords. With [Ollama](https://ollama.com) it can use a local language model: set `OLLAMA_TEXT_MODEL` in `.local/app.env`.
- **Damage detection from photos** needs a local vision model: set `OLLAMA_VISION_MODEL` in `.local/app.env`. Without it, the photos are only stored.
