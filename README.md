# Workshop Registration System

A multi-module Maven project that implements the `patmal.workshops` API 2.0
with the Spring Framework (EX3 – Spring Evolution). It continues EX2 – Maven
Evolution: the build is the same multi-module Maven build, and the logic is now
made of Spring beans.

## Requirements

- JDK 25
- Maven 3.9 or later

## Project structure

```
root                    aggregator + top parent          (pom)
|-- core                aggregator + parent of the impls (pom)
|   |-- model-impl      implementation of the model interfaces  (jar)
|   `-- logic-impl      implementation of WorkshopSystem       (jar)
`-- app                 the runnable application, workshop-cli (jar)
```

| Module       | Parent | Depends on                                                                                                   |
|--------------|--------|--------------------------------------------------------------------------------------------------------------|
| `model-impl` | `core` | `patmal.workshops:model`                                                                                     |
| `logic-impl` | `core` | `model-impl`, `patmal.workshops:logic`, `patmal.workshops:model`, the libraries below                        |
| `app`        | `root` | `logic-impl` (plus the APIs and Spring classes it uses directly), `patmal.workshops:workshop-tester` (test scope) |

Inside `logic-impl`:

```
patmal.workshops.student.impl
|-- WorkshopSystemFactory          the bridge for the tester (not a bean)
`-- logic
    |-- WorkshopConfig             @Configuration, @ComponentScan, @PropertySource
    |-- WorkshopSystemImpl         the facade (bean)
    |-- manager                    InstructorManager, StudentManager, WorkshopManager,
    |                              TeamManager, ExportManager, ImportManager (beans)
    `-- repository                 WorkshopRepository (interface),
                                   InMemoryWorkshopRepository (bean)
src/main/resources/application.properties   the settings
```

All modules use the groupId `patmal.workshops.student.impl` and the version
`1.0-SNAPSHOT`, both declared once in the root `pom.xml`. Every other version
(the API jars, the tester, the libraries, the plugins) is a property in the root
`pom.xml`, managed in its `<dependencyManagement>` / `<pluginManagement>`, and the
child modules never repeat a version.

### Libraries

| Library                                          | Used for                                    | Scope in `logic-impl` |
|--------------------------------------------------|---------------------------------------------|-----------------------|
| `org.springframework:spring-context`             | the Spring container and its annotations    | compile               |
| `jakarta.annotation:jakarta.annotation-api`      | `@PostConstruct` and `@PreDestroy`          | compile               |
| `org.apache.logging.log4j:log4j-api`             | logging (the code uses the API)             | compile               |
| `org.apache.logging.log4j:log4j-core`            | logging (the implementation)                | runtime               |
| `commons-validator:commons-validator`            | e-mail validation                           | compile               |
| `com.fasterxml.jackson.core:jackson-databind`    | the three JSON exports                      | compile               |
| `org.apache.commons:commons-csv`                 | the CSV import (bonus)                      | compile               |

- **Spring BOM.** The versions of all the `spring-*` jars come from
  `org.springframework:spring-framework-bom`, which the root pom imports into its
  `<dependencyManagement>`. All the Spring jars therefore always have the same
  version (`spring.version`).
- **`commons-codec`** is not used directly. It is brought in by `commons-csv` and is
  managed in the root pom to override the vulnerable version that `commons-csv`
  brings (CVE-2026-119078).
- **`commons-logging`** is excluded from `commons-validator`. Spring brings
  `spring-jcl`, which provides the same `org.apache.commons.logging` API. With
  both on the class path, Spring prints a warning, and the uber jar would hold
  the same classes twice.

Run `mvn dependency:tree` to see every transitive dependency and which library
brought it.

## What changed in EX3

### The layers

The logic is split into layers. Each layer knows only the one below it:

```
WorkshopSystemImpl          facade: no rules, no data, only delegates
        |
  the managers              the rules, one manager per area
        |
WorkshopRepository          interface: the only place that stores and finds data
        |
InMemoryWorkshopRepository  implementation: the data in LinkedHashMaps
```

- **Facade: `WorkshopSystemImpl`.** It is still the implementation of
  `WorkshopSystem`, but each of its methods only calls the manager of its area.
- **Managers** (package `...logic.manager`):

  | Manager             | Rules and queries                                                                 |
  |---------------------|-----------------------------------------------------------------------------------|
  | `InstructorManager` | create (unique id, valid e-mail), find                                            |
  | `StudentManager`    | create (unique id, valid e-mail), find, the free students                         |
  | `WorkshopManager`   | create, find, associate a workshop with an instructor                             |
  | `TeamManager`       | create (all the team rules, see below), find, the students of a workshop / of an instructor |
  | `ExportManager`     | the three JSON exports                                                            |
  | `ImportManager`     | the CSV import; every line goes through `StudentManager`, so the same rules apply |

  The managers keep no data. They read everything from the repository, and they
  save an object again after changing it (for example after setting a student's
  team).
- **Repository: `WorkshopRepository`.** This is the only place that stores and
  finds the instructors, students, workshops and teams, and it hands out the ids
  of workshops and teams (`nextWorkshopId()`, `nextTeamId()`). A manager asks for
  an id only after all the validation has passed, so a rejected operation never
  uses up an id. The interface exposes nothing in-memory specific, so in a later
  exercise it can be implemented with a database without changing the managers.
  `InMemoryWorkshopRepository` (`@Repository`) is the current implementation.

### Beans and constructor injection

- The facade and the managers are `@Component`s, and the repository is a
  `@Repository`. Spring creates them; nothing creates a bean with `new`.
- Each bean receives what it needs as parameters of its constructor, which is
  marked `@Autowired`, and keeps them in `final` fields. The managers depend on
  the `WorkshopRepository` interface, never on its implementation.
- The model classes (`StudentImpl`, `TeamImpl`, ...) stay plain objects, not
  beans.
- Each bean logs one line when it is created (`Bean created: ...`).

### `WorkshopConfig`

The configuration class of the system:

- **`@ComponentScan`** scans the package of `WorkshopConfig` and its sub-packages:
  the facade, the managers and the repository, and nothing else. The bridge and
  the model classes are outside this package, so they are never scanned.
- **`@PropertySource("classpath:application.properties")`** adds the settings
  file to Spring's `Environment`.

### The settings: `application.properties`

The file `core/logic-impl/src/main/resources/application.properties` is packed
into the jar:

| Setting                   | Value | Meaning                                                                            |
|---------------------------|-------|------------------------------------------------------------------------------------|
| `team.min-students`       | 1     | the fewest students in a team                                                      |
| `team.max-students`       | 3     | the most students in a team                                                        |
| `instructor.max-students` | 5     | the most students an instructor may have, counted over all the instructor's workshops |

- **Injected with `@Value`.** `TeamManager` receives the three settings in its
  constructor, with the same values as defaults
  (`@Value("${team.max-students:3}")`, ...), and logs them when it is created.
- **The rules in `createTeam`.** Besides the EX2 rules, `TeamManager` rejects a
  team that is too small or too big, a team for a workshop that has no instructor
  (a fixed rule, not a setting), and a team that would give the workshop's
  instructor too many students. All the rules are checked before the team id is
  taken, so a rejected team changes nothing.
- **The settings check (`@PostConstruct`).** When the `TeamManager` bean is
  created, it checks that the settings make sense:
  - `team.min-students` is at least 1;
  - `team.max-students` is not less than `team.min-students`;
  - `instructor.max-students` is at least 1 and not less than
    `team.min-students`, because otherwise no team could ever be created.

  Wrong settings throw an `IllegalStateException`, so the container fails to start
  instead of running with rules that can never be met. The application then
  stops with one clear message and exit code 1:

  ```
  ERROR [Main] workshop-cli failed to start: Invalid settings: team.max-students (3) must not be less than team.min-students (4)
  ```

## The bridge: `WorkshopSystemFactory`

The tester knows only the API: it cannot start a Spring container or know our
configuration class. In EX2 it created the system with `new`, but the facade now
needs its managers, and only Spring can provide them. The bridge connects the two
worlds:

```java
package patmal.workshops.student.impl;

public final class WorkshopSystemFactory {
    public static WorkshopSystem create() { ... }
}
```

- **What it does.** The tester loads this class by its fixed name and calls
  `create()`. Every call starts a new `AnnotationConfigApplicationContext` from
  `WorkshopConfig` and returns its `WorkshopSystem` bean. The caller never sees a
  Spring type.
- **A new container for every call.** Every system has its own beans and its own
  repository, so it starts empty, with workshop and team ids starting at 1, and it
  is independent of every other system. Nothing static holds a system or its data.
- **Closing the container.** The bridge does not close the container, because the
  system lives inside it and the caller still uses it. Instead it calls
  `registerShutdownHook()`, so the container is closed when the JVM exits (and the
  `@PreDestroy` method of bonus 8.2 runs).

`Main` does not use the bridge: it starts the container itself, in a
try-with-resources, and takes the `WorkshopSystem` bean from it.

## One-time setup: install the API jars into the local Maven repository

The API jars (`model-2.0.jar`, `logic-2.0.jar`) and the testers
(`workshop-tester-2.0.jar`, `workshop-tester-3.0.jar`) are not published on Maven
Central, so they must be installed into the local repository (`~/.m2/repository`)
once on every computer that builds the project. The build uses tester 3.0; tester
2.0 is kept for the EX2 tag.

1. Copy the four jars received with the exercises into a `lib/` folder in the
   root of the project (the folder is ignored by git):

   ```
   lib/model-2.0.jar
   lib/logic-2.0.jar
   lib/workshop-tester-2.0.jar
   lib/workshop-tester-3.0.jar
   ```

2. From the root of the project, run these exact commands:

   ```shell
   mvn install:install-file "-Dfile=lib/model-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"
   mvn install:install-file "-Dfile=lib/logic-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"
   mvn install:install-file "-Dfile=lib/workshop-tester-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=workshop-tester" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"
   mvn install:install-file "-Dfile=lib/workshop-tester-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=workshop-tester" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
   ```

Notes on the commands:

- **The `-D...` arguments are quoted** so the commands work unchanged in
  PowerShell, cmd and bash. Without the quotes, PowerShell can split an argument
  such as `-Dversion=2.0` at the dot.
- **Keep `-DgeneratePom=true`.** Each jar contains an embedded `pom.xml`
  whose parent (`patmal.workshops:workshops-aggregator:1.0-SNAPSHOT`) does not
  exist, and the tester's embedded pom also uses a different artifactId (`main`).
  Without the flag, maven-install-plugin 3.0.x–3.1.x (the version that Maven 3.9.x
  uses by default) installs that embedded pom. Every build that uses the jar then
  fails with `Failed to read artifact descriptor ... workshops-aggregator:pom:1.0-SNAPSHOT`.
  With the flag, every plugin version generates a minimal, clean pom for the
  coordinates above.
- Because the generated poms declare no dependencies, Maven does not know that
  `logic` uses `model`. Every module that uses `logic` therefore declares `model`
  explicitly as well.

To check the installation:

```shell
ls ~/.m2/repository/patmal/workshops/model/2.0 ~/.m2/repository/patmal/workshops/logic/2.0 ~/.m2/repository/patmal/workshops/workshop-tester/3.0
```

## Build

From the root of the project:

```shell
mvn clean install
```

This command:

1. Builds all the modules in dependency order: `root`, `core`, `model-impl`,
   `logic-impl`, `app`.
2. Packs the uber jar **`app/target/workshop-cli.jar`** in the `package` phase.
   The jar holds the application, our modules and all their compile and runtime
   dependencies (Spring included), and declares its main class.
3. Runs the workshop tester 3.0 in the `verify` phase (EX3 section 7.2). The
   tester finds our system through the bridge. A failing tester fails the build,
   so nothing is installed.

To build without running the tester, add `"-Dexec.skip"`.

## Run the application

From the root of the project:

```shell
java -jar app/target/workshop-cli.jar students.csv
```

The application starts the Spring container, takes the `WorkshopSystem` bean
from it, and fills the system with demo data: two instructors, three workshops,
the students of the CSV file, and teams of two. At least one student stays free.
It then writes `instructors.json`, `students.json` and `teams.json` to the
current folder; git ignores these three files. At the end the container is
closed.

- The argument is a UTF-8 CSV file with the header `id,name,email`. `students.csv`
  in the project root is a sample.
- Without an argument, the application imports the same demo students from the
  `students.csv` bundled in the jar:

  ```shell
  java -jar app/target/workshop-cli.jar
  ```

- The application logs the creation of every bean, every step at INFO level and
  every rejected operation at WARN level. The configuration is
  `app/src/main/resources/log4j2.xml`. To see only the warnings:

  ```shell
  java "-Dworkshops.log.level=warn" -jar app/target/workshop-cli.jar students.csv
  ```

## Check the implementation with the tester

The uber jar contains our implementation, the bridge, Spring and the API
classes. The tester needs nothing else. From the root of the project (on Linux
and macOS, use `:` instead of `;`):

```shell
java -cp "lib/workshop-tester-3.0.jar;app/target/workshop-cli.jar" patmal.workshops.main.Main
```

The run must end with `RESULT: ALL OK` (19 flows). The run also prints many log
lines: the tester creates a new system through the bridge for every flow, and
every operation is logged. Add `"-Dworkshops.log.level=warn"` after `java` to see
only the warnings.

## Bonus 8.1: change a setting without touching any file

A JVM system property overrides the value of `application.properties`:

```shell
java "-Dteam.max-students=2" -jar app/target/workshop-cli.jar
```

The log then shows
`Bean created: TeamManager (team.min-students=1, team.max-students=2, instructor.max-students=5)`.

Why it works: `@Value("${team.max-students:3}")` is resolved by Spring's
`Environment`, which searches a list of property sources in order and uses the
first one that has the key. The JVM system properties (`-D...`) and the
environment variables are in this list from the start. A `@PropertySource` file
is added at the end of the list, so a system property with the same name is
found first. The default after the `:` is used only when no source has the key.

The same works with the tester:

```shell
java "-Dteam.max-students=2" -cp "lib/workshop-tester-3.0.jar;app/target/workshop-cli.jar" patmal.workshops.main.Main
```

This run is expected to fail, and that is the proof: every flow starts from the
tester's reference model, which has a team of 3 students, and that team is now
rejected (`A team can have at most 2 students (team.max-students), but 3 were given`).

A wrong value given this way is caught by the settings check like a wrong value in
the file:

```shell
java "-Dteam.min-students=4" -jar app/target/workshop-cli.jar
```

## Bonus 8.2: a summary when the container closes

`InMemoryWorkshopRepository` has a `@PreDestroy` method. Spring calls it when the
container closes, and it logs what the system held at that moment. It is the
last line of the application's log:

```
INFO  [InMemoryWorkshopRepository] Container closing: the system held 6 students, 2 teams and 3 workshops
```

In the application, the container is closed at the end of the try-with-resources
in `Main`. The systems created through the bridge are closed by the shutdown hook
when the JVM exits, so the tester's run ends with one such line per system.

For these lines, `log4j2.xml` sets `shutdownHook="disable"`. The JVM runs all its
shutdown hooks at the same time. With Log4j's own hook enabled, Log4j could
already be stopped when a container's hook calls the `@PreDestroy` method, and its
line would be lost. The console writes every line immediately, so nothing is lost
by not stopping Log4j.

## Notes on the build

- **Uber jar (maven-shade-plugin).** The configuration does these things:
  - It sets `Main-Class` in the manifest.
  - It sets `Multi-Release: true`. Log4j, Jackson and the Commons libraries are
    multi-release jars, and without this attribute the JVM silently loads the
    fallback classes for older Java versions of these libraries instead of the
    versions meant for newer Java.
  - It merges the `META-INF/services` files and the `NOTICE` files of the
    libraries.
  - It merges Spring's `META-INF` files, which several Spring jars contain under
    the same name. Without merging, only one copy would be kept:
    - `META-INF/spring.handlers`, `spring.schemas` and `spring.tooling` have
      different keys in each jar, so they are appended one after the other.
    - `META-INF/spring/aot.factories` uses the same keys in several jars, and
      appended copies would hide each other (only the last value of a key is
      read). It is merged with `PropertiesMergingResourceTransformer`, which joins
      the values of each key. The transformer comes from
      `spring-boot-maven-plugin`, which is only a build-time dependency of the shade
      plugin. Nothing of Spring Boot is packed into the jar.
  - It keeps a single copy of the license text, because every library is under
    the Apache License 2.0. It also leaves out the libraries' `module-info.class`
    files and signatures.

  One overlap warning remains, on purpose: the six Spring jars each contain the
  same `META-INF/license.txt`. The copies are identical, so it does not matter
  which one is kept. None is left out, because the file also contains the licenses
  of the code that Spring bundles.

  Only `log4j-core` contains a Log4j plugin cache (`Log4j2Plugins.dat`), so no
  plugin-cache merging is needed. Test dependencies, the tester among them, are
  never packed into the jar.
- **Tester in the build (exec-maven-plugin).** The build uses the `exec` goal,
  which runs the tester in a separate JVM with the test class path of `app`. The
  `java` goal does not work for this tester, because it runs the tester inside
  Maven's own JVM, and the tester ends with `System.exit()`, which would stop
  Maven itself.
