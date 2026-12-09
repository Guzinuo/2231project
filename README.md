# NexusMind

A Java full-stack academic literature reading and knowledge management application.

## Technology
- Java 21
- Spring Boot 3.4.4
- Vaadin 24.6.10
- Spring Data JPA + H2 file database
- Maven

## Requirements
Install JDK 21 and Maven 3.9+.

## Run
From the project root:

```bash
mvn spring-boot:run
```

Open http://localhost:8080 in your browser.

The first startup creates local H2 database files under `data/` and inserts demo records. The `data/` directory is intentionally excluded from Git.

## Main routes
- `/` Dashboard
- `/papers` Papers / PDF placeholder
- `/notes` Notes placeholder
- `/graph` Knowledge Graph placeholder

## Shared data model
- `Paper`: literature metadata and PDF/text storage fields.
- `Note`: Markdown note content, optionally associated with a paper.
- `NoteLink`: directed link from one note to another.

Before other members build on these entities, confirm the field names and relationships together. Any schema change should be communicated and committed on the shared main branch.

## Git collaboration
- `main`: integrated, runnable version only.
- Each member works on a feature branch: `feature/member-b-pdf`, `feature/member-c-notes`, `feature/member-d-graph`.
- Pull the latest `main` before starting and before opening a merge request.
- Use small commits with descriptive messages, e.g. `feat: add PDF upload view`.
- Do not commit `data/`, uploaded PDFs, `target/`, or IDE-specific files.
- Do not rename shared entities or fields without team agreement.

## Current status
Member A starter skeleton, shared entities/repositories, demo data, navigation and Dashboard are scaffolded. PDF, Notes editing and Graph visualization are integration placeholders.
