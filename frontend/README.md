# Testa — frontend

React + TypeScript + Vite + Tailwind. Data is mocked in `src/mock.ts` and persisted to localStorage
(same routes, role checks and derived statuses a real API would have). To connect a backend later, replace the body of `api()` in `src/lib.tsx` with `fetch`.

    npm install && npm run dev        # http://localhost:5173
    npm run build                     # production build in dist/
    docker build -t testa-frontend . && docker run -p 3000:80 testa-frontend

Demo accounts can sign in with their email and the shared mock password `password123`:

- Alex Morgan — `alex@testa.dev` (Project Manager on CloudCommerce)
- Dana Lee — `dana@testa.dev` (Developer)
- Sam Rivera — `sam@testa.dev` (QA Analyst)

The login screen can prefill any mock account. Authentication is local demo behavior, not production security. "Reset demo data" on the login screen restores the seed.

## Editing
Project Managers can edit the project (Project page), add and remove members, edit sprints, epics and requirements, and delete epics and requirements (with confirmation). A project must keep at least one Project Manager. Other roles don't see these controls and the mock API rejects the calls.

## AI insights
The Overview shows a Project insights panel. No model is connected: it runs on a rule-based preview. To connect a model see `docs/AI_INTEGRATION.md`.
