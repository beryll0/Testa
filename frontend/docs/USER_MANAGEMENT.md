# User management: API contract for the backend

The frontend page `/users` (src/pages/Users.tsx) is built against these routes. They are implemented
in the mock API (`src/mock.ts`); the Java backend should provide the same behaviour so that
`api()` in `src/lib.tsx` can be pointed at it without UI changes.

## Who may manage users

There is no global admin role. A user who is **Project Manager of at least one project** may manage
users. The frontend only hides the controls (`isAdmin` in `src/lib.tsx`); the backend must enforce
this and return `403` otherwise. If the team later adds a real admin role, only `requireAdmin` in the
mock and `isAdmin` in `lib.tsx` need to change.

## Routes

| Method and path | Who | Body | Result |
| --- | --- | --- | --- |
| `GET /api/users` | any signed-in user | | `[{id, name, email, active}]`. Used for the member picker. |
| `GET /api/admin/users` | admin | | Same plus `projects: [{id, name, role}]` per user. |
| `POST /api/users` | admin | `{name, email}` | The created user (`active: true`). |
| `POST /api/users/{id}/deactivate` | admin | | The updated user. |
| `POST /api/users/{id}/activate` | admin | | The updated user. |
| `POST /api/auth/login` | public | `{email, password}` | `{id}`, or an error if the account is deactivated. |

## Rules the UI relies on

- `name` is required. `email` must be a valid address and unique, compared case-insensitively.
- A deactivated user cannot sign in, and every API call made with their session fails. The frontend
  then returns to the sign-in page.
- Deactivation keeps memberships and test history (runs still show who executed them). It is not a delete.
- You cannot deactivate yourself.
- You cannot deactivate the only active Project Manager of any project. The error names the project.
- Deactivated users cannot be added to a project (`POST /projects/{id}/members` fails).
- A newly created user has no projects. They sign in and see an explanation until a Project Manager adds them.
- Passwords: the mock accepts one shared demo password. The real backend decides how the first
  password is set (invite email, temporary password, SSO). The UI has no password field yet.
- Error responses carry a human-readable `message`; the UI shows it as is.
