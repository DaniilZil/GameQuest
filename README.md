# Game Quest Tracker

## 1. About

Game Quest Tracker is a Spring Boot REST API and a browser client for recording scores on game quests. Administrators set a passing score and reward for each quest. Players can record practice runs and mark one qualifying attempt per quest as completed.

The three JPA entities are `AppUser`, `Quest` and `QuestAttempt`. An attempt belongs to exactly one quest and one account. The API uses Java records for JSON input and output. The browser uses plain JavaScript and Fetch.

## 2. Setup

**Windows demo shortcut.** With JDK 21 and MySQL Server 8.0 installed in its default Windows folder, you can skip the manual setup and run steps below. In the IntelliJ IDEA terminal at the project root, run `.\Start-GameQuest.cmd`. The script uses a JDK 21 under `%USERPROFILE%\.jdks` or `JAVA_HOME`. It builds the executable jar if missing. After source changes, rebuild with `.\gradlew.bat bootJar` before starting the demo.

The launcher starts a temporary MySQL instance on 127.0.0.1:34651, runs setup.sql and reset.sql there and starts Spring Boot on port 8080. Keep both ports free. Wait for `GameQuest ready`. Type each command in the same terminal and press Enter.

- `R` runs reset.sql again on the temporary instance only. Expect 3 accounts, 3 quests and 7 attempts.
- Open [the client](http://localhost:8080/) or use **Built-in Preview** on `demo/QuestBoard.html` in IntelliJ IDEA. Follow section 8, delete the new practice attempt, then run all of `api.http` in order.
- `T` runs `gradlew.bat test --rerun-tasks` against the same instance. The IntelliJ configuration **GameQuest tests** also works if already set up for port 34651.
- `Q` stops both processes and discards the temporary data. Each launch starts fresh.

**Manual setup.**

Use **JDK 21**, **MySQL 8.0.16 or newer** (8.4 also works with the SQL syntax), Git and PowerShell. Set `JAVA_HOME` to your JDK 21 directory and put its `bin` directory on PATH. The Gradle wrapper downloads Gradle and dependencies on first use. No IDE is required to run the app.

```powershell
git clone https://github.com/DaniilZil/GameQuest.git
Set-Location GameQuest
java -version
```

Start MySQL on localhost port 3306. In MySQL Workbench, connect as an administrator. Open and run **setup.sql** once, then **reset.sql**. Alternatively, with the MySQL client on PATH, run these commands from the repository root.

```powershell
mysql -u root -p -e "source setup.sql"
mysql -u root -p -e "source reset.sql"
```

The setup script creates the database and a local application account with data access only. The reset script **drops and recreates the three gamequest tables**. It seeds one admin, two players, three quests and seven attempts. Run it only on the demo database. An existing MySQL user keeps its existing password.

## 3. Run

In PowerShell, set the database password and generate a signing key for this shell. The password shown matches the disposable local account created by setup.sql. Use your own value if you already configured that account.

```powershell
$env:DB_PASSWORD = "gamequest_dev"
$key = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($key)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($key)
.\gradlew.bat bootRun
```

Open [the quest board](http://localhost:8080/) or [the public quest list](http://localhost:8080/api/quests). To run a packaged build instead, stop bootRun with Ctrl+C and use the same shell.

```powershell
.\gradlew.bat bootJar
java -jar build/libs/GameQuest-0.0.1-SNAPSHOT.jar
```

The application checks the schema with `ddl-auto=validate`. For a different connection set `DB_URL` (default `jdbc:mysql://localhost:3306/gamequest`) and `DB_USER` (default `gamequest_app`). The name of the database in both SQL scripts is `gamequest`.

**Tests.** Reset the demo data before the test run. In another shell in the repository root, run the command below. The test profile provides a test-only JWT key and the local demo password. Set the same database overrides in this shell if you changed them.

```powershell
.\gradlew.bat test --rerun-tasks
```

Expect 27 tests and BUILD SUCCESSFUL. Open `build/reports/tests/test/index.html` for the results. Service and controller tests roll back their writes. On macOS or Linux use `sh gradlew` instead of `.\gradlew.bat` and export the environment variables.

**Optional Docker Compose.** With Docker Desktop running and port 8080 free, run `docker compose up --build` from the root. The MySQL container initializes a separate volume from reset.sql on first start. The app waits for a query against quest_attempts to succeed. Visit the same quest board URL. The app generates a new signing key at startup if JWT_SECRET is unset. Use `docker compose down` to stop. To reset only the Compose demo database, run the following from PowerShell while the database is up.

```powershell
Get-Content -Raw reset.sql | docker compose exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -u"$MYSQL_USER" gamequest'
```

## 4. API

Open [Swagger UI](http://localhost:8080/swagger-ui/index.html) or the [OpenAPI document](http://localhost:8080/v3/api-docs). In IntelliJ IDEA's HTTP Client, open `api.http` and run all requests in order after reset.sql. The file includes 60 checks. It captures each login token and the IDs returned by P1 and C1. Expected 4xx responses are successful checks when the status and JSON match.

| ID | Method and path | Access | Success | Expected errors |
|---|---|---|---|---|
| A1 | POST /api/auth/signup | Public | 201 | 400, 409 |
| A2 | POST /api/auth/login | Public | 200 + token and account | 400, 401 |
| P1 | POST /api/quests | Admin | 201 + Location | 400, 401, 403 |
| P2 | GET /api/quests?difficulty=EASY | Public | 200 | 400 |
| P3 | GET /api/quests/{id} | Public | 200 | 404 |
| P4 | PUT /api/quests/{id} | Admin | 200 | 400, 401, 403, 404 |
| P5 | DELETE /api/quests/{id} | Admin | 204 | 401, 403, 404, 409 |
| C1 | POST /api/quests/{id}/attempts | Signed in | 201 + Location | 400, 401, 404, 409 |
| C2 | GET /api/quests/{id}/attempts | Public | 200 | 404 |
| C3 | GET /api/attempts/mine | Signed in | 200 | 401 |
| C4 | GET /api/attempts/{id} | Owner or admin | 200 | 401, 403, 404 |
| C5 | PUT /api/attempts/{id} | Owner | 200 | 400, 401, 403, 404, 409 |
| C6 | DELETE /api/attempts/{id} | Owner or admin | 204 | 401, 403, 404 |

Omit the P2 filter for all quests. Valid values are EASY, MEDIUM and HARD. Send a nonblank title, difficulty, passingScore (1–100) and rewardPoints (0 or more) for P1 and P4. For C1 and C5 send only `{"score":85,"completed":true}`. The score is an integer from 0 to 100. The server supplies the timestamp and takes the owner from authentication. C5 preserves both and the quest ID.

## 5. Rules

| Rule | Decision | Code |
|---|---|---|
| A | 409 when another completed attempt exists for this player and quest. Edits exclude the current ID. | `AttemptService.validateCompletion`, `QuestAttemptRepository` |
| B | 400 when completed is true below the quest's passing score. A high score can still be submitted as incomplete. | `AttemptService.validateCompletion` |
| C | 403 when anyone except the owner edits an attempt, including an admin. | `AttemptService.update` |
| D | 403 when a signed-in player creates, edits or deletes a quest. | `SecurityConfig.apiSecurity` |
| P5 | 409 while the quest has attempts. | `QuestService.delete` |

A write locks its quest inside a transaction before checking other attempts. This prevents simultaneous requests from both recording a first completion. The two list queries fetch the quest and owner with an entity graph.

## 6. Authentication

The following accounts exist after reset.sql. These credentials are for local sample data only.

| Username | Password | Role |
|---|---|---|
| mina | mina1234 | USER |
| omar | omar1234 | USER |
| admin | admin1234 | ADMIN |

A1 accepts a username and password and always creates a USER. Passwords are hashed with BCrypt. A2 takes the same fields and returns a two-hour signed JWT and public account details. Send `Authorization: Bearer <token>`. In Swagger, execute A2 and paste only the token into **Authorize**. Log in again after the key changes or the token expires.

## 7. Errors

All expected API failures use the same four fields. For example, log in as mina and send a completed score of 95 to First Steps after a reset.

```json
{
  "status": 409,
  "error": "Conflict",
  "message": "a completed attempt already exists for quest 1",
  "path": "/api/quests/1/attempts"
}
```

A 400 indicates invalid input, including a bad difficulty, malformed JSON or a low completed score. A 401 indicates missing or invalid authentication. A 403 indicates insufficient permission. A 404 indicates a missing resource or route. A 409 indicates conflicting stored data. For Rule B, omar submitting 40 with completed set to true on quest 1 receives `completed requires score at least the quest passingScore`.

## 8. Client

The Gradle build packages `client/` at [localhost:8080](http://localhost:8080/). To use the separate origin from the proposal, run this JDK 21 command in another PowerShell window at the project root. Open [localhost:5500](http://localhost:5500/). This origin is the default value of `CORS_ORIGINS`.

```powershell
jwebserver -p 5500 -d (Resolve-Path client).Path
```

1. Log in as **mina**. The browser keeps the token in sessionStorage for this tab.
2. Select Easy on the quest board to find First Steps.
3. Click **Add attempt**, enter 52, leave **Mark as completed** unchecked and save.
4. Check **My attempts** for the new 52/100 row. Use Edit or Delete on your own row.
5. Submit 95 on First Steps with the box checked. The dialog shows the server's 409 message because mina already has a completed score of 85.

The Attempts button shows public history for a quest. Log in as admin to publish or edit quests and delete empty ones. The API enforces permissions for every protected action.

## 9. AI use

OpenAI ChatGPT and Codex assisted with the Spring services, controllers, security configuration, SQL fixtures, tests, browser client, Swagger setup, HTTP examples, documentation and submission materials. The starting project already contained the entity and repository classes. Checks included Gradle tests against MySQL, browser interactions, the generated OpenAPI operations, and execution of the requests and response checks in api.http against the running API. The optional Docker configuration was reviewed separately and was not run in Docker.
