# AGENTS.md — ddm-starter-logger

> Global code style, Javadoc rules, environment config policy, Git conventions,
> and prohibited operations are defined in the Global CLAUDE.md
> This file covers only what is specific to this library.

---

## Build & Test Commands

```shell
# Full build: compile + unit tests + integration tests + checkstyle + coverage
mvn verify

# Build without tests
mvn package -DskipTests

# Unit tests only (Surefire — src/test/java/)
mvn test

# Integration tests only (Failsafe — src/it/java/)
mvn failsafe:integration-test

# Run a single unit test class
mvn test -Dtest=PrimaryUrlFilterTest

# Run a single integration test method
mvn test -Dtest=PrimaryUrlFilterTest#methodName

# Run a single integration test class
mvn failsafe:integration-test -Dit.test=FeignLogbookIT

# Checkstyle only
mvn checkstyle:check

# Generate CycloneDX SBOM (runs automatically during compile phase)
mvn cyclonedx:makeAggregateBom
```

---

## Architecture

**Single-module Maven library** (`jar` packaging). Consumed as a Spring Boot starter by other
services. There is no main application class — it is a pure auto-configuration library.

### Module layout

```
src/main/java/   — production auto-configurations and supporting classes
src/test/java/   — unit tests (*Test.java), no Spring context
src/it/java/     — integration tests (*IT.java), may use @SpringBootTest
src/main/resources/META-INF/spring/  — Spring Boot auto-configuration imports
src/main/resources/  — log4j2 XML configs and layout JSON template
```

### Active subsystems

1. **Logbook HTTP logging** (`LogbookInfoLoggingAutoConfiguration`)  
   Zalando Logbook 4.x integration. Two built-in strategies are provided:
   - `WithoutBodyStrategyImpl` — logs request/response metadata only (no body).
   - `RequestBodyOnDebugStrategy` — logs bodies only at DEBUG level; INFO gets metadata only.  
   Both extend `AbstractStrategy` which writes `responseCode` to MDC on every response.  
   `InfoHttpLogWriter` overrides Logbook's default log level to INFO via Slf4j.

2. **Feign client logging** (`LogbookFeignAutoConfiguration` → `DelegatingLogbookFeignClient`)  
   Wraps any registered `feign.Client` bean to route all Feign calls through
   Logbook. Adapters: `FeignLogbookHttpRequest` / `FeignLogbookHttpResponse` (static factory
   `from(...)` pattern — private constructors).
   Only activated when `feign-core` is on the classpath (`@ConditionalOnClass(Client.class)`).

3. **Primary URL filter** (`PrimaryUrlLoggingAutoConfiguration` → `PrimaryUrlFilter`)  
   Servlet filter that reads the `X-Primary-Request-URL` header and adds it to MDC so it
   appears in every log line emitted during that request.
   Only activated when `FilterRegistrationBean` is on the classpath (`@ConditionalOnClass`).

### Auto-configuration activation

Properties that enable each auto-configuration (in consumer `application.yaml`):

| Property | Default | Effect |
|---|---|---|
| `platform.logging.primary-url.enabled` | — | Enables `PrimaryUrlFilter` |

Logbook beans are registered unconditionally by `LogbookInfoLoggingAutoConfiguration`;
individual beans inside it are guarded by their own `@ConditionalOnMissingBean`.

### Log4j2 configuration files

| File | Purpose |
|---|---|
| `log4j2-json-console.xml` | Production — structured JSON output |
| `log4j2-layout.json` | JSON template layout (used by the above) |
| `log4j2-local-console.xml` | Local dev — human-readable pattern layout |

MDC fields included in the JSON layout: `@timestamp`, `TraceId`, `SpanId`, `X-Request-Id`,
`X-Primary-Request-URL`, `responseCode`, `thread`, `level`, `class`, `line_number`, `method`,
`message`, `exception`.

### PII Masking

Optional PII field masking via `MaskingMessageFactory` (registered via `log4j2.messageFactory` in
`log4j2.component.properties`). It builds the message with PII already masked, before any appender
runs, so the stdout appender and the OpenTelemetry Java agent both receive masked text.
**Disabled by default**; when disabled it returns the default `ParameterizedMessageFactory` messages.

| Variable | Default | Description |
|---|---|---|
| `LOG_MASKING_MESSAGE` | `false` | Set to `true` to enable masking |
| `LOG_PII_MASK_PATTERN` | `(?i)(password\|passwd\|pin\|voen\|drfo\|edrpou\|rnokpp)(\s*[:=]\s*)\S+` | Regex pattern (optional override) |
| `LOG_PII_MASK_REPLACEMENT` | `$1$2***` | Replacement string (optional override) |

Enable in deployment:
```yaml
env:
  - name: LOG_MASKING_MESSAGE
    value: "true"
```

Masks: `password`, `passwd`, `pin`, `voen`, `drfo`, `edrpou`, `rnokpp` (e.g., `password=secret` → `password=***`).
Add or remove fields via `LOG_PII_MASK_PATTERN`. Local dev logs are never masked.

Notes:
- Message parameters are not exposed on a masked message (`getParameters()` is empty); the
  `Throwable` is preserved.
- Only the message text is masked. Exception messages, stack traces and MDC values are not.
- The values are read once at startup.

---

## Testing Conventions

**Unit tests** (`src/test/java/`, `*Test.java`)
- JUnit 5 (`org.junit.jupiter.api.Test`) + Mockito
- No Spring context — plain class instantiation or Mockito runners

**Integration tests** (`src/it/java/`, `*IT.java`)
- JUnit 5 + `@SpringBootTest` + `@ExtendWith(SpringExtension.class)`
- Activate test profile with `@ActiveProfiles("test")`; config lives in
  `src/it/resources/application-test.yml`

**No teardown rule** is needed (no database or broker in tests).

**Coverage:** Sonar coverage analysis is fully excluded for this library
(`sonar.coverage.exclusions=**/*.java` in `pom.xml`). JaCoCo is not enforced.

---

## Code Style

Language: **Java 21**. Parent POM: `spring-boot-starter-parent` (Spring Boot 4.1.x).

### Formatting
- 2-space indentation (no tabs)
- Max line length: 120 characters
- Google Java Style Guide is the baseline

### Imports
- **Never** use fully qualified class names inline in code (e.g., `java.util.List` in a method
  body or field declaration is forbidden)
- Always add an import statement and use the short name (`List`, `Map`, etc.)
- Use `var` for local variables where the type is obvious from context

### Lombok
Use these annotations consistently; do not write boilerplate manually:
- `@Slf4j` — logger field
- `@RequiredArgsConstructor` — constructor injection
- `@Data` — value/DTO objects
- `@Builder` — builder pattern

### Dependency injection
- **Constructor injection only** (via `@RequiredArgsConstructor`)
- Never use `@Autowired` field injection

### Javadoc — CRITICAL
- `/** */` is required on all classes, interfaces, public and package-private methods, and
  non-obvious fields
- `//` comments are only acceptable for short inline clarifications inside method bodies
- Use `{@link}`, `{@code}`, `<p>`, `<pre>` tags for complex Javadocs
- Never use `//` to describe what a class or method does — that belongs in Javadoc

### Naming
- Classes: `PascalCase`
- Methods / variables: `camelCase`
- Constants: `UPPER_SNAKE_CASE`
- Packages: `lowercase`

### Patterns observed in this codebase
- Static factory methods `from(...)` with private constructors (see `FeignLogbookHttpRequest`,
  `FeignLogbookHttpResponse`)
- `Objects.requireNonNullElse` / `Objects.isNull` / `Objects.nonNull` over manual null ternaries
- `@NonNull` from `org.springframework.lang` on method parameters (not javax/jakarta)
- Apache 2.0 license header block on every source file

### Environment config — CRITICAL
- Never hardcode default values for environment-specific config (URLs, credentials, addresses) in
  Java code or `application.yaml` Spring placeholders
- Use `${ENV_VAR}` without `:default` fallback in production YAML
- `application-test.yaml` / `application-local.yaml` are the only files where hardcoded localhost
  values are acceptable

---

## Git Commit Format

```
[TICKET-ID] Short description in imperative mood
```
- First line ≤ 72 characters
- "Add feature" not "Added feature"

---

## Prohibited Operations

- Never create git worktrees or use the `EnterWorktree` tool
- Never hardcode environment-specific defaults outside test/local profiles
- Never use field injection (`@Autowired` on a field)
- Never use fully qualified class names inline in Java code
