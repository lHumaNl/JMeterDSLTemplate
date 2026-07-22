# AGENTS.md

## Project purpose

This repository is an evolving Gradle template for load tests built with JMeter Java DSL. Optimize
for an ergonomic, explicit test-plan structure that remains familiar to a JMeter GUI practitioner.
Discuss material restructuring before implementation unless the user has explicitly approved it.

## Fixed project decisions

- Keep application and helper code in `src/test/java` and resources in `src/test/resources`.
- Use Java 17, JUnit 5, JMeter Java DSL 2.2, and JMeter 5.6.3 as resolved by the DSL.
- Use package root `com.human.performance`.
- Keep executable plans tagged `load`; ordinary `test` must exclude them.
- Keep independent `code` and `yaml` load entry points and Gradle tasks.
- Do not infer run modes, workload models, config elements, or reporting behavior.
- Keep at most one explicitly configured JTL writer per plan.
- Keep View Results Tree explicit and limited; use it only for local troubleshooting.
- Use JMeter's built-in `InfluxdbBackendListenerClient` through `influxDbListener(...)` for
  periodically aggregated metrics. Do not add InfluxDB 2 token configuration.
- Do not add SLA checks, HTML reporter, smoke mode/tasks, or a load confirmation gate unless asked.
- Do not add Free-Form Arrivals or Stepping Thread Group through raw string properties.

## Current architecture

```text
src/test/java/com/human/performance/
├── config|samplers|scenarios|threadgroups|plans/  # application-only examples
├── api/                                             # public typed template API
└── internal/                                        # YAML/JMeter/validation/contracts

src/test/resources/
├── config/debug/  # small explicit troubleshooting overrides
├── config/load/   # independent load overrides
└── payloads/
```

Important entry points:

- `build.gradle` — dependencies and `loadCode`/`loadYaml` tasks.
- `TemplatePlanFactory` — optional variables/elements and visibly separated lifecycle/main groups.
- `ConfigElements` — explicit global HTTP, JTL, Results Tree, and Influx entries.
- `ThreadGroups` — CLOSED users, request RPS, iteration arrivals, and fixed iterations.
- `YamlTestConfig` — public facade; parsing and merge implementation are internal.
- `ApplicationCodeLoadTest` and `ApplicationYamlLoadTest` — independent executable examples.
- `README.md` — commands, schemas, semantics, and extension guidance.

## Workload semantics

- `closed`: concurrent users through `threadGroup()` with repeated ramp/hold stages.
- `rps`: sampler starts per second through `rpsThreadGroup()`.
- `arrivals`: thread-group iterations per second through
  `rpsThreadGroup().counting(ITERATIONS)`; this is not Free-Form Arrivals Thread Group.
- `iterations`: standard JMeter threads multiplied by iterations.

Java always selects the thread-group type. YAML only supplies named settings, which Java binds to a
specific builder and scenario without a string scenario registry. There is no global workload model.
Main thread groups are a list and may use JMeter's sequential test-plan option. Setup and teardown
are explicit Java DSL groups. YAML lifecycle overrides may change only threads and iterations.

## Configuration and reporting

- `TemplatePlanFactory.builder()` adds no JMeter element for omitted entries.
- YAML has an optional manifest reference for each of variables, elements, and workload. Includes do
  not recurse. Unknown fields and malformed values fail.
- YAML workload contains named settings without model or type fields. Builder-specific schema
  validation happens when Java selects `closed`, `rps`, `arrivals`, or `iterations`.
- Practitioner-facing application packages use only `api` types. Raw YAML maps, mapping
  implementations, validation, adapters, helpers, and contract tests stay under `internal`.
- YAML elements are global-only. CSV is not automatically added.
- HTTP protocol, host, and port may contain JMeter expressions. A narrow typed adapter preserves a
  string port because Java DSL 2.2 only exposes `port(int)` publicly.
- Results Tree, JTL, and Influx are always explicit.
- Influx URL fields are protocol, host, string port, and endpoint; database and paired basic-auth
  fields are optional. Example configuration must not contain secrets.
- `summaryOnly=false` in JMeter's Influx backend means per-label aggregates, not raw SampleResults.

## Gradle and environment

Verification commands:

```powershell
.\gradlew.bat clean test --no-daemon --warning-mode all
.\gradlew.bat tasks --group verification --no-daemon
```

Load commands:

```powershell
.\gradlew.bat loadCode
.\gradlew.bat loadYaml "-Pload.config=src/test/resources/config/load/test-plan.yaml"
```

Never run a load task against an external or shared service without explicit permission. Quote
PowerShell `-P...` arguments containing URLs or special characters.

The repository contains Gradle Wrapper files. Do not add, remove, or regenerate them unless the user
explicitly changes that repository policy. This workspace has no Git metadata; do not claim commits,
branches, or diffs from Git.

## Change rules

1. Read `AGENTS.md`, `README.md`, `build.gradle`, and all relevant source/tests before planning.
2. Keep the design simple and familiar to a JMeter practitioner.
3. Preserve separation among config, samplers, scenarios, thread groups, and plans. Keep YAML
   mapping and narrow DSL adapters package-private behind the public config facade.
4. Add focused contract tests for configuration validation and generated JMX structure.
5. Use contract tests or a controlled local target; never run load tasks during routine verification.
6. Run `clean test` and confirm ordinary `test` still excludes `load`.
7. Update README when commands, YAML schema, workload semantics, or reporting behavior changes.
8. Do not commit, push, deploy, or perform unrelated destructive operations unless requested.
