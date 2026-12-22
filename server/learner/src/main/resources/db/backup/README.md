# Database backups

| file | what |
| ---- | ---- |
| `learner_db_YYYYMMDD.sql` | full dump — schema **and** data, restorable as-is |
| `schema_current.sql` | schema only, no data. A readable snapshot of the current structure |

Both produced with `pg_dump --no-owner --no-privileges`, so they restore under
whatever role you connect as rather than requiring `myuser` to exist.

## Taking a backup

**Run `pg_dump` inside the container, not from the host.** The compose service is
PostgreSQL 18.x and a Homebrew client is typically 14.x, which refuses to dump a
newer server outright. Version mismatch is the first thing to check if a dump
fails.

```sh
STAMP=$(date +%Y%m%d)
docker exec -e PGPASSWORD=secret learner-postgres-1 \
  pg_dump -U myuser -d learner_db --no-owner --no-privileges \
  > src/main/resources/db/backup/learner_db_${STAMP}.sql

docker exec -e PGPASSWORD=secret learner-postgres-1 \
  pg_dump -U myuser -d learner_db --schema-only --no-owner --no-privileges \
  > src/main/resources/db/backup/schema_current.sql
```

## Restoring

```sh
docker exec -e PGPASSWORD=secret learner-postgres-1 \
  psql -U myuser -d postgres -c 'CREATE DATABASE learner_db OWNER myuser'
docker exec -i -e PGPASSWORD=secret learner-postgres-1 \
  psql -U myuser -d learner_db -v ON_ERROR_STOP=1 < learner_db_YYYYMMDD.sql
```

Restore into a **fresh, empty** database. These dumps carry no `DROP`
statements, so loading one over an existing database produces duplicate-key
errors rather than a clean replacement.

## Why `databasechangelog` is in the dump, and must stay

A full dump includes Liquibase's `databasechangelog` (11 rows here), and that is
load-bearing: it is the only record of which changesets have run. Restore the
data **without** it and Liquibase re-runs every changeset against a database
that already has them — changeset 001's `MARK_RAN` precondition would spare the
baseline, but 002 onward would re-execute. Never filter these two tables out of
a backup.

## What this snapshot contains

Taken 2026-12-22, after changesets 001–010:

```
lexeme 5792 · word_form 16270 · translation 3001
list 205 (204 catalog + the base-3000 fixture at id 9999) · list_item 6822
lexeme_exercise_eligibility 3001 (curated, sv/en) · exercise_kind 6 · citation_form 9
account 1 · user_list, list_progress, list_progress_kind, attempt, sessions: 0
```

Verified by restoring into a scratch database and comparing row counts, the
`lexeme_eligibility_v` view and all 29 foreign keys.

## A caveat about this location

`src/main/resources/` is packaged into the application JAR, so a 1.1 MB dump
ships inside every build. The other files under `db/` belong there because the
app loads them from the classpath; a backup does not. If build size matters,
move this directory outside `src/` or exclude it from the resources set — the
dumps are reference artifacts, not application resources.
