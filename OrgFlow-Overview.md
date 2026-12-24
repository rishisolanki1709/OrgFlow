# OrgFlow

## What is OrgFlow?

OrgFlow is a demonstration app for managing the day-to-day work of a coaching institute. It brings student enquiries, admissions, course batches, attendance, fee records, and reports into one web application.

## What can it do?

- **Dashboard:** See institute activity and key totals.
- **Enquiries and admissions:** Record prospective students and convert an enquiry into a student admission.
- **Students and classes:** Find student records and manage courses, batches, and teacher assignments.
- **Attendance:** Teachers and administrators can record and review attendance.
- **Fees and receipts:** Record payments, view balances, and print receipts. Payments are recorded in the app; no payment gateway is connected.
- **Reports and settings:** View or export reports and update institute details.

## How does it work?

OrgFlow has three main parts:

1. **React website** — the screens staff use in their browser.
2. **Spring Boot API** — handles requests, applies business rules, and checks user roles.
3. **MySQL database** — stores users and institute records so they remain after the app restarts.

The website sends requests to the API. After a user signs in, the server keeps an HTTP session and the browser sends its session cookie with later requests. The server checks permissions for each role; the app does not use JWT authentication.

## User roles

- **Administrator:** Manages staff and institute settings, and can access all main areas.
- **Receptionist:** Handles enquiries, admissions, student records, and fee collection.
- **Teacher:** Works with assigned batches and students, records attendance, and views relevant reports.

## A typical workflow

Record a new enquiry → admit the student into a course and batch → take attendance → record fee payments and print receipts → review reports.

## Running OrgFlow

Start MySQL and create the `institute_flow_demo` database. Run the Spring Boot backend from the `backend` folder, then run the React development server from `frontend`. The frontend sends `/api` requests to the backend on port 8080. Set your local database credentials as environment variables; do not put them in source files.

For exact setup commands and environment variables, see [README.md](./README.md). OrgFlow is a demonstration application; secure production deployment and production operational controls are outside its scope.
