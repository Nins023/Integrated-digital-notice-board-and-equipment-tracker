# Campus Hub: Integrated Digital Notice Board and Equipment Tracker

Campus Hub is a web app for a school campus. Faculty post events and found items, students read the notice board and check which equipment they can borrow, and administrators approve new accounts and posts and manage the equipment list.

# Contribution
Markangelo Geraldez:
Role - Fullstack & UI/UX

Niño De Dios:
Role - 2nd dev, PM & Scrum 

Edgar Camu:
Role - UI/UX

Jebb Gelilang:
Role - Docs

Kyla Trinidad & Miguela Vistar:
Role - QA

Jared Sales:
Role - PM

## Table of Contents

1. [Target Audience](#target-audience)
2. [Features](#features)
3. [Tech Stack](#tech-stack)
4. [Prerequisites](#prerequisites)
5. [Installation and Setup](#installation-and-setup)
6. [Usage](#usage)
7. [Troubleshooting](#troubleshooting)

## Target Audience

| User | What they use Campus Hub for |
| --- | --- |
| **Students** | Read approved events and found-item notices, and check which equipment is available to borrow. |
| **Faculty** | Submit events and found items to appear on the notice board, and track whether each post was approved or rejected. |
| **Administrators** | Approve or reject new accounts, review faculty posts before they go public, and manage the equipment list. |

## Features

**Accounts and sign-in**
- Self-registration where the person chooses their account type (Student or Faculty).
- New accounts stay pending until an administrator approves them. Rejected accounts see the reason when they try to sign in.
- Sign-in checks the username, the password, and the account type selected on the login page, so a student cannot enter through the faculty option.
- Passwords are stored as BCrypt hashes, never as plain text.
- Each role is sent to its own dashboard after signing in. Administrator pages and actions are blocked for everyone else.

**Notice board**
- Faculty submit "Upcoming event" and "Found item" posts with a date, location and details.
- Posts appear on the student notice board only after an administrator approves them.
- Rejected posts keep the administrator's reason so faculty can fix and resubmit.

**Equipment tracker**
- Students can see each item's category, pick-up location, quantity available, notes and maintenance status.
- Administrators can add, edit and delete equipment, update stock, and mark an item as under maintenance or back in service.

**Admin dashboard**
- Summary counts for accounts waiting for review and for posts that are pending, approved or rejected.
- Separate Pending, Approved and Rejected tabs for accounts and for posts, with search on posts.
- Sample data is created automatically on first run so the app can be tried right away.

## Tech Stack

| Component | Technology |
| --- | --- |
| **Language** | Java 17 or newer (backend), JavaScript, HTML5 and CSS3 (frontend) |
| **Backend framework** | Spring Boot (Spring Web, Spring Data JPA, Spring Security crypto for BCrypt) |
| **UI** | Static HTML, CSS and vanilla JavaScript pages served by Spring Boot, with no frontend framework |
| **Build tool** | Maven |
| **Database** | Relational database accessed through JPA/Hibernate. The connection is set in `application.properties`, for example MySQL or the in-memory H2 database for quick testing. |

## Prerequisites

| Tool | Purpose |
| --- | --- |
| **JDK 17 or newer** | Compiles and runs the Spring Boot backend. |
| **Maven 3.8 or newer** (or the included `mvnw` wrapper) | Downloads dependencies, builds and runs the project. |
| **A database** (MySQL, or H2 for testing) | Stores users, posts and equipment. |
| **Git** | Clones the repository and pushes changes. |
| **A modern web browser** (Chrome, Edge, Firefox) | Opens the app's pages. |
| **An IDE** such as IntelliJ IDEA, VS Code or Eclipse (optional) | Makes editing and running the project easier. |

## Installation and Setup

1. **Clone the repository**

   ```bash
   git clone https://github.com/Nins023/Integrated-digital-notice-board-and-equipment-tracker.git
   cd Integrated-digital-notice-board-and-equipment-tracker
   ```

2. **Create the database** (skip this step if you use H2). For MySQL:

   ```sql
   CREATE DATABASE campus_hub;
   ```

3. **Configure the app.** Open `src/main/resources/application.properties` and set your database details. Example for MySQL:

   ```properties
   spring.datasource.url=jdbc:mysql://localhost:3306/campus_hub
   spring.datasource.username=your_username
   spring.datasource.password=your_password
   spring.jpa.hibernate.ddl-auto=update

   # Lets the pages show messages such as "Your account is waiting for admin approval."
   server.error.include-message=always
   ```

   Do not commit real passwords to a public repository.

4. **Run the app**

   ```bash
   mvn spring-boot:run
   ```

   On Windows you can use `mvnw.cmd spring-boot:run`, and on macOS or Linux `./mvnw spring-boot:run`.

5. **Open the app** at <http://localhost:8080/login.html>.

On the first run the data seeder creates sample accounts, posts and equipment. The console prints `CAMPUS HUB DATA SEEDER COMPLETED` when it finishes.

**Sample accounts**

| Role | Username | Password | Status |
| --- | --- | --- | --- |
| Administrator | `admin01` | `Admin123!` | Approved |
| Student | `student01` | `Student123!` | Approved |
| Faculty | `faculty01` | set in `DataSeeder.java` | Approved |
| Student | `student02` | `Student123!` | Pending, for testing approval |
| Faculty | `faculty03` | `Faculty123!` | Pending, for testing approval |

These are for development only. Change or remove them before using the app for real.

## Usage

### Create an account
1. On the login page, choose **Create an account**.
2. Pick **Student** or **Faculty**, enter a username and a password of at least 8 characters, and submit.
3. Wait for an administrator to approve the account. Until then, signing in shows a "waiting for approval" message.

### Sign in
1. Open the login page, select the same account type you registered with, and enter your username and password.
2. You are sent to your dashboard. Choosing the wrong account type is refused.

### As a student
- Read approved events and found-item notices on the notice board.
- Check the equipment list to see what is available, where to collect it, and whether it is under maintenance.

### As faculty
- Submit an event or found item with a title, date, location and details.
- Check whether your post is pending, approved or rejected, and read the reason if it was rejected.

### As an administrator
1. Sign in and open the admin dashboard.
2. **Account requests:** open the Pending tab, then **Approve** or **Reject** each account. A rejection reason is shown to the person when they try to sign in.
3. **Faculty posts:** review each pending post and approve it to publish it on the notice board, or reject it with a reason.
4. **Equipment:** use **Add equipment** to create an item. Use **Edit** to change details or stock, **Mark for maintenance** to take an item out of circulation, and **Delete** to remove it.

## Troubleshooting

| Problem | Possible fix |
| --- | --- |
| The app won't start and shows a database connection error | Check that the database is running, that the database name exists, and that the URL, username and password in `application.properties` are correct. |
| "release version 17 not supported" or a similar Java error | Install JDK 17 or newer and make sure `java -version` and `mvn -version` both show it. |
| Port 8080 is already in use | Stop the other program using it, or add `server.port=8081` to `application.properties` and open the app on that port. |
| Startup fails with "No property createdAt found" or a "Cannot find symbol" error | The `User` class is missing a field or getter used by the approval feature. Make sure it has `status`, `createdAt`, `reviewedAt`, `reviewedBy` and `rejectionReason`, each with a getter and setter. |
| Sign-in says "Your account request was rejected" for a seeded account | The account was created before approval existed and has no status. Restart the app so the seeder approves it, or run `UPDATE users SET status = 'APPROVED' WHERE status IS NULL;` using your actual table name. |
| Sign-in says "Your account is waiting for admin approval" | This is expected for new accounts. Sign in as `admin01` and approve the account from the dashboard. |
| Sign-in says "This is not a faculty account" (or student) | The account type selected on the login page doesn't match the account. Choose the type you registered with. |
| Sign-in says "The server did not provide a dashboard destination" | The login page can't find the redirect field in the login response. Check that `AuthController` returns a field the login script reads, and that the dashboard paths in it match your real page names. |
| After signing in you get a 404 page | The dashboard path for that role in `AuthController` points to a page that doesn't exist. Fix the file name. |
| A new account doesn't appear under Account requests | Replace all three dashboard files together (`admin-dashboard.html`, `.js` and `.css`) and hard refresh with Ctrl+F5. Make sure you signed in as an administrator, and check the browser's network tab for errors on `/api/admin/accounts`. |
| Error messages on pages are generic, such as "Something went wrong" | Add `server.error.include-message=always` to `application.properties` and restart. |
| The admin dashboard sends you back to the login page | Your session has expired, or you are not signed in as an administrator. Sign in again with an admin account. |
| Sample data is missing | The seeder only fills empty tables. If a table already has rows, it skips them. Clear the tables or use a fresh database, then restart. |
| Pushing the project to GitHub fails with "Something went really wrong" | The browser uploader has file-count and size limits. Use GitHub Desktop or `git push` instead, and add a `.gitignore` that excludes `target/` and `.idea/`. |
