# Шаблон JMeter Java DSL

[English version](README.md)

Шаблон строит Test Plan в привычном JMeter-порядке: UDV → global Config Elements → Setup Thread
Groups → Main Thread Groups → Teardown Thread Groups → listeners. Используются Java 17, JUnit 5,
JMeter Java DSL 2.2 и SnakeYAML 2.4. Весь код находится в `src/test/java`, ресурсы — в
`src/test/resources`.

## Клонирование репозитория

```bash
git clone https://github.com/lHumaNl/JMeterDSLTemplate.git
cd JMeterDSLTemplate
```

## Архитектура

Нагрузочный тестировщик изменяет только пакеты `config`, `samplers`, `scenarios`, `threadgroups` и
`plans`. В поставке там находятся нейтральные примеры Application API. Переиспользуемые типизированные
модели и builders находятся в `com.human.performance.api`; YAML parser, validation, DSL adapters и
contract tests — в `com.human.performance.internal`. Application-пакеты не импортируют `internal`.

`ApplicationCodeLoadTest` и `ApplicationYamlLoadTest` — независимые entry points с тегами `code` и
`yaml`; оба также имеют тег `load`. Обычный `test` исключает `load`.

### Структура проекта

```text
src/test/java/com/human/performance/
├── config/application/        # переменные приложения и Config Elements
├── samplers/application/      # протокольные запросы
├── scenarios/application/     # бизнес-потоки без привязки к нагрузке
├── threadgroups/application/  # именованные TG и Java defaults
├── plans/application/         # исполняемые code/YAML entry points
├── api/                       # переиспользуемый typed API шаблона
└── internal/                  # YAML, validation, JMeter adapters, contract tests

src/test/resources/
├── config/debug/              # небольшие troubleshooting overrides
├── config/load/               # load overrides
└── payloads/                  # тела запросов
```

## Требования

- JDK 17 или новее (`java -version` должен показывать 17+);
- отдельная установка JMeter не требуется — JMeter 5.6.3 разрешается через JMeter Java DSL;
- используйте Gradle Wrapper из репозитория, а не системную установку Gradle.

## Команды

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

Не запускайте load-задачи без проверки цели, профиля и listeners.

## Минимальный Java Test Plan

План остаётся явным и повторяет порядок JMeter tree:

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

## Code-first и YAML

Java всегда определяет состав плана, типы TG, scenarios, samplers, порядок и defaults. YAML может
только переопределить существующие slots, UDV и именованные TG. Неизвестный для активного Java-плана
элемент или TG игнорируется с WARN, содержащим manifest/location и имя. Matching TG регистрозависим;
YAML не переименовывает TG и не содержит `mode`, `model`, scenario registry или run mode.

Manifest `test-plan.yaml` имеет необязательные относительные ссылки `variables`, `elements` и
`workload`; `{}` допустим. Includes не рекурсивны. Готовые комплекты находятся в `config/debug` и
`config/load`. Значения UDV и функции JMeter не вычисляются Java: `${basePort}` и `${__UUID()}`
сохраняются в JMX.

Приоритет значений:

```text
YAML override → Java value → typed-model default
```

YAML никогда не создаёт отсутствующий Java element, listener, variable или thread group. Например,
секция `influx` будет проигнорирована с WARN, если в выбранном Java-плане отсутствует slot Influx
listener.

### Пример split YAML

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

`elements.yaml` — все секции необязательны и могут переопределять только существующие Java slots:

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

### Регистрация нового YAML-профиля

Bundled YAML entry point явно распознаёт debug и load manifests в
`ApplicationConfig.yamlElements(...)`. Это сделано намеренно: именно Java, а не имя директории или
поле YAML, определяет наличие listeners и Config Elements. Для нового manifest добавьте явную
Java-ветку/profile и его базовый `ConfigElements`; иначе entry point завершится ошибкой
`Java plan has no explicit YAML profile`.

## Нагрузка и lifecycle

- CLOSED — concurrent users, несколько stages;
- RPS — sampler starts/s, несколько stages и `maxThreads`;
- ARRIVALS — iterations/s через `counting(ITERATIONS)`, несколько stages и `maxThreads`;
- ITERATIONS — `threads × iterations`.

Тип выбирает Java-builder. YAML durations допускают только `s`, `m`, `h`; ramp неотрицательный,
hold и target положительные. Setup/teardown создаются настоящими JMeter lifecycle TG; YAML меняет у
них только `threads`/`iterations`. Автоматической передачи thread variables нет.
`runThreadGroupsConsecutively(true)` включает последовательный запуск main TG; по умолчанию они
параллельны.

## Config Elements и reporting

`ConfigElements` содержит независимые typed slots: HTTP Defaults, Headers, Cookie/Cache Manager,
один JTL writer, ограниченный View Results Tree и Influx backend listener. Cookie Manager позволяет
явно выбрать cookie policy, Cache Manager включается через `CacheManagerConfig.enabled()`. Omitted
slot отсутствует в JMX.
HTTP port хранится строкой: literal проверяется в диапазоне 1..65535, runtime expression сохраняется.
Scoped config создаётся только Java-кодом рядом с TG/controller; YAML elements — global-only.

Для scoped configuration разместите соответствующий элемент JMeter Java DSL непосредственно рядом
со сценарием:

```java
threadGroup("application-users")
    .children(
        httpHeaders().header("X-Flow", "create"),
        ApplicationScenarios.createAndGet()
    );
```

JTL writer, View Results Tree и Influx listener остаются plan-wide и не поддерживаются как scoped
configuration. YAML `elements` всегда global.

JTL не перезаписывает существующий файл; parent directory создаётся автоматически. Его builder
поддерживает фильтр SUCCESS/ERROR, отдельные сохраняемые поля и sample variables; presets
`leanCsv`/`detailedXml` оставлены для частых сценариев. `ViewResultsTreeConfig` добавляется только
явно и предназначен для малой локальной отладки. Influx использует встроенный
`InfluxdbBackendListenerClient` и периодические агрегаты; `summaryOnly=false` означает per-label
aggregates, не raw samples. Поддержаны custom tags, но нет автоматического workload tag и InfluxDB 2
token. Username/password задаются только парой. Runtime expressions credentials сохраняются, а
literal credentials попадут в JMX — не храните секреты в исходниках/YAML.

Подробный JTL следует использовать только для troubleshooting: response body, sampler data и
headers увеличивают нагрузку на генератор и размер файла; некоторые подробные поля полезны только в
XML. Sample variables в JMeter задаются на уровне всего Test Plan. Если несколько JTL writers
настраивают их, используется последний список. Шаблон допускает не более одного JTL writer на план.

## Диагностика проблем

| Симптом | Причина и действие |
|---|---|
| `JTL file already exists` | Выберите уникальную run directory или имя файла. Шаблон не удаляет и не перезаписывает существующий JTL. |
| WARN об ignored override | YAML variable, element slot, listener или TG отсутствует в активном Java-плане. Явно добавьте его в Java либо удалите override. |
| Ошибка workload schema | Java-модель и YAML-поля не совпадают: используйте `users`, `requestsPerSecond`, `iterationsPerSecond` либо `threads`/`iterations`. |
| Ошибка duration | Используйте целое неотрицательное значение с `s`, `m` или `h`; hold должен быть положительным. |
| `loadYaml requires -Pload.config=<test-plan.yaml>` | Передайте путь manifest в Gradle; в PowerShell заключайте весь аргумент `-P...` в кавычки. |
| `Java plan has no explicit YAML profile` | Явно зарегистрируйте manifest в `ApplicationConfig.yamlElements(...)`. |
| View Results Tree отсутствует | Добавьте `ViewResultsTreeConfig` в активный Java-план; YAML не может создать listener. |

## Расширение

Добавляйте application config в `config`, протокольные запросы в `samplers`, бизнес-потоки без
интенсивности в `scenarios`, именованные workload bindings в `threadgroups`, а сборку плана — в
`plans`. Общий публичный контракт расширяйте в `api`, техническую реализацию и contract tests — в
`internal`.
