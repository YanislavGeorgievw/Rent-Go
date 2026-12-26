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

## Database

The project uses its own PostgreSQL instance on port 5433. It needs PostgreSQL 18 to be installed, but does not touch the main server on port 5432.

```powershell
powershell -ExecutionPolicy Bypass -File scripts/start-db.ps1
```

The first run creates the databases `car_rental` and `car_rental_test` and generates random passwords. Everything is saved in `.local/`, which is not in Git. To stop the database:

```powershell
powershell -ExecutionPolicy Bypass -File scripts/stop-db.ps1
```
