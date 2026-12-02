# ddm-starter-logger

### Overview

* Project with configuration for logging.

### Usage

1. Specify dependency in your service:

```xml

<dependencies>
  ...
  <dependency>
    <groupId>com.epam.digital.data.platform</groupId>
    <artifactId>ddm-starter-logger</artifactId>
    <version>...</version>
  </dependency>
  ...
</dependencies>
```

2. Auto-configuration should be activated through the `@SpringBootApplication`
   or `@EnableAutoConfiguration` annotation in main class.

### Configuration properties

Available properties are following:

* `platform.logging.primary-url.enabled` - enable logging of the primary url;
* `logbook.feign.enabled` - enable feign-based logging;
* `logbook.info-logging.enabled` - enable info level logging;
* `logbook.strategy` -  choose logbook logging strategy : request-body-on-debug, without-body, etc.

More information about [Logbook](https://github.com/zalando/logbook)

### HTTP body logging modes

Beyond the base `logbook.strategy` property, this starter adds a second property,
`logbook.strategy-predicate`, that lets you scope body logging to specific REST endpoints
(by path and HTTP method) instead of applying it globally.

#### How it works

`LogbookInfoLoggingAutoConfiguration` registers exactly **one** `Strategy` bean, selected by the
value of `logbook.strategy`:

| `logbook.strategy` value | Strategy implementation | Predicate key used |
|---|---|---|
| `without-body` | `WithoutBodyStrategyImpl` | `strategy-predicate.without-body` |
| `with-request-body` | `WithRequestBodyStrategy` | `strategy-predicate.with-request-body` |
| `request-body-on-debug` | `RequestBodyOnDebugStrategy` | `strategy-predicate.request-body-on-debug` |

Whichever strategy is active gets wrapped by `FilteringStrategyDecorator`. On every request, the
decorator checks the request's path and HTTP method against the `PathConfig` entries configured
under `logbook.strategy-predicate.<active-strategy-name>` (Ant-style path matching, e.g.
`/search/**`):

* **Path/method matches an entry** → the request goes through the actual strategy
  (`WithoutBodyStrategyImpl` / `WithRequestBodyStrategy` / `RequestBodyOnDebugStrategy`), which
  decides body inclusion as described per mode below.
* **No match (including when no predicate is configured at all)** → the decorator returns the
  request/response untouched. Since neither `HttpRequest#withBody()` nor `HttpResponse#withBody()`
  is ever called for it, Logbook never buffers the body, so the request/response is logged with
  **headers only**, regardless of the active strategy.

In other words, the predicate is an *allow-list*: only endpoints explicitly listed in
`strategy-predicate` can ever get their body logged; everything else always falls back to
headers-only logging.

#### Mode 1 — `without-body`

Logs every REST controller call with headers/metadata only; the HTTP body is never logged for
either the request or the response. `WithoutBodyStrategyImpl` calls `.withoutBody()` explicitly on
both, so the outcome is identical whether or not a matching endpoint is listed — configuring
`strategy-predicate.without-body` is unnecessary for this mode.

```yaml
logbook:
  strategy: without-body
```

This is a common baseline configuration — the whole service logs headers/metadata only, and
sensitive paths/headers are additionally excluded or obfuscated:

```yaml
logbook:
  strategy: without-body
  exclude:
    - /v3/api-docs/**
    - /swagger-ui/**
    - /actuator/**
    - /openapi
  obfuscate:
    headers:
      - x-access-token
      - x-id-token
    replacement: "***"
```

(`exclude` and `obfuscate` are standard Zalando Logbook properties, not specific to this starter —
they skip logging entirely for the listed paths and mask sensitive header/JSON values on whatever
still gets logged.)

#### Mode 2 — `with-request-body`

Responses are **always** logged without a body (`WithRequestBodyStrategy` never calls
`withBody()` on the response, matched or not). Requests are logged without a body too, **unless**
their path/method matches an entry in `strategy-predicate.with-request-body` — for those, the
request body is included (the strategy falls back to the `Strategy` interface's default
`request.withBody()`).

This is useful when you need to see what was *sent* to a specific endpoint (e.g. to debug a
malformed payload) without paying the cost of logging every response body.

```yaml
logbook:
  strategy: with-request-body
  strategy-predicate:
    with-request-body:
      - path: /api/orders/**
        methods:
          - POST
      - path: /internal-api/callback
        methods:
          - POST
```

With this config, an endpoint that accepts a business payload (e.g. `POST /api/orders/**`) logs
its inbound request body, while a credential-bearing endpoint such as `POST /api/auth/token` that
is **not** listed never has its request body logged — deliberately, since it holds secrets.
Responses for both are logged headers-only.

You can list multiple endpoints under the same strategy:

```yaml
logbook:
  strategy: with-request-body
  strategy-predicate:
    with-request-body:
      - path: /api/orders/**
        methods:
          - POST
      - path: /internal-api/request-metadata
        methods:
          - GET
          - POST
```

#### Mode 3 — `request-body-on-debug`

Behaves like mode 2 for path/method matching, but adds a runtime toggle: for endpoints listed in
`strategy-predicate.request-body-on-debug`, both the **request and the response** body are logged,
but only while the `RequestBodyOnDebugStrategy` logger is at `DEBUG` level; otherwise the strategy
explicitly strips the body (`withoutBody()`) even for a matched endpoint. Endpoints not listed are
always headers-only, independent of log level.

```yaml
logbook:
  strategy: request-body-on-debug
  strategy-predicate:
    request-body-on-debug:
      - path: /api/orders/**
        methods:
          - POST
      - path: /internal-api/upload-file/**
        methods:
          - POST

logging:
  level:
    com.epam.digital.data.platform.starter.logger.logbook.RequestBodyOnDebugStrategy: DEBUG
```

Raising the whole starter package to `DEBUG` also works and is more convenient when investigating
an incident, since it does not require knowing the exact class name:

```yaml
logging:
  level:
    com.epam.digital.data.platform.starter.logger: DEBUG
```

Because the log level can be changed at runtime (e.g. via a Spring Cloud Config refresh or an
actuator `/loggers` endpoint), this mode lets you temporarily enable full request/response body
logging for the pre-configured endpoints without redeploying, then turn it back off by dropping
the level to `INFO` again — the endpoint list itself does not need to change.

### PII Masking

Optional PII (Personally Identifiable Information) field masking. **Disabled by default.**

**Environment variables:**

| Variable | Default | Description |
|---|---|---|
| `LOG_MASKING_APPENDER` | `CONSOLE` | Set to `MASKED_CONSOLE` to enable masking |
| `LOG_PII_MASK_PATTERN` | `(?i)(password\|passwd\|pin\|voen\|drfo\|edrpou\|rnokpp)(\s*[:=]\s*)\S+` | Regex pattern (optional override) |
| `LOG_PII_MASK_REPLACEMENT` | `$1$2***` | Replacement string (optional override) |

**Enable masking:**

```yaml
env:
  - name: LOG_MASKING_APPENDER
    value: "MASKED_CONSOLE"
```

This masks the default sensitive fields — `password`, `passwd`, `pin`, `voen`, `drfo`, `edrpou`,
`rnokpp` — wherever they appear as `key: value` or `key=value` in a log message, e.g.
`password=secret123` → `password=***`.

`LOG_PII_MASK_PATTERN` and `LOG_PII_MASK_REPLACEMENT` are optional and only needed if you want to
customize which fields are matched or how the replacement is formatted.

### Test execution

* Tests could be run via maven command:
  * `mvn verify` OR using appropriate functions of your IDE.
  
### License

The ddm-starter-logger is Open Source software released under
the [Apache 2.0 license](https://www.apache.org/licenses/LICENSE-2.0).