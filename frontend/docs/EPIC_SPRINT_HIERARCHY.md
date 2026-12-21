# Epic, requirement and sprint hierarchy

```
Project
 ├─ Epic          (start_date, end_date)
 │   └─ Requirement  (epic_id, sprint_id — optional)
 └─ Sprint        (start_date, end_date)
```

An epic is the larger block of work: it belongs to the project and has a date range. A requirement belongs to one epic
and is planned into at most one sprint (`sprint_id`, `null` = not planned yet).

## Rules (enforced by the backend, mirrored in the UI)

- An epic's date range must cover every sprint that delivers one of its requirements.
  - Planning a requirement into a sprint (`POST /projects/{id}/requirements`, `PUT /requirements/{id}`) fails with
    `400` unless the sprint's dates are inside the epic's dates.
  - Changing an epic's dates (`PUT /epics/{id}`) fails with `409` if a sprint that already delivers one of its
    requirements would fall outside.
  - Changing a sprint's dates (`PUT /sprints/{id}`) fails with `409` if it would leave the date range of an epic whose
    requirements it delivers.
- A sprint that still has requirements cannot be deleted (`409`). Move or remove them first.
- `end_date` cannot be before `start_date`.

## API changes

| Endpoint | Change |
| --- | --- |
| `POST /projects/{id}/epics`, `PUT /epics/{id}` | body is `title`, `description`, `start_date`, `end_date`; `sprint_id` is gone |
| epic JSON | `id, project_id, code, title, description, start_date, end_date` (no `sprint_id`) |
| `POST /projects/{id}/requirements` | optional `sprint_id` |
| `PUT /requirements/{id}` | optional `sprint_id`; `null` or missing takes the requirement out of its sprint, so always send the current value |
| requirement JSON | adds `sprint_id` |

Error responses from deliberate `ResponseStatusException`s now carry a `message` field (`ApiExceptionHandler`), so the
UI can show why a request was refused.

## Existing databases

`LegacyHierarchyMigration` runs on startup. When the old `epics.sprint_id` column exists it gives every epic its old
sprint's project and dates, plans each requirement into its epic's old sprint, and drops the column. A fresh database
skips it. The migration only runs once because it drops the column it keys on.
