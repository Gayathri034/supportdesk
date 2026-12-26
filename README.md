# SupportDesk

[![Backend tests](https://github.com/Gayathri034/supportdesk/actions/workflows/backend.yml/badge.svg)](https://github.com/Gayathri034/supportdesk/actions/workflows/backend.yml)

A ticketing service for automation bots. Bots report when they start, finish or fail, and SupportDesk opens a ticket when something goes wrong, even when a bot goes silent and reports nothing at all.

## Why I built it

I worked for two years as an automation developer. Our bots sent an email when they failed, but an email depends on something still working well enough to send it. Sometimes the business noticed a problem before we did. SupportDesk tracks every run, so a missing report is a signal too.

## What it does

| Situation | What SupportDesk does |
| --- | --- |
| A run fails | Saves the error and opens a ticket |
| The same error happens again | Raises the count on the open ticket instead of opening another |
| The same error returns after its ticket was closed | Opens a new ticket |
| A run starts and never finishes | Marks it `MISSED` and opens a ticket (after 30 minutes by default) |

## API

| Method | Path | Purpose |
| --- | --- | --- |
| `POST` | `/api/runs` | A bot reports that a run started |
| `POST` | `/api/runs/{id}/succeed` | The run finished |
| `POST` | `/api/runs/{id}/fail` | The run failed, with an error message |
| `GET` | `/api/runs` | List runs |
| `POST` | `/api/tickets` | Create a ticket by hand |
| `GET` | `/api/tickets` | List tickets |

## Design

- **Controller, service, repository:** controllers handle requests, `BotRunService` holds the rules, and repositories talk to PostgreSQL.
- **One transaction per failure:** the failed run and its ticket are saved together, or not at all.
- **Server-side status and times:** a bot sends only its name and error, so it can't report a false status or start time.
- **Scheduled check:** every minute, a job looks for runs that have been `STARTED` for longer than `supportdesk.missed-after`.

## Run it

You need Java 25 and Docker.

```bash
docker compose up -d
cd backend
./mvnw spring-boot:run
```

Report a failed run (use the `id` from the first response):

```bash
curl -X POST http://localhost:8080/api/runs -H "Content-Type: application/json" -d '{"botName":"invoice-bot"}'
curl -X POST http://localhost:8080/api/runs/1/fail -H "Content-Type: application/json" -d '{"errorMessage":"Login page timed out"}'
curl http://localhost:8080/api/tickets
```

## Tests

```bash
cd backend
./mvnw test
```

JUnit and Mockito tests cover the ticket rules without a database. One more test starts the whole app against PostgreSQL. GitHub Actions runs them all on every push.

## Also in this repo

`bots/job_watch.py` is a Python bot that collects new-grad jobs from public lists, filters them, and writes a daily report. It runs every morning on GitHub Actions.

## Not done yet

- An endpoint to change a ticket's status; for now, tickets can only be closed in the database
- Login and user roles
- A React and TypeScript web page
- Database migrations, and a database rule that allows only one open ticket per problem
- Deployment to AWS
- Connecting `job_watch.py` to SupportDesk, once it is online
