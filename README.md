# Volunteer Management System

## Overview

This project extends an existing volunteer management platform (HumanaEthica), introducing support for **shift-based activity management**.

The system connects social institutions with volunteers, allowing institutions to create activities and volunteers to enroll and participate.

The project is divided into **two distinct development phases**, each built on a different codebase.

---

## Development Process (Agile)

The project follows an **Agile development workflow**, with:

- task decomposition into small increments
- issue-based development
- feature branches per task
- merge requests with peer review
- continuous integration (stable main branch)
- use of boards (backlog → in progress → review → done)

Each task includes:
- implementation
- automated tests
- update of delivery reports

Commits follow the **Conventional Commits** standard.

This workflow ensures:
- continuous validation
- incremental delivery
- code quality and collaboration :contentReference[oaicite:2]{index=2}

---

## Project Structure

### Phase 1 — Backend Refactoring & Domain Extension

In the first phase, the backend is extended to support a new domain concept: **Shift**.

#### Key changes:

- Introduction of the `Shift` entity
- Refactoring of the domain model:
  - Activity → Shift → Enrollment → Participation
- Implementation of domain invariants:
  - shift capacity constraints
  - non-overlapping shifts
  - consistency between shifts and activities
- Extension of service layer and REST APIs:
  - create shift
  - list shifts per activity
- Integration with existing business logic

#### Testing:

- Unit tests (domain)
- Service tests
- Web-layer tests

Focus: **domain modeling, correctness, and backend consistency**

---

### Phase 2 — Frontend Development & Full Integration

The second phase is developed on top of a **different base codebase**, already including a reference backend implementation.

The focus shifts to **frontend development and end-to-end interaction**.

#### Key features:

- UI for managing activity shifts
- Shift creation dialogs with validation
- Listing and navigation of shifts
- Multi-selection of shifts during enrollment
- Updated participation workflows

#### Validation:

- enforcement of domain constraints at UI level
- prevention of invalid user interactions

#### Testing:

- End-to-end tests using Cypress
- validation of complete user flows
- regression testing

---

## Architecture

The system follows a **full-stack layered architecture**:

- **Backend**
  - Spring Boot (Java)
  - domain model and business logic
  - REST API

- **Frontend**
  - Vue.js
  - component-based UI
  - API integration

---