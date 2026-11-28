# Contributing to Alyospective Backend

Thank you for your interest in contributing to Alyospective Backend. We don't
know who you are, and what you are doing here, but okay, let's get started!

## The rules of our fighting club

1. **First rule:** every task must have a GitHub issue.
2. **Second rule:** branches must be created from an issue and include its ID,
   in lowercase kebab-case, for example: `feature/52-my-feature`,
   `fix/52-advisor-validation`, or `chore/52-ci-cleanup`.
3. **Third rule:** `main`  is protected — work goes through pull
   requests, not direct pushes.

## Commit standard

So you start developing, make your first commit, but what should you write in
the commit message? Here are a few rules.

**Format:** `<type>(<scope>): <description>`. The scope is optional.

```text
feat(user): add password reset by email
fix(project): reject a second advisor role
docs(api): describe forgot-password limits
refactor(common): move ErrorCode to the common module
test(task): cover double completion
build(deps): bump spring boot
```

### `<type>`

The kind of change the commit provides:

| Type       | When to use it                                                               |
| ---------- | ---------------------------------------------------------------------------- |
| `feat`     | A new feature (a new endpoint, a new rule, a new field)                      |
| `fix`      | A bug fix                                                                    |
| `docs`     | Documentation-only changes (README, ADR, `openapi.yaml` text/descriptions)     |
| `style`    | Changes that do not affect the meaning of the code (whitespace, formatting)  |
| `refactor` | A code change that neither fixes a bug nor adds a feature                    |
| `perf`     | A code change that improves performance                                      |
| `test`     | Adding missing tests or correcting existing tests                            |
| `build`    | Changes to the build system and dependencies (`build.gradle`, Docker, Compose)    |
| `ci`       | Changes to CI/CD configuration files and scripts                             |
| `chore`    | Other changes that don't modify source or test files                         |
| `revert`   | Reverts a previous commit                                                    |

Dependency updates go under `build(deps)`. When a feature or bugfix also
updates `openapi.yaml` schema or endpoints, use `feat(...)` or `fix(...)` for
the change rather than `docs`, keeping `docs(api)` for text and description
updates.

### `<scope>`

The place of the change. Use the lowercase module name, the same as the Java
package: `user`, `project`, `application`, `task`, `notification`, `common`.
For cross-cutting changes you can also use `api` (`openapi.yaml`), `db`
(Flyway migrations), `security`, `config`. If a commit touches several modules
or cross-cutting concerns without a single owner, omit the scope.

### `<description>`

A very short description of the change:

- use imperative, present tense: "change", not "changed" nor "changes";
- don't capitalize the first letter;
- no dot (`.`) at the end.

## Naming and project structure

### Build coordinates

| Property     | Value                 |
| ------------ | --------------------- |
| `groupId`    | `ru.alyospective`      |
| `artifactId` | `alyospective-backend` |
| Base package | `ru.alyospective`      |

The main class `AlyospectiveApplication` lives directly in `ru.alyospective`.
Spring Modulith treats every direct subpackage of that package as a module.

### Modules

One package per module: `common`, `user`, `project`, `application`, `task`,
`notification`. Module names align with database schemas and API tags.

A module may call only the modules below it (through a facade); the lower module
tells the upper one about itself with events, never with a call:

```text
notification -> project, user
application  -> project, user
task         -> project
project      -> user
common       <- everyone
```

### Inside a module

```text
ru.alyospective.project
├── ProjectFacade.java      <- public entry point for other modules
├── api/                    <- records of the facade (optional, see below)
├── event/                  <- events (optional, see below)
├── controller/             <- REST controllers and their request/response records
├── service/                <- use cases, transactions, permission checks
├── model/                  <- JPA entities, enums, domain rules
└── repository/             <- Spring Data repositories, native queries
```

- Everything lying **directly in the module package** is exposed as the
  module's root by default in Spring Modulith; keep internal implementations
  (`*FacadeImpl`) package-private or in internal/service packages where
  appropriate, and verify module boundaries with Spring Modulith tests
  (`ApplicationModules`).
- Everything in subpackages is internal to the module unless explicitly
  exposed as a named interface (`@NamedInterface`).
- While the module root has fewer than 8-10 types, keep the facade, its records
  and events right in the root. After that, move records to `api/` and events to
  `event/`, and add `package-info.java` with `@NamedInterface.
- `common` is an open module (`@ApplicationModule(type = Type.OPEN)`), so it may
  have subpackages.
- Never read another module's tables, neither via JPA nor via native SQL.

### Naming by package

**`controller`**

- Controllers: `<Resource>Controller` (`ProjectController`, `RoleController`).
  One controller per group of endpoints.
- Requests and responses: **match the schema names from `openapi.yaml`**
  (`CreateProjectRequest`, `ProjectDetails`). Code is written by hand, so equal
  names help catch drift from the contract.
- Entity to response conversion: `<Resource>Mapper` with `toDetails(...)`
  methods. Create a mapper when a response is assembled from multiple sources or
  non-trivial mapping logic.
- Keep request/response types in `controller/` while the package stays compact;
  extract a subpackage only if the package becomes cluttered.

**`service`**

- Services: `<Area>Service` (`ProjectService`, `MembershipService`,
  `CatalogService`). One public method per scenario, named with a verb:
  `publish`, `accept`, `complete`.
- Facade implementation: `ProjectFacadeImpl`; the `ProjectFacade` interface
  stays in the module root.
- Commands (input of a scenario) are records named with an imperative verb phrase
  and without a `Command` suffix: `CreateProject`, `OccupySlot`, `PublishProject`.
  Read parameters: `CatalogFilter`.

**`model`**

- Entities without the `Entity` suffix: `Project`, `ProjectRole`, `ProjectMember`.
- Enums: singular noun (`ProjectStatus`, `RoleKind`).
- State changes through methods (`project.publish(clock)`), not setters.
- Errors: one `DomainException(ErrorCode)` from `common`, not a class per error.

**`repository`**

- Spring Data interfaces: `<Entity>Repository`.
- Native catalog queries: a separate class `ProjectCatalogRepository` with
  `@Repository`.
- Result records of native queries: `<What>Row` (`CatalogRow`), so they are not
  mixed up with controller responses.

### General rules

- Singular for domain types and modules: `Project`, not `Projects`.
- Role suffixes are used on structural/transport/wiring types (`Controller`,
  `Service`, `Repository`, `Mapper`, `Request`, `Response`, `Facade`), while
  commands/queries use domain action/filter names without `Command`/`Query`
  suffixes (`CreateProject`, `OccupySlot`, `CatalogFilter`).
- Events are named in the past tense (`MemberLeft`, `TaskCompleted`), commands in
  the imperative (`OccupySlot`, `CreateProject`).
- Tests mirror the structure: unit and module tests `<Class>Test`, integration
  tests on Testcontainers `<Class>IT`.

### Database

- Every module owns its PostgreSQL schema matching the module name; entities
  declare it, for example: `@Table(name = "projects", schema = "project")` (or
  the module's schema name).
- Table and column names are `snake_case`; entity class names stay singular
  (`Project` -> `projects`), while table names may use plural nouns where
  standard in SQL (`projects`).
- Enums are stored as `text` with a `CHECK`, not as PostgreSQL `enum`.
- Migrations are Flyway files named `V<yyyyMMddHHmm>__<module>_<what>.sql`, for
  example `V202611131200__project_add_roles.sql`. The prefix names the owning
  module. Don't edit a migration that is already merged to `main`: add a new one.

### API contract

`openapi.yaml` is the source of truth, but code is not generated from it.
If you change an endpoint, a field or an error code, update `openapi.yaml` in
the same pull request and keep the class names aligned with the schema names.
