# OrgFlow

A demonstration coaching-institute management system named OrgFlow, built with React, Spring Boot, and MySQL. Demo users, courses, students, enquiries, payments, and attendance are seeded once into the database; later restarts preserve records.

## Prerequisites

- Node.js 20.19+ (or 22.12+) and npm
- Java 17
- MySQL 8+

## MySQL setup

Create the schema with `database/create-database.sql`, then use a MySQL account that can access `institute_flow_demo`. Set these environment variables in the same PowerShell terminal used to start the backend. Do not commit local credentials.

| Variable | Purpose |
| --- | --- |
| `DB_URL` | JDBC URL; defaults to `jdbc:mysql://localhost:3306/institute_flow_demo` |
| `DB_USERNAME` | MySQL username (defaults to `root`) |
| `DB_PASSWORD` | MySQL password (defaults to empty; set your local value) |
| `DEMO_ADMIN_PASSWORD` | Optional seeded administrator password |
| `DEMO_RECEPTIONIST_PASSWORD` | Optional seeded receptionist password |
| `DEMO_TEACHER_PASSWORD` | Optional seeded teacher password |

Hibernate uses `ddl-auto=update`, not `create-drop`. The three demo accounts are stored in MySQL with BCrypt password hashes. Their default credentials are shown on the login page; change the passwords with environment variables for your local demo.

PowerShell example (replace the values for your local MySQL instance):

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/institute_flow_demo"
$env:DB_USERNAME = "your_mysql_user"
$env:DB_PASSWORD = "your_mysql_password"
$env:DEMO_ADMIN_PASSWORD = "your_admin_demo_password"
$env:DEMO_RECEPTIONIST_PASSWORD = "your_receptionist_demo_password"
$env:DEMO_TEACHER_PASSWORD = "your_teacher_demo_password"
```

## Run the applications

In one terminal, from `backend/`:

```powershell
.\mvnw.cmd spring-boot:run
```

On macOS/Linux, use `./mvnw spring-boot:run`.

In another terminal, from `frontend/`:

```sh
npm install
npm run dev
```

Vite forwards `/api` requests to `http://localhost:8080`. The reusable Axios client sends browser cookies and the CSRF header. The application includes role-aware dashboards, enquiry-to-admission, student profiles, course and batch management, attendance, fee collection and printable receipts, staff management, reports/CSV export, and institute settings. All records are read from or written to the API.

The API provides:

- `GET /api/auth/csrf` to obtain the CSRF token before a state-changing request
- `POST /api/auth/login` with `{"username":"admin","password":"..."}` to create a server-side session
- `GET /api/auth/me` to read the current user and role
- `POST /api/auth/logout` to invalidate the session

The browser manages the `JSESSIONID` session cookie. No JWT or external session store is used. The login page displays the demo accounts; default passwords are `Admin123!`, `Reception123!`, and `Teacher123!` for `admin`, `receptionist`, and `teacher`.

## Validate

From `frontend/`: `npm test`, `npm run lint`, `npm run build`

From `backend/`: `.\mvnw.cmd -DskipTests compile`; `.\mvnw.cmd -Dtest=FeeMathTest test`

Backend startup requires MySQL and the configured database account. Keep local DB credentials in environment variables, not in `application.properties`.
