# ScholarStream

ScholarStream is a full-stack academic paper management platform. It provides a shared workspace for users to discover research papers, authors to submit and manage their work, reviewers to evaluate submissions, and administrators to manage users and the review process.

## Features

### Accounts and profiles

- User registration and login using an email address or username.
- Role-based access for users, authors, reviewers, and administrators.
- Personal profiles, public profiles, and profile biographies.
- Reviewer applications with expertise, motivation, experience, and an optional supporting document.
- Administrator review and approval of reviewer applications.

### Research papers

- Submit papers with a title, category, abstract, page count, and an attached document.
- Browse and search papers, with filters for category, author, and upload date.
- View paper details and open attached documents.
- Bookmark papers for later reference.
- Authors can manage their own submissions and revise rejected papers for resubmission.
- Paper review status is tracked as `PENDING`, `APPROVED`, or `REJECTED`.

### Review workflow

- Reviewers can view the review queue and submit an approval or rejection decision with a written remark.
- Review decisions and remarks are displayed with the paper.
- Authors can revise rejected submissions and send them through the review process again.

### Notifications and administration

- Notifications for relevant paper and reviewer-application events.
- Unread notification counts, read status updates, and notification management.
- Administrator dashboard for user and role management, reviewer applications, paper administration, and audit logs.
- Audit log filtering and pagination.

## Technology stack

| Area | Technologies |
|---|---|
| Frontend | React 19, React Router, Redux Toolkit, Ant Design, Axios |
| Backend | Java 17, Spring Boot 3.2.5, Spring Web, Spring Security, Spring Data JPA, Hibernate |
| Authentication | JWT using JJWT |
| Database | MySQL |
| API documentation | Springdoc OpenAPI / Swagger UI |
| Build tools | npm and Maven |

## Project structure

```text
Scholar-Stream/
├── backend/
│   ├── .mvn/
│   ├── src/
│   │   └── main/
│   │       ├── java/com/example/demo/
│   │       └── resources/application.properties
│   ├── mvnw
│   └── pom.xml
├── frontend/
│   ├── public/
│   ├── src/
│   ├── package.json
│   └── package-lock.json
├── .gitignore
└── README.md
```

## Prerequisites

Install the following before running the application:

- Java Development Kit (JDK) 17.
- MySQL Server.
- Node.js and npm.
- Maven (the Maven wrapper configuration in this repository targets Maven 3.9.9; the checked-in wrapper launcher is `mvnw`).
- Git, if cloning the repository from GitHub.

## Getting started

### 1. Clone the repository

```bash
git clone https://github.com/S1r1us-xD/Scholar-Stream.git
cd Scholar-Stream
```

### 2. Create the MySQL database

Start MySQL and create the database used by the default configuration:

```sql
CREATE DATABASE college_portal;
```

The backend uses Spring Data JPA and Hibernate. With `spring.jpa.hibernate.ddl-auto=update`, Hibernate updates the mapped schema when the application starts. The application also initializes its predefined research categories during startup.

### 3. Configure the backend

Open:

```text
backend/src/main/resources/application.properties
```

The file contains the following configuration placeholders:

```properties
spring.datasource.url=${DB_URL:jdbc:mysql://localhost:3306/college_portal}
spring.datasource.username=${DB_USERNAME}
spring.datasource.password=${DB_PASSWORD}
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true

jwt.secret=${JWT_SECRET}

spring.servlet.multipart.max-file-size=25MB
spring.servlet.multipart.max-request-size=25MB
```

Provide values for the database URL, username, password, and JWT secret. You can do this in either of the following ways:

**Option A — Edit `application.properties` locally**

Replace the placeholders with values for your local MySQL installation. For example:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/college_portal
spring.datasource.username=YOUR_MYSQL_USERNAME
spring.datasource.password=YOUR_MYSQL_PASSWORD
jwt.secret=YOUR_RANDOM_JWT_SECRET
```

Generate a random JWT secret with at least 32 bytes of random data. For example:

```bash
openssl rand -base64 32
```

Use the generated value for `jwt.secret`.

**Option B — Set environment variables**

Leave the placeholders in `application.properties` and define these environment variables before starting the backend:

| Variable | Purpose | Example |
|---|---|---|
| `DB_URL` | JDBC connection URL | `jdbc:mysql://localhost:3306/college_portal` |
| `DB_USERNAME` | MySQL username | Your local MySQL username |
| `DB_PASSWORD` | MySQL password | Your local MySQL password |
| `JWT_SECRET` | JWT signing secret | A randomly generated secret of at least 32 bytes |

PowerShell example:

```powershell
$env:DB_URL = "jdbc:mysql://localhost:3306/college_portal"
$env:DB_USERNAME = "YOUR_MYSQL_USERNAME"
$env:DB_PASSWORD = "YOUR_MYSQL_PASSWORD"
$env:JWT_SECRET = "YOUR_RANDOM_JWT_SECRET"
```

These values apply to the current PowerShell session. Set them again in a new terminal session, or configure them in your operating system environment as appropriate.

Do not commit real database passwords or JWT secrets. If you edit the tracked `application.properties` file with personal credentials, keep those edits local and do not push them to the repository.

### 4. Start the backend

Open a terminal in the repository root and run:

```bash
cd backend
mvn spring-boot:run
```

This command uses an installed Maven executable. The repository includes the Unix-style Maven wrapper launcher `mvnw`. On macOS or Linux, make it executable if needed and run it with:

```bash
chmod +x mvnw
./mvnw spring-boot:run
```

The backend starts at:

```text
http://localhost:8080
```

Keep the backend terminal running.

### 5. Install and start the frontend

Open a second terminal in the repository root and run:

```bash
cd frontend
npm ci
npm start
```

The React development server starts at:

```text
http://localhost:3000
```

The frontend's development proxy is configured to forward API requests to `http://localhost:8080`, so the backend should be running while using the application.

## Roles and access

| Role | Access |
|---|---|
| `ROLE_USER` | Browse available papers, bookmark papers, and manage a profile. Upload and review actions are not available to this role. |
| `ROLE_AUTHOR` | Upload and manage the author's own papers, including revising rejected submissions. |
| `ROLE_REVIEWER` | Review submitted papers and use author paper-management capabilities. Reviewer access is granted after administrator approval. |
| `ROLE_ADMIN` | Manage users and roles, review reviewer applications, administer papers, and inspect audit logs. |

Users can register as a standard user or author. A user who wants reviewer access submits a reviewer application from registration or their profile. An administrator reviews that application and can approve or reject it.

## Default administrator account

For local demonstration, the backend's `DataSeeder` creates an initial administrator account when an account with the configured administrator email does not already exist:

| Field | Default value |
|---|---|
| Email | `admin@gmail.com` |
| Password | `Admin@123` |

The password is encoded before it is stored in the database. The seeder also ensures that this account has the administrator role. These are demo credentials: change or replace them before exposing an instance beyond a local demonstration environment.

## Paper uploads

Paper submissions require a title, category, and an attached document. The upload form accepts PDF, DOC, and DOCX documents. The configured maximum file size and multipart request size are both 25 MB.

## API documentation

When the backend is running, Swagger UI is available at:

```text
http://localhost:8080/swagger-ui/index.html
```

## Common setup checks

- **Database connection errors:** Confirm that MySQL is running, `college_portal` exists, and the configured database username and password are correct.
- **Missing configuration values:** Confirm that `DB_USERNAME`, `DB_PASSWORD`, and `JWT_SECRET` are set, or that their placeholders have been replaced in `application.properties`.
- **JWT key errors:** Use a randomly generated signing secret with at least 32 bytes of data.
- **Frontend API errors:** Confirm that the backend is running at `http://localhost:8080`, which is the frontend's configured development proxy target.
- **Port already in use:** Stop the process using the required port or adjust the local service configuration.

## Notes

- `frontend/package-lock.json` is included so frontend dependencies can be installed reproducibly with `npm ci`.
- `backend/pom.xml` declares the backend dependencies and build configuration.
- `node_modules/` and Maven's generated `target/` directory are build artifacts and are not required in the repository.
- The included application configuration is intended to be customized for each local environment. Keep private credentials out of commits.
