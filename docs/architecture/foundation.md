# AI Foundry V2 — Foundation Architecture

## Purpose

AI Foundry is a local-first platform for building and operating
intelligent applications.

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

## Architectural boundaries

1. Runtime composition belongs to the runtime application.
2. Platform capabilities must not depend on AgentVerse.
3. AgentVerse consumes platform contracts; it does not access
   platform persistence repositories directly.
4. Applications own their business data and domain concepts.
5. Shared code must be genuinely reusable.
6. Framework and infrastructure dependencies must not leak
   into domain models.
7. Application identity and data isolation will be enforced
   by the platform, not trusted from arbitrary request payloads.

## Deferred

This milestone does not implement:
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
