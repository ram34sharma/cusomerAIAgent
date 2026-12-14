# Acme Support Agent: a mini AI agent in Java 8 + React

A small but real **AI customer support agent**. It does more than send text to an LLM: it runs a
controlled **agent loop** in which the model chooses tools, the Java backend runs them safely, and
a **human must approve** any action that changes data.

![Confirmation card](docs/screenshots/ui-2-confirm.png)

## What it does

| The user says | The agent | Tool |
|---|---|---|
| "How do I reset my password?" | Searches the FAQ and answers from the article | `search_faq` |
| "What's the status of TCK-1002?" | Reads the ticket from the database | `check_ticket_status` |
| "PDF export crashes, raise a ticket" | Drafts a ticket and **asks for approval**; creates it only after **Confirm** | `create_support_ticket` |

The agent can use several tools in one turn, for example "reset password + status of TCK-1002".

## Architecture

```
React + TypeScript (Vite)  ──HTTP/JSON──►  Spring Boot 2.7 (Java 8)
                                            ├─ AgentController
                                            ├─ AgentOrchestrator  ◄── the loop (max 5 iterations)
                                            │    ├─ LlmClient «interface»
                                            │    │    ├─ AnthropicLlmClient  (Claude, official SDK)
                                            │    │    └─ MockLlmClient       (offline, no API key)
                                            │    ├─ ToolRegistry  (allow-list)
                                            │    │    ├─ SearchFaqTool
                                            │    │    ├─ CheckTicketStatusTool
                                            │    │    └─ CreateTicketTool   (requires human confirmation)
                                            │    ├─ ConversationService  (history in DB)
                                            │    └─ PendingActionService (approvals, optimistic locking)
                                            ├─ TicketService / FaqService
                                            └─ Spring Data JPA ──► H2 (PostgreSQL-ready)
```

### The agent loop (`AgentOrchestratorImpl`)

```
history += user message
repeat up to agent.max-iterations (default 5):
    response = LLM(system prompt, history, tool definitions)
    model finished?             -> return answer               (COMPLETED)
    for each tool call:
        unknown tool / bad input -> error result back to the model
        side effect?             -> park it, ask the user       (AWAITING_CONFIRMATION)
        otherwise                -> run it with a timeout
    history += tool results
limit reached                    -> stop safely                 (FAILED)
```

## Tech stack

| Layer | Technology |
|---|---|
| Frontend | React 19, TypeScript 7 (strict), Vite 8, Vitest + Testing Library |
| Backend | Java 8, Spring Boot 2.7.18, Spring Data JPA, Bean Validation, Maven |
| AI | Anthropic Java SDK 3.21 (`claude-opus-5-5`), behind a provider-independent `LlmClient` |
| Database | H2 in-memory (switch the datasource settings for PostgreSQL) |

> **Dependency note:** Spring Boot 2.7 pins older Jackson (2.13) and Kotlin (1.6) versions than the
> Anthropic SDK needs. `backend/pom.xml` overrides `jackson-bom.version` and `kotlin.version`.
> Without that, the app fails at startup with `NoClassDefFoundError ... KotlinFeature`.

## Prerequisites

- JDK **8** (`java -version` shows 1.8.x) and `JAVA_HOME` pointing to it
- Maven is **not** required: the Maven Wrapper (`mvnw` / `mvnw.cmd`) downloads Maven 3.9.11 on first use
- Node.js **22.12+** and npm

## Run it

**1. Backend** (mock LLM, no API key needed) on http://localhost:8080:

```bash
cd backend
./mvnw spring-boot:run        # Windows: mvnw.cmd spring-boot:run
```

**2. Frontend** on http://localhost:5173. Vite forwards `/api` to the backend.

```bash
cd frontend
npm install
npm run dev
```

**Use the real Claude model:** keep the key on the backend only, never in the frontend.

```bash
export ANTHROPIC_API_KEY=your-key
cd backend
./mvnw spring-boot:run -Dspring-boot.run.profiles=anthropic   # Windows: mvnw.cmd ...
```

Useful URLs: H2 console http://localhost:8080/h2-console (JDBC URL `jdbc:h2:mem:supportdb`, user `sa`).
Seed data: tickets `TCK-1001` to `TCK-1003` and 7 FAQ articles.

## Tests

```bash
cd backend && ./mvnw test        # 30 JUnit 5 unit + Spring integration tests (mock LLM)
cd frontend && npm test       # 18 Vitest component / hook / API tests
cd frontend && npm run build  # strict type check + production bundle
```

## REST API

| Method | Path | Purpose |
|---|---|---|
| POST | `/api/agent/chat` | Send a message; runs the agent loop |
| POST | `/api/agent/actions/{actionId}/confirm` | Human approves a pending action |
| POST | `/api/agent/actions/{actionId}/reject` | Human declines it |
| DELETE | `/api/agent/conversations/{conversationId}` | Clear a conversation |
| GET | `/api/tickets/{ticketId}` | Get a ticket |
| POST | `/api/tickets` | Create a ticket (non-AI path, same service) |
| GET | `/api/faqs/search?query=...&limit=3` | Search the FAQ |

Example:

```bash
curl -s -X POST localhost:8080/api/agent/chat -H 'Content-Type: application/json' \
  -d '{"message":"What is the status of TCK-1002?"}'
```

```json
{
  "conversationId": "73f8ceba-...",
  "status": "COMPLETED",
  "reply": "Ticket TCK-1002 (\"Invoice PDF shows wrong currency\") is currently IN_PROGRESS ...",
  "toolExecutions": [{ "toolName": "check_ticket_status", "status": "SUCCESS", "summary": "TCK-1002 is IN_PROGRESS", "durationMs": 6 }],
  "pendingAction": null
}
```

Errors always use one format: `{ timestamp, status, error, message, path, details[] }`.
Status codes: 400 validation, 404 not found, 409 action already handled, 503 LLM unavailable.

## Safety controls in this project

- **Tool allow-list.** The model can only *request* one of three named tools. There is no SQL, no shell,
  and no reflection.
- **Input validation.** Each tool validates its input and rejects unknown fields. Services validate again.
- **Human approval.** Side-effecting tools run only after `POST /confirm`, using the *stored* input the user saw.
  Optimistic locking makes a double-click return 409, so no duplicate ticket is created.
- **Loop guards.** Max iterations, max tool calls per step, a timeout per tool, and HTTP timeouts on the LLM call.
- **Prompt-injection awareness.** The system prompt treats tool output as data, and approval needs a button,
  not text.
- **Secrets.** The API key is read from an environment variable on the backend only and never logged.
- **XSS.** The UI renders LLM output as text, never as HTML.
- **Traceability.** Every request gets an `X-Correlation-Id`, which also appears in tool-thread log lines.

**Not included (needed before production):** authentication and per-user authorization, rate limiting,
DB migrations (Flyway), PostgreSQL, observability (OpenTelemetry, token/cost metrics), retention policy
for conversations, an LLM evaluation suite.

## Project layout

```
backend/   com.acme.supportagent.{agent, llm, tool, ticket, faq, config, common}
frontend/  src/{api, hooks, components, types, config, styles}
docs/      screenshots
```
