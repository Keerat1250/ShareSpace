# ShareSpace frontend

React application for students and owners. Setup and run instructions are in the
[project README](../README.md). It needs the Java API running on port 7070.

| Folder | Contents |
|---|---|
| `src/api` | Every call to the Java API |
| `src/pages` | Screens: public, resources, student, owner, shared |
| `src/layouts`, `src/routes` | Page frames, routes and role protection |
| `src/components` | Reusable interface, animation and 3D pieces |
| `src/context`, `src/hooks`, `src/utils` | Login state, data loading, formatting, validation |

Checks, from this folder: `npm run lint` and `npm run build`.
