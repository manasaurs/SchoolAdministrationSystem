# School Administration Management System (SAMS)

A desktop School Administration Management System built with **Java 17**, **Java Swing (FlatLaf)**, **JDBC (`PreparedStatement`)**, and **MySQL** following a clean **Layered MVC Architecture**.

---

## 1. Project Structure

```text
SchoolAdministrationSystem/
├── database/
│   └── school_management.sql          # Full MySQL schema (28+ tables) & core seed data
├── docs/
│   ├── ARCHITECTURE.md                # Layered MVC & JDBC transaction architecture
│   └── TESTING.md                     # Test plan & verification checklist
├── src/
│   ├── main/
│   │   ├── java/com/school/
│   │   │   ├── config/                # AppConfig (external props/env) & DBConnection (ThreadLocal Tx)
│   │   │   ├── controller/            # LoginController, DashboardController
│   │   │   ├── dao/                   # Parameterized JDBC DAOs
│   │   │   ├── model/                 # Domain POJOs
│   │   │   ├── service/               # Business logic, RBAC, Validation, PDF/Excel Reports
│   │   │   ├── util/                  # PasswordUtil (BCrypt), SessionManager, SampleDataSeeder
│   │   │   ├── view/                  # Swing UI Frames, Panels, Charts, Theme
│   │   │   └── Main.java              # Application entry point
│   │   └── resources/
│   │       ├── application.properties.example
│   │       └── application.properties
│   └── test/java/com/school/
│       └── SamsUnitTest.java          # JUnit 5 tests
└── pom.xml
```

---

## 2. Setup & Installation

### Prerequisites
- **JDK 17+**
- **Maven 3.8+**
- **MySQL 8.0+** (or MySQL Workbench)

### Step 1: Initialize the MySQL Database
Run `database/school_management.sql` in MySQL Workbench or MySQL CLI:
```sql
SOURCE database/school_management.sql;
```
This creates `school_management_db` with all **28 required tables**, foreign keys, unique constraints, indexes, and initial lookup data (`roles`, `classes`, `academic_years`, `fee_categories`, `grade_scales`, `system_settings`, `subjects`).

### Step 2: Configure External Database Credentials
Never commit real passwords in source code. Configure credentials in one of two ways:
1. Edit `src/main/resources/application.properties` (or place a copy at `config/application.properties` next to the JAR):
   ```properties
   db.url=jdbc:mysql://localhost:3306/school_management_db?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.username=root
   db.password=YOUR_MYSQL_PASSWORD
   ```
2. Or set environment variables:
   - `SAMS_DB_URL`
   - `SAMS_DB_USER`
   - `SAMS_DB_PASSWORD`

### Step 3: Seed Sample Records (Optional but Recommended)
Run the idempotent sample seeder (creates default BCrypt-hashed users plus sample teachers, sections, students, fee structures, books, vehicles, routes, and events):
```bash
mvn compile exec:java -Dexec.mainClass="com.school.util.SampleDataSeeder"
```
*(Note: Even without running the seeder manually, `Main.java` automatically seeds the 3 default role accounts if the `users` table is empty on startup.)*

### Step 4: Build & Run
```bash
mvn clean package
mvn exec:java -Dexec.mainClass="com.school.Main"
```
Or run the shaded executable JAR:
```bash
java -jar target/school-administration-system-1.0.0.jar
```

---

## 3. Sample Login Credentials

| Role | Username | Password | Access Scope |
|---|---|---|---|
| **Administrator** | `admin` | `Admin@123` | Full system access (all 13 modules, user management, settings, audit logs) |
| **Teacher** | `teacher1` | `Teacher@123` | Dashboard, students, faculty/subjects, attendance, examinations, timetable, library, reports |
| **Accountant** | `accountant1` | `Accountant@123` | Dashboard, fee management & receipts, pending fees, transport fees, financial reports |

---

## 4. Running Tests
```bash
mvn test
```
See [docs/TESTING.md](docs/TESTING.md) for the complete test matrix covering connectivity, authentication, RBAC, CRUD modules, transactions, and exports.
