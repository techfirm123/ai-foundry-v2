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
