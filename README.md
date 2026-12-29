# NoteMind AI

**Ask questions about your PDFs and check the cited pages.** NoteMind AI is a Java 21 study assistant that searches the signed-in reader’s library, builds an answer from relevant passages, and identifies the sources using filenames and page numbers.

> **Question** · What is the difference between String and StringBuilder?  
> **Answer** · A String is immutable. A StringBuilder can be changed with methods such as append().  
> **Source** · sample.pdf · Page 3

This example is from a local test with Java revision notes. Upload your own text-based PDF to try it. When the system finds no usable evidence, it returns “I don't know” with an empty citation list.

## How it works

```mermaid
flowchart TD
    A[Browser] --> B[Spring Security and Spring MVC]
    B -->|Upload| C[Read PDF pages and split text]
    C -->|Embed chunks| D[Ollama · EmbeddingGemma]
    D -->|Store chunk vectors and metadata| E[(MySQL 8.4)]
    B -->|Question| F[Java retrieval service]
    F -->|Embed question| D
    D -->|Question vector| F
    E -->|User and model filtered chunks| F
    F -->|Up to three matching passages| G[Groq]
    G -->|Answer and quoted evidence| H[Java evidence validation]
    H -->|Answer with citations or fallback| A
```

1. **Ingestion.** Spring AI’s `PagePdfDocumentReader` keeps page numbers with the text. Java splits each page into overlapping chunks. Ollama produces a 768-dimensional embedding for each chunk.
2. **Storage.** MySQL stores document ownership, text, page numbers, chunk positions, embedding model names and JSON vectors. The repository writes chunks in batches of 100 within a transaction.
3. **Retrieval.** The database filters by the authenticated account and embedding model. Java scores the candidate vectors using cosine similarity. If no passage passes the relevance filter, the service skips the Groq request.
4. **Citations.** Groq returns structured evidence with source IDs and quotes. Java checks the IDs and matches each quote against the supplied text after normalizing whitespace. It builds citations from database metadata and removes duplicate references to the same page.

## Stack

| Component | Implementation |
| --- | --- |
| Application | Java 21, Maven Wrapper, Spring Boot 4.2.1 |
| Web and accounts | Spring MVC, Spring Security, sessions, CSRF protection |
| PDF and embeddings | Spring AI 2.1.1, Ollama, EmbeddingGemma |
| Answer generation | Groq API |
| Persistence | Spring JDBC, MySQL 8.4, Docker Compose |
| Interface | HTML, CSS, JavaScript |
| Tests | JUnit, Mockito, Spring Boot integration tests |

## Run locally on Windows

Install a Java 21 JDK, Docker Desktop with Compose, and Ollama. Have a Groq API key ready. Start Docker Desktop and Ollama. Open PowerShell in the project folder containing `pom.xml`, `compose.yaml` and `mvnw.cmd`.

### 1. Configure local credentials

For a fresh checkout, create a private copy of the template. This command preserves any existing configuration.

```powershell
if (-not (Test-Path .env)) { Copy-Item .env.example .env }
```

Edit the private copy locally. Use one unquoted `NAME=value` per line for the PowerShell example below. Choose separate, unique database passwords. Keep credentials out of commits, screenshots and logs.

| Variable | Purpose |
| --- | --- |
| `MYSQL_ROOT_PASSWORD` | MySQL administrator password used during initialization |
| `MYSQL_DATABASE` | Local database name, e.g. `rag_db` |
| `MYSQL_USER` | Application database user, e.g. `rag_user` |
| `MYSQL_PASSWORD` | Application database password |
| `GROQ_API_KEY` | Server-side key for generating answers |

Compose reads the local configuration for the database. To make the same values available to the Java process, load the application variables into this PowerShell session. This reads only the four listed names and does not print values.

```powershell
Get-Content .env | ForEach-Object {
    if ($_ -match '^(MYSQL_DATABASE|MYSQL_USER|MYSQL_PASSWORD|GROQ_API_KEY)=(.+)$') {
        [Environment]::SetEnvironmentVariable($Matches[1], $Matches[2], 'Process')
    }
}
```

### 2. Start the database and download the embedding model

The database stores accounts and document chunks. The first model download may take a few minutes.

```powershell
docker compose up -d
docker compose ps
ollama pull embeddinggemma
ollama list
```

Wait for MySQL to accept connections. If needed, inspect its startup messages with `docker compose logs --tail 20 mysql`.

### 3. Start NoteMind AI

The Maven Wrapper builds the app and starts the embedded web server. Run it in the same terminal where you loaded the variables.

```powershell
.\mvnw.cmd spring-boot:run
```

Open [the study room](http://127.0.0.1:8080), create an account and save the one-time recovery code in a password manager. Log in, upload a PDF with selectable text, and ask a question whose answer you can verify on a specific page. Then try an unrelated question.

Password recovery uses the saved code. Each successful reset replaces the code and invalidates older sessions on their next protected request. Keep the new code privately.

### 4. Test and package

Use a local development database. Integration tests connect to MySQL, and application startup can initialize tables. The repository tests use temporary data with transaction rollback.

```powershell
.\mvnw.cmd clean package
```

The verified local build passed **25 tests** with zero failures, errors or skipped tests.

| Coverage | Cases |
| --- | ---: |
| Cosine similarity and invalid vectors | 6 |
| Application startup | 1 |
| Input validation and no-results fallback | 3 |
| Evidence, citations and malformed model output | 5 |
| Public login page and protected endpoints | 3 |
| Owner and non-owner deletion at repository level | 2 |
| Batch insertion at 99, 100, 101, 200 and 250 chunks | 5 |

The packaged application can run on a separate port if 8080 is occupied. Keep MySQL and Ollama available and use the same configured PowerShell session.

```powershell
java -jar target/rag-chatbot-0.0.1-SNAPSHOT.jar --server.port=8081
```

Open [the packaged application](http://127.0.0.1:8081). Stop the server with Ctrl+C.

## Main API routes

| Method | Route | Purpose |
| --- | --- | --- |
| GET | `/api/me` | Show the signed-in username |
| POST | `/api/pdf/upload` | Upload a PDF as multipart field `file` |
| GET | `/api/documents` | List documents owned by the current user |
| DELETE | `/api/documents/{id}` | Delete an owned document and its chunks |
| POST | `/api/chat` | Submit a JSON question and receive an answer with citations |

These routes require a signed-in session. The browser interface sends the CSRF header for requests that change state. A custom client must preserve the session cookie and obtain the token and header name from `GET /auth/csrf`.

## Privacy and limitations

- **External processing.** Embeddings run locally. Questions and selected passages may be sent to Groq. Use documents you have permission to process.
- **Citation quality.** A matching quote establishes that the passage exists. It cannot guarantee that the model interpreted it correctly. Check important claims against the original page.
- **Scale.** Java scans the account’s matching vectors for each question. Search cost grows with the number of chunks. This implementation targets small study libraries.
- **Deployment.** This is a local learning project. Before public deployment, review registration controls, rate limiting, HTTPS, database migrations and secret management.
