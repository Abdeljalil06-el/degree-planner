# Degree Planner

A JavaFX desktop application that plans a university degree from its **prerequisite graph**, stored in PostgreSQL.

An academic advisor enters the courses, their prerequisites and the degree programmes. The application then:
- checks that the prerequisites never form a cycle;
- finds the critical path;
- builds a semester-by-semester plan under a credit limit;
- audits each student's progress;
- answers "what if" questions, such as "what if I fail this course?", before anything happens.

**Project report:** [End_to_End_Java_Application_Report.pdf](docs/report/End_to_End_Java_Application_Report.pdf)

## Contents

- [Features](#features)
- [Getting started](#getting-started)
- [Running the application](#running-the-application)
- [Using the screens](#using-the-screens)
- [Usage: a guided tour with the sample programme](#usage-a-guided-tour-with-the-sample-programme)
- [Architecture](#architecture)
- [CI/CD and installers](#cicd-and-installers)
- [Project structure](#project-structure)
- [Authors](#authors)

## Features

- **Curriculum as a graph.** Courses, credits, and the terms each course is given in (autumn, spring or both).
  - Prerequisites can be plain ("ALGO needs PROG2") or **"one of"** ("PROJ needs ALGO or DB").
- **Cycle detection.** A prerequisite that would close a cycle is refused before anything is saved, and the cycle is shown: `Cycle: ALGO -> PROG1 -> PROG2 -> ALGO`.
- **Curriculum analysis.**
  - A valid order in which to take the courses (topological sort).
  - The minimum number of semesters.
  - The critical path, and the slack of every course.
- **Semester planning.** A plan under a credit limit per semester that respects the prerequisites and the offering terms.
  - The plan is shown with a lower bound that no plan can beat.
- **Plan editing.** Courses can be dragged to another semester. Every move is checked again and every broken rule is listed.
- **Degree audit.** The courses a student has completed, is taking, must retake and still needs, with the credits.
- **Graduation forecast and "what if" mode.** Fail or postpone courses, then compare the graduation term before and after.
  - Nothing is saved.
- **Export.** CSV that opens correctly in Excel, and PDF through the system's print dialog.
- **Installers.** A `.msi` for Windows and a `.deb` for Linux, built and published automatically.

## Getting started

### Requirements

- **Java 17** (JDK) and **Maven**.
- **PostgreSQL**: version 18 is the one used by the tests and the CI.
- **Docker**: optional, only to run the integration tests without installing a test database.

### 1. Create the database

In `psql`, as a PostgreSQL administrator:

```sql
CREATE USER degree_planner WITH PASSWORD 'choose-a-password';
CREATE DATABASE degree_planner OWNER degree_planner;
```

Or, with Docker:

```bash
docker run -d --name degree-planner-db -p 5432:5432 \
  -e POSTGRES_USER=degree_planner -e POSTGRES_PASSWORD=choose-a-password -e POSTGRES_DB=degree_planner \
  postgres:18
```

The tables are created by the application itself on its first start (Flyway migrations).

### 2. Tell the application where the database is

Copy the example settings file and put your password in the copy:

```bash
cp config/database.properties.example config/database.properties
```

```properties
db.url=jdbc:postgresql://localhost:5432/degree_planner
db.user=degree_planner
db.password=choose-a-password
```

`config/database.properties` is ignored by git: the password is never committed. When the application is installed with an installer, there is no project folder. It then reads `database.properties` from the `.degree-planner` folder in the user's home folder instead.

### 3. Run

```bash
mvn javafx:run
```

### 4. Load the sample programme (optional)

`samples/bsc-computer-science.sql` contains a three-year Bachelor of Science in Computer Science. It has 31 courses and 180 credits, with "one of" prerequisites, courses given in one term only, and two students. The catalogue also holds Physics I, which is not part of the programme but is one alternative of a "one of" requirement. Load it after the first start, once the tables exist:

```bash
psql -h localhost -U degree_planner -d degree_planner -f samples/bsc-computer-science.sql
```

It runs as one transaction and refuses to run twice.

## Running the application

### Two ways to start it

- **From the source code:** `mvn javafx:run` in the project folder. It reads `config/database.properties`.
- **Installed:** download the installer for your system from the project's **GitHub Releases** page. Both installers include their own Java runtime, so Java does not need to be installed. The installed application reads `database.properties` from the `.degree-planner` folder in your home folder; create that file with the three lines shown above.
  - **Windows** (`.msi`): you choose the installation folder. The installer adds a Start menu entry and a desktop shortcut. Installing a newer version replaces the old one.
  - **Linux** (`.deb`): install it with your package manager, for example `sudo apt install ./degree-planner_*.deb`. The application then appears in the **Education** menu.

### What happens at start-up

1. **The settings are read.** If no settings file is found, a dialog *"Degree Planner cannot start"* shows the exact file to create and the three lines to put in it. Then the application closes.
2. **The database is connected and brought up to date.** Flyway creates the tables on the first start and applies any newer migration on later starts.
   - If PostgreSQL is not running, or the user or password is wrong, the same dialog shows the database's own message. Then the application closes.
3. **The main window opens**, titled *Degree Planner*, with one tab per screen: Courses, Prerequisites, Programmes, Map, Analysis, Plan, Students.

### While it runs

- **Every tab reloads its data when it is opened**, so a course added in *Courses* appears right away in *Prerequisites*, *Plan* and the others.
- **The window never freezes.** Every database call and every computation runs on a background thread, and the screen is updated when the result arrives.
- **Mistakes are explained, not hidden.** An error opens a dialog whose title says what failed (*"Course not saved"*, *"Cycle refused"*, …) and whose text says why. For example:
  - *"Cycle: ALGO -> PROG1 -> PROG2 -> ALGO"*, followed by *"These courses would require each other, so the link was not saved."*;
  - a database refusal, followed by PostgreSQL's own message.
  - Input such as a credit limit that is not a whole number is checked before anything is sent to the database.
- **Deleting asks for confirmation first.**
  - Deleting a course also deletes every prerequisite link that mentions it.
  - A course or programme that students already use cannot be deleted.

When the window is closed, the background thread is stopped.

## Using the screens

| Screen | What it is for |
|--------|----------------|
| **Courses** | The course catalogue |
| **Prerequisites** | What each course requires |
| **Programmes** | The degree programmes and their courses |
| **Map** | The whole curriculum drawn as a graph |
| **Analysis** | Order, minimum duration, critical path and slack, without a credit limit |
| **Plan** | A semester plan under a credit limit, editable by drag and drop, exported as CSV or PDF |
| **Students** | Results, degree audit, graduation forecast and "what if" |

### Courses

A table of the courses (**Code**, **Name**, **Credits**, **Given in**), with a form below it.

- To add a course, fill in the code, name and credits, and tick **Autumn**, **Spring** or both. Then click **Save**.
- **Select a row** to copy the course into the form and edit it. Saving an existing code updates that course.
- **New** clears the form. **Delete** removes the selected course after confirmation.

### Prerequisites

The courses are listed on the left. On the right are the requirements of the selected course, one line per requirement:
- *"PROG1"* is a plain prerequisite;
- *"ALGO or DB"* is a "one of" requirement, where any one course of the line is enough.

To add a requirement, tick courses in **Add a requirement**: one course for a plain prerequisite, several for a "one of". Then click **Add requirement**. Each line has a **Remove** button.

A requirement that would create a cycle is refused and nothing is saved. The dialog shows the cycle.

### Programmes

The programmes are listed on the left. On the right are the selected programme's **code**, **name**, and the catalogue with a tick box for every course a student must pass. The **total of credits** follows the ticks as they change.

Use **New programme**, **Save programme** and **Delete programme**. Deleting a programme keeps its courses in the catalogue.

### Map

The prerequisite graph is drawn like a transit map:
- one **column per semester**: the earliest semester each course can be taken in;
- **a line for every requirement**: dashed when one course of a group is enough;
- the **critical path** as a thick orange line.

The summary at the top reads *"At least N semesters to graduate. The orange line is the critical path: … Delaying any of its courses delays graduation."* **Hover over a course** to highlight everything it depends on and dim the rest. The screen has no input: it always shows the current curriculum.

### Analysis

The curriculum without any credit limit:
- the **minimum duration**;
- the **critical path**;
- a **valid order** in which to take all the courses;
- a table of every course with its **slack** in semesters and its status, **critical** (slack 0, highlighted) or **can wait**.

### Plan

1. On the left, enter the **credit limit per semester** (30 by default), choose the **first semester** (autumn or spring), and tick the **courses already passed**.
2. Click **Make a plan**. The plan appears as **one card per semester**, each with its term, its credits and its courses. A dot marks the critical courses.
3. The summary compares the plan with the **lower bound**: *"Plan: N semesters. Lower bound: M."* It then says either *"No plan can be shorter."* or that this plan may not be the shortest.
4. **Drag a course** onto another semester, or onto the **New semester** card to take it later. Every move is checked again: the courses and semesters that break a rule are **outlined in red**, and every problem is listed below the plan.
5. **Export CSV** saves the plan to a file of your choice. **Export PDF** opens the print dialog: choose a PDF printer, such as *Microsoft Print to PDF* on Windows.

### Students

- **Left:** the students. **Add a student** with a number, name, programme and starting term.
- **Middle:** the **degree audit** of the selected student:
  - two progress bars, for credits completed and in progress;
  - the courses **completed**, **in progress**, **to retake** and **missing**;
  - the **expected graduation** term, computed with the **credit limit per semester** (30 by default). **Update** recomputes it after the limit is changed;
  - **Record a result** (course, year, term, and passed, failed or in progress), then **Save result**. The audit and the forecast update at once;
  - **Results so far**, in chronological order.
- **Right: "What if".**
  - Tick the courses the student might **fail** (only courses in progress are offered) or **postpone** (only courses still missing are offered), then click **Show the effect**.
  - You see the graduation term before and after, for example *"Graduation moves 2 terms later."*, and the courses that move.
  - Nothing is saved.

## Usage: a guided tour with the sample programme

1. **Courses** and **Prerequisites**: browse the 32 courses of the catalogue.
   - Select a course to see what it needs.
   - Try to add a requirement that closes a cycle: it is refused, and the cycle is shown.
2. **Programmes**: `BSC-CS` requires 31 of them, 180 credits in total.
3. **Map**: the whole curriculum at a glance. Hover over a course to highlight everything it depends on.
4. **Analysis**: the minimum number of semesters without a credit limit, the critical path, and the slack of every course. Critical courses are highlighted.
5. **Plan**: enter a credit limit (30 by default) and the first term, tick the courses already passed, then click **Make a plan**.
   - Drag a course to an earlier semester: the semester is outlined in red, and the broken rule is listed below the plan (prerequisite, term or credit limit).
   - **Export CSV** saves the plan for Excel. **Export PDF** opens the print dialog: choose a PDF printer.
6. **Students**: select **Omar Haddad**. His first semester (autumn 2026) is in progress, and he is forecast to graduate in **spring 2029**.
   - In the "what if" panel, tick **CS101** under *The student fails* and click **Show the effect**.
   - CS101 is given in autumn only, and other courses need it, so graduation moves to **spring 2030**.
   - Nothing is saved.

## Architecture

A layered architecture: each layer only uses the layers below it.

```
 ui            JavaFX screens: one View and one Controller per screen
  │
 service       PlannerService, ProgrammeService, StudentService: the only entry points of the screens
  │     ╲
  │      algorithm   cycle detection, topological sort, critical path, scheduler, audit, forecast, validation
  │      ╱
 domain        Course, PrerequisiteGraph, Programme, Student, Enrolment, ...   (plain Java, no dependency)
  │
 persistence   one DAO interface per table group, implemented with JDBC; Flyway migrations
  │
 PostgreSQL
```

- `export` writes plans as CSV. It uses the service and algorithm results, and nothing uses it except the Plan screen.
- `App` and `AppContext` start the application and create the objects.
- The services are the application's API. Every screen goes through them, and they are tested without a database or a screen. The application is a desktop program, so there is no web API.


## CI/CD and installers

Every push runs the **CircleCI** pipeline (`.circleci/config.yml`):

```
unit tests ─┐
            ├─► coverage (merged, ≥ 90 %) ─► Linux installer (.deb) ───┐
integration ┘                                Windows installer (.msi) ─┴─► publish on GitHub Releases
tests (2 containers, PostgreSQL 18)
```

- The tests and the coverage check run on **every branch**.
- The installers are built on `main` and on version tags.
- A push to `main` replaces the **"latest"** pre-release on GitHub. A tag `v1.2.3` creates the release **Degree Planner 1.2.3**.
- Each release contains both installers and the sample programme.

The installers are made with `jpackage` and include their own Java runtime, so nothing else needs to be installed. To build one locally:

```bash
packaging/build-installer.sh 1.0.0                          # Linux: needs dpkg-deb and fakeroot
powershell -File packaging\build-installer.ps1 -Version 1.0.0   # Windows: needs the WiX Toolset 3
```

## Project structure

```
src/main/java/com/degreeplanner/
  domain/        Course, Term, PrerequisiteGraph, Programme, Student, Enrolment, ...
  algorithm/     CycleDetector, TopologicalSorter, CriticalPathCalculator, SemesterScheduler,
                 DegreeAuditor, GraduationForecaster, PlanValidator, and their results
  service/       PlannerService, ProgrammeService, StudentService
  persistence/   DAO interfaces, JDBC implementations, DatabaseConfig, DatabaseMigrator
  export/        Csv, PlanCsvExporter
  ui/            one View and one Controller per screen, TaskRunner, ...
  App.java, AppContext.java, Launcher.java, Settings.java
src/main/resources/db/migration/   Flyway migrations V1 to V3
src/test/java/                     unit tests (*Test), integration tests (*IT), in-memory fakes
docs/report/                       the project report (PDF)
samples/                           the sample programme (SQL)
packaging/                         installer and release scripts
config/                            example database settings
.circleci/                         the CI/CD pipeline
```

## Authors

- Oussama EL Hilali
- Abdeljalil El Achehab
