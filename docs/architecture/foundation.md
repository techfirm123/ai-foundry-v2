
# AI Foundry V2 — Foundation Architecture

## Purpose

AI Foundry is a personal-first, local-first platform for building and
operating intelligent applications.

It provides reusable AI infrastructure. Applications built on the
platform own their domain logic, business data, and user experience.

## Initial applications

### AgentVerse

The flagship AI workforce application.

It will eventually provide:
- Organisation and workforce management
- Agent identities and responsibilities
- Missions and deliverables
- Knowledge management
- Environment and simulation experiences

### Foundry Studio

The platform engineering and administration workspace.

It will eventually provide:
- Model configuration
- Agent definition and inspection
- Execution observability
- Tool and capability configuration
- Governance and policy management

Studio is not required for applications to use Foundry.

## Runtime

The initial runtime is a local Spring Boot application.

- Java 21
- Spring Boot 4.2.1
- Gradle multi-project build
- Loopback-only HTTP binding by default
- React applications served as static resources in the packaged runtime

The runtime is the composition root. It assembles platform modules,
infrastructure adapters, and application modules.

No platform or application module may depend on the runtime.

## Frontend

- React
- TypeScript strict mode
- Vite
- pnpm workspace
- Shared design tokens and UI package

AgentVerse and Studio are separate applications. They share
presentation primitives but do not share domain ownership.

## Development

Vite serves each application independently during development.
The Vite development servers proxy `/api` requests to the Spring
Boot runtime.

The packaged runtime serves:
- `/agentverse/`
- `/studio/`
- `/api/v1/`

## Backend module architecture

AI Foundry uses a modular monolith.

Gradle modules represent meaningful capability and ownership
boundaries. We will introduce modules when their responsibilities
are implemented rather than creating empty modules for every
planned capability.

### Architectural layers

Backend capability modules follow these package conventions:

```text
<module-root>/
  api/
  domain/
    model/
    event/
    policy/
    exception/
  application/
    command/
    query/
    service/
    handler/
  port/
    in/
    out/
  adapter/
    persistence/
    external/
```

Not every module must contain every package.

Responsibilities:

- `api`: public transport interfaces such as REST controllers.
- `domain`: business concepts, invariants, and domain behaviour.
- `application`: use cases and orchestration of domain behaviour.
- `port.in`: inbound application contracts.
- `port.out`: interfaces required from external capabilities.
- `adapter`: implementations of ports and framework integrations.

Infrastructure implementations should live in infrastructure
modules where they are shared or independently owned, rather than
being placed arbitrarily inside domain modules.

### Dependency rules

1. Domain must not depend on application, API, adapters, or frameworks.
2. Application must not depend on adapter implementations.
3. Infrastructure implements ports; it does not own domain rules.
4. Platform modules must not depend on AgentVerse.
5. Application modules consume platform contracts.
6. Runtime composes modules and is not a dependency of any module.
7. Cross-module communication uses explicit contracts.
8. Shared code must be genuinely reusable and must not become a
   dumping ground for business logic.

### Composition root

The runtime is responsible for:

- Spring application startup
- Module configuration
- Infrastructure adapter registration
- Runtime lifecycle
- HTTP server and static frontend hosting

Business modules must not perform global component scanning or
depend on runtime configuration classes.

### Architecture verification

ArchUnit tests enforce important package dependency rules.

The architecture test suite is located in the runtime test source
set and analyses production classes on its runtime classpath.

Architecture checks are part of the standard Gradle test lifecycle
and therefore part of CI.

As modules are introduced, their classes become subject to these
rules.

## Architectural boundaries

1. Platform capabilities must not depend on AgentVerse.
2. AgentVerse consumes platform contracts; it does not access
   platform persistence repositories directly.
3. Applications own their business data and domain concepts.
4. Shared code must be genuinely reusable.
5. Framework and infrastructure dependencies must not leak
   into domain models.
6. Application identity and data isolation will be enforced
   by the platform, not trusted from arbitrary request payloads.
7. Runtime is the composition root, not a business capability.

## Deferred

This foundation does not implement:
- Database or migrations
- Authentication
- Model providers
- Spring AI
- Agent definitions or instances
- Execution engine
- Tools
- Memory
- Orchestration
- Simulation

These capabilities will be introduced as separate validated milestones.
```
