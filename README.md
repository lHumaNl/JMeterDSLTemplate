# JMeter Java DSL Template

[Русская версия](README.ru.md)

This template builds a test plan in the familiar JMeter order: UDV → global Config Elements → Setup
Thread Groups → Main Thread Groups → Teardown Thread Groups → listeners. It uses Java 17, JUnit 5,
JMeter Java DSL 2.2, and SnakeYAML 2.4. All code remains under `src/test/java`, and resources remain
under `src/test/resources`.

## Clone the repository

```bash
git clone https://github.com/lHumaNl/JMeterDSLTemplate.git
cd JMeterDSLTemplate
```

## Architecture

Load testers edit only the `config`, `samplers`, `scenarios`, `threadgroups`, and `plans` packages.
The template ships neutral, self-contained Application API examples in those packages. Reusable
typed models and builders live under `com.human.performance.api`; YAML parsing, validation, JMeter
DSL adapters, and contract tests live under `com.human.performance.internal`. Application packages
do not import `internal`.

`ApplicationCodeLoadTest` and `ApplicationYamlLoadTest` are independent entry points tagged `code`
and `yaml`; both are also tagged `load`. The ordinary `test` task excludes the `load` tag.

### Project layout

```text
src/test/java/com/human/performance/
├── config/application/        # application variables and Config Elements
├── samplers/application/      # protocol requests
├── scenarios/application/     # workload-independent business flows
├── threadgroups/application/  # named application thread groups and Java defaults
├── plans/application/         # executable code and YAML entry points
├── api/                       # reusable typed template API
└── internal/                  # YAML parsing, validation, JMeter adapters, contract tests

src/test/resources/
├── config/debug/              # small troubleshooting overrides
├── config/load/               # load overrides
└── payloads/                  # request payloads
```

## Prerequisites

- JDK 17 or newer (`java -version` should report 17+);
- no separate JMeter installation is required — JMeter 5.6.3 is resolved through JMeter Java DSL;
- use the included Gradle Wrapper rather than a system Gradle installation.

## Commands

```bash
./gradlew clean test --no-daemon --warning-mode all
./gradlew tasks --group verification --no-daemon
./gradlew loadCode
./gradlew loadYaml -Pload.config=src/test/resources/config/debug/test-plan.yaml
./gradlew loadYaml -Pload.config=src/test/resources/config/load/test-plan.yaml
```

PowerShell:

```powershell
.\gradlew.bat clean test --no-daemon --warning-mode all
.\gradlew.bat tasks --group verification --no-daemon
.\gradlew.bat loadCode
.\gradlew.bat loadYaml "-Pload.config=src/test/resources/config/debug/test-plan.yaml"
.\gradlew.bat loadYaml "-Pload.config=src/test/resources/config/load/test-plan.yaml"
```

Do not run a load task until the target, workload, generator capacity, and listeners have been
reviewed.

## Minimal Java plan

The plan remains explicit and follows the JMeter tree order:

```java
var setup = ApplicationThreadGroups.prepare(1, 1);
var create = ApplicationThreadGroups.create(ApplicationThreadGroups.createDefaults());
var read = ApplicationThreadGroups.reads(ApplicationThreadGroups.readsDefaults());
var teardown = ApplicationThreadGroups.cleanup(1, 1);

TemplatePlanFactory.builder()
    .variables(ApplicationConfig.variables())
    .configElements(ApplicationConfig.elements(Path.of("build/results/code/run.jtl")))
    .setupThreadGroups(List.of(setup))
    .threadGroups(List.of(create, read))
    .teardownThreadGroups(List.of(teardown))
    .runThreadGroupsConsecutively(false)
    .build()
    .run();
```

## Code-first plans and YAML overrides

Java always defines the plan composition, thread-group types, scenarios, samplers, ordering, and
defaults. YAML can only override existing typed slots, UDV values, and named thread groups. An
element or thread group that is absent from the active Java plan is ignored with a WARN containing
its manifest location and name. Thread-group matching is case-sensitive. YAML cannot rename a
thread group and contains no `mode`, workload `model`, scenario registry, or run mode.

The `test-plan.yaml` manifest has optional relative references to `variables`, `elements`, and
`workload`; `{}` is valid. Includes are not recursive. Ready-to-use examples are provided under
`config/debug` and `config/load`. Java does not evaluate UDV values or JMeter functions, so values
such as `${basePort}` and `${__UUID()}` are preserved in generated JMX.

Override precedence is:

```text
YAML override → Java value → typed-model default
```

YAML never creates a missing Java element, listener, variable, or thread group. For example, an
`influx` section is ignored with a WARN when the selected Java plan has no Influx listener slot.

### Split YAML example

`test-plan.yaml`:

```yaml
variables: variables.yaml
elements: elements.yaml
workload: workload.yaml
```

`variables.yaml`:

```yaml
baseProtocol: https
baseHost: service.example
basePort: 443
requestId: "${__UUID()}"
```

`elements.yaml` (all sections are optional and can only override existing Java slots):

```yaml
httpDefaults:
  protocol: "${baseProtocol}"
  host: "${baseHost}"
  port: "${basePort}"
  connectionTimeout: 10s
  responseTimeout: 30s
headers:
  Accept: application/json
cookieManager:
  clearEachIteration: true
  policy: STANDARD
cacheManager: {}
jtl:
  path: build/results/load/run.jtl
  allFields: false
  saveAsXml: false
  logOnly: ALL
  fields:
    TIMESTAMP: true
    ELAPSED_TIME: true
    LABEL: true
    RESPONSE_CODE: true
    SUCCESS: true
  variables: [requestId]
influx:
  protocol: http
  host: localhost
  port: "8086"
  endpoint: /write
  database: jmeter
  application: application-api
  measurement: jmeter
  samplersRegex: ".*"
  percentiles: [90, 95, 99]
  customTags:
    environment: example
```

`workload.yaml`:

```yaml
threadGroups:
  application-create:
    maxThreads: 100
    stages:
      - iterationsPerSecond: 5
        ramp: 30s
        hold: 5m
      - iterationsPerSecond: 10
        ramp: 30s
        hold: 10m
  application-read:
    threads: 5
    iterations: 20
setupThreadGroups:
  prepare-data:
    threads: 1
    iterations: 1
teardownThreadGroups:
  cleanup:
    threads: 1
    iterations: 1
```

### Registering another YAML profile

The bundled YAML entry point explicitly recognizes the debug and load manifests in
`ApplicationConfig.yamlElements(...)`. This is intentional: Java, not a directory name or YAML
field, decides which listeners and Config Elements exist. To add another manifest, add an explicit
Java branch/profile there and define its base `ConfigElements`; otherwise the entry point fails with
`Java plan has no explicit YAML profile`.

## Workload and lifecycle

- **CLOSED** — concurrent users with one or more stages;
- **RPS** — sampler starts per second, with stages and `maxThreads`;
- **ARRIVALS** — iterations per second through `counting(ITERATIONS)`, with stages and `maxThreads`;
- **ITERATIONS** — `threads × iterations`.

Java selects the workload type through a typed builder. YAML durations accept only `s`, `m`, and
`h`; ramp duration must be non-negative, while hold duration and targets must be positive. Setup and
teardown use genuine JMeter lifecycle thread groups. YAML may override only their `threads` and
`iterations`. The template does not provide hidden thread-variable transfer between lifecycle and
main groups.

`runThreadGroupsConsecutively(true)` enables sequential execution of main thread groups. Main groups
run in parallel by default.

## Config Elements and reporting

`ConfigElements` provides independent typed slots for HTTP Request Defaults, Headers, Cookie
Manager, Cache Manager, one JTL writer, View Results Tree, and the Influx backend listener. An
omitted slot produces no JMeter element.

HTTP ports are stored as strings. Literal ports are validated in the `1..65535` range, while JMeter
runtime expressions are preserved. Scoped Config Elements are created only in Java next to the
thread group or controller that uses them; YAML elements are global-only.

For scoped configuration, place the corresponding JMeter Java DSL element directly beside the
scenario in Java, for example:

```java
threadGroup("application-users")
    .children(
        httpHeaders().header("X-Flow", "create"),
        ApplicationScenarios.createAndGet()
    );
```

JTL writers, View Results Tree, and Influx listeners remain plan-wide and are not supported as
scoped configuration. YAML `elements` are always global.

### Cookies and cache

Cookie Manager supports clearing cookies between iterations and all cookie policies exposed by
JMeter Java DSL 2.2:

```java
CookieManagerConfig cookies = CookieManagerConfig.builder()
    .clearEachIteration(true)
    .policy(CookieManagerConfig.CookiePolicy.STANDARD)
    .build();

CacheManagerConfig cache = CacheManagerConfig.enabled();
```

Omit the corresponding `ConfigElements` builder method when the manager should not exist in the
test plan.

### JTL writer

JTL files never overwrite an existing file; the parent directory may be created automatically.
The common presets remain available:

```java
JtlWriterConfig.leanCsv(path);
JtlWriterConfig.detailedXml(path);
```

The builder supports success/error filtering, every save field exposed by JMeter Java DSL 2.2, and
sample variables:

```java
JtlWriterConfig errors = JtlWriterConfig.builder(path)
    .logOnly(JtlWriterConfig.SampleStatus.ERROR)
    .saveAsXml(true)
    .field(JtlWriterConfig.Field.REQUEST_HEADERS, true)
    .field(JtlWriterConfig.Field.RESPONSE_DATA, true)
    .variables("requestId", "tenantId")
    .build();
```

The equivalent optional YAML keys are `logOnly`, `fields`, and `variables`. Field names use the
`JtlWriterConfig.Field` enum names.

Keep detailed JTL logging limited to troubleshooting: response bodies, sampler data, and headers
increase generator CPU usage and file size, and several detailed fields are useful only with XML
output. JMeter sample variables are test-plan-wide; if multiple JTL writers configure them, JMeter
uses the last configured list. This template permits at most one JTL writer per plan.

### View Results Tree

`ViewResultsTreeConfig` explicitly creates JMeter's **View Results Tree** listener through
`resultsTreeVisualizer()`. It requires a positive result limit and is intended only for small local
troubleshooting runs:

```java
ViewResultsTreeConfig.builder()
    .limit(100)
    .build();
```

### Influx-compatible backend

Influx reporting uses JMeter's built-in `InfluxdbBackendListenerClient` and periodically sends
aggregated metrics. `summaryOnly=false` means per-label aggregates, not raw `SampleResult` objects.
Custom tags are explicit; no automatic workload tag or InfluxDB 2 token is added.

```java
InfluxBackendListenerConfig influx = InfluxBackendListenerConfig.builder()
    .protocol("http")
    .host("localhost")
    .port(8086)
    .endpoint("/write")
    .application("application-api")
    .measurement("jmeter")
    .samplersRegex(".*")
    .percentiles(90F, 95F, 99F)
    .customTag("environment", "example")
    .build();
```

Username and password are optional but must be supplied together through `basicAuth`. JMeter
expressions in credentials are preserved. Literal credentials become part of generated JMX, so do
not store secrets in source code or YAML.

## Troubleshooting

| Symptom | Cause and action |
|---|---|
| `JTL file already exists` | Choose a unique run directory or filename. The template never deletes or overwrites an existing JTL. |
| WARN says an override was ignored | The YAML variable, element slot, listener, or thread-group name does not exist in the active Java plan. Add it explicitly in Java or remove the override. |
| Workload schema error | The Java-selected model and YAML fields do not match: use `users`, `requestsPerSecond`, `iterationsPerSecond`, or `threads`/`iterations` as appropriate. |
| Duration validation error | Use a whole non-negative value with `s`, `m`, or `h`; hold durations must be positive. |
| `loadYaml requires -Pload.config=<test-plan.yaml>` | Pass the manifest path to Gradle, quoting the full `-P...` argument in PowerShell. |
| `Java plan has no explicit YAML profile` | Register the manifest explicitly in `ApplicationConfig.yamlElements(...)`. |
| View Results Tree is missing | Add `ViewResultsTreeConfig` to the active Java plan; YAML cannot create the listener. |

## Extending the template

Put application configuration in `config`, protocol requests in `samplers`, workload-independent
business flows in `scenarios`, named workload bindings in `threadgroups`, and final plan composition
in `plans`. Extend reusable public contracts under `api`; keep parsing, validation, JMeter adapters,
test helpers, and contract tests under `internal`.
