# Project guidance

## Learning context

SQL Lab is a third-semester student project. Code should be easy to read in small pieces and explain to another student. Prefer descriptive names, explicit control flow, and standard Java patterns over clever or compressed code.

## Architecture

- `edu.sqllab.SqlLabApp` builds the JavaFX interface and coordinates user actions.
- `edu.sqllab.data` contains SQLite setup, SQL execution and validation, schema inspection, repositories, and simple data records.
- `PracticeDatabase` is the database students query. `AppDatabase` stores labs and query history. Keep that boundary intact.
- Add a class or abstraction only when it gives one clear responsibility or removes meaningful duplication.

## Java and dependencies

- Prefer Java 21 APIs, JavaFX, JDBC, and the dependencies already in `pom.xml`.
- Use third-party libraries only when they materially reduce custom code without hiding concepts students should understand. Do not add a dependency just to save a few lines.
- Prefer typed records and readable SQL text blocks over `Object[]`, delimiter-encoded data, reflection, or dense one-liners.
- Keep SQL validation and database separation explicit; do not trade safety for shorter code.

## Verification

Run `.\test.ps1` after Java changes. Keep tests focused on behavior and preserve existing database contents and query behavior during refactors.
