# 🎓 Workshop Registration System

![Java](https://img.shields.io/badge/Java-25-orange?logo=openjdk&logoColor=white)
![Spring](https://img.shields.io/badge/Spring_Framework-6.2-6DB33F?logo=spring&logoColor=white)
![Maven](https://img.shields.io/badge/Maven-multi--module-C71A36?logo=apachemaven&logoColor=white)
![Tester](https://img.shields.io/badge/tester_3.0-19%2F19_passed-brightgreen)
![Exercise](https://img.shields.io/badge/EX3-Spring_Evolution-blue)

A small Java system for managing a university workshop program: instructors,
students, workshops, and the teams that students form to register to a workshop.

The project grows from exercise to exercise:

| Exercise | Tag | What it added |
|---|---|---|
| 🟦 EX1 – Vanilla | `EX1-Vanilla` | The system itself, in plain Java |
| 🟥 EX2 – Maven Evolution | `EX2-Maven-Evolution` | A multi-module Maven build, logging, e-mail validation, JSON export, CSV import |
| 🟩 EX3 – Spring Evolution | `EX3-Spring-Evolution` | The system is built and wired by Spring, plus new team rules |

## ✨ What the system does

- 🧑‍🏫 Registers instructors and students (each with a unique id and a valid e-mail).
- 📚 Creates workshops and assigns an instructor to each one.
- 👥 Lets students form a team and register it to a workshop.
- 🔎 Answers questions such as "which students are free?" or "who are the students of this instructor?".
- 💾 Exports instructors, students and teams to JSON files, and imports students from a CSV file.

### 📏 The rules for teams

- 👥 A team has **1 to 3 students**.
- 🙋 A student can be in **one team only**.
- 🏫 A team can register only to a workshop that **already has an instructor**.
- 🔢 An instructor can have **at most 5 students**, counted over all of their workshops.

> [!IMPORTANT]
> An operation that breaks a rule is rejected and changes nothing.

The three numbers are not written in the code. They are settings in
`core/logic-impl/src/main/resources/application.properties`:

```diff
+ team.min-students=1
+ team.max-students=3
+ instructor.max-students=5
```

> [!WARNING]
> If the settings make no sense (for example a minimum larger than the maximum),
> the application refuses to start and explains why.

## 🧱 How it is organized

The project has three parts:

- **model-impl**: the data objects (instructor, student, workshop, team).
- **logic-impl**: the rules of the system.
- **app**: the command-line program, `workshop-cli`.

Inside the logic, the work is split into layers, and each layer talks only to the one below it:

```mermaid
flowchart TD
    A["WorkshopSystemImpl<br/>the entry point: passes every request on"] --> B["Managers<br/>the rules: instructors, students, workshops,<br/>teams, export, import"]
    B --> C[("Repository<br/>the only place where data is stored")]
    style A fill:#6DB33F,color:#fff,stroke:#4a7d2b
    style B fill:#1E88E5,color:#fff,stroke:#1565c0
    style C fill:#FB8C00,color:#fff,stroke:#e65100
```

Spring creates all of these parts and connects them. No part creates another
part by itself. Thanks to this split, the storage can later be replaced by a
database without changing the rules.

> [!NOTE]
> `WorkshopSystemFactory` lets a program that doesn't use Spring, such as the
> course tester, get a ready-to-use system. Every call gives a new, empty
> system of its own.

## 🛠️ Requirements

- ☕ Java 25
- 🪶 Maven 3.9 or later

## 📦 One-time setup

The course jars are not on the internet, so install them once into your local
Maven repository. Put them in a `lib/` folder in the project, then run from the
project folder:

```shell
mvn install:install-file "-Dfile=lib/model-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=model" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"
mvn install:install-file "-Dfile=lib/logic-2.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=logic" "-Dversion=2.0" "-Dpackaging=jar" "-DgeneratePom=true"
mvn install:install-file "-Dfile=lib/workshop-tester-3.0.jar" "-DgroupId=patmal.workshops" "-DartifactId=workshop-tester" "-Dversion=3.0" "-Dpackaging=jar" "-DgeneratePom=true"
```

## ✅ Build and test

```shell
mvn clean install
```

This builds everything, creates `app/target/workshop-cli.jar`, and runs the
course tester automatically.

> [!TIP]
> The build succeeds only if the tester prints `RESULT: ALL OK`.

To run the tester by hand (on Linux or macOS, use `:` instead of `;`):

```shell
java -cp "lib/workshop-tester-3.0.jar;app/target/workshop-cli.jar" patmal.workshops.main.Main
```

## ▶️ Run the program

```shell
java -jar app/target/workshop-cli.jar
```

The program creates some demo instructors, workshops and teams, imports the
students from `students.csv`, and writes `instructors.json`, `students.json`
and `teams.json` to the current folder. You can also give it your own CSV file
(with the header `id,name,email`):

```shell
java -jar app/target/workshop-cli.jar students.csv
```

## ⭐ Bonus 8.1: change a setting from the command line

You can change a setting for one run without editing any file:

```shell
java "-Dteam.max-students=2" -jar app/target/workshop-cli.jar
```

> [!TIP]
> **Why this works:** Spring looks up each setting in a list of sources, in order,
> and uses the first one that has it. Values given with `-D` (JVM system
> properties) come before `application.properties` in that list, so they win. The
> file is used only for settings that weren't given on the command line.

> [!NOTE]
> Running the tester this way makes its checks fail on purpose. Each test builds
> a team of 3 students, and with a maximum of 2 that team is now rejected. This
> shows that the setting really changed.

## ⭐ Bonus 8.2: a summary at the end

When the program ends, Spring shuts the system down, and the last line of the
log says what was in it:

```diff
+ Container closing: the system held 6 students, 2 teams and 3 workshops
```
