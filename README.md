# SQL Lab

SQL Lab is a local JavaFX SQL practice environment backed by SQLite. It includes a University sample database, guided labs, a schema explorer, and persistent query history.

## Requirements

The project keeps Java 21, Maven, and downloaded Maven dependencies in `.tools` and `.m2` within this folder. Run the scripts from PowerShell; no database server is needed.

## Architecture

- `edu.sqllab.SqlLabApp` starts JavaFX, builds the workbench, and coordinates user actions.
- `edu.sqllab.data` contains the SQLite databases, JDBC connections, SQL validation and execution, schema catalog, lab/history repository, and data records.
- `PracticeDatabase` stores the database students query. `AppDatabase` stores labs and query history. `SqlExecutionService` only executes student SQL against the practice database.
- The project uses Java 21, JavaFX, and JDBC directly so the UI and database flow stay visible and teachable; it avoids an ORM or server.

## Run

```powershell
.\run.ps1
```

The first run downloads Maven dependencies into `.m2`. The app creates `data\practice.db` and `data\sql-lab.db`; these files persist between launches.

## Lab curriculum

The 14 labs follow the topics in `DBMS-Lab.pdf`. The PDF includes detailed material through Lab 10; Labs 11-14 appear in its table of contents, so their exercises are built from those listed topics. The manual's MySQL setup and examples are adapted to the app's local SQLite database and University sample data.

On the first launch after this curriculum update, the app replaces its built-in lab and exercise content while retaining query history.

## Test

```powershell
.\test.ps1
```

Queries run against the practice database only. Application labs and query history are stored separately and are not exposed to student SQL.

Query results display up to 1,000 rows; use `LIMIT` to narrow large results, or cancel a running query from the top bar. The Database tab refreshes its schema when opened; after creating or changing tables while it is already open, select **Refresh schema**.

To discard practice changes and restore the original University sample data, use **Restore sample database** in the Database tab and confirm the warning. This removes practice tables, views, triggers, and data changes; labs and query history are kept.
"# sql-editor" 
