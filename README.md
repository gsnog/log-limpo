# Clean Log

Plugin for IntelliJ-based IDEs (2023.3 or newer) that makes the log in the **Run/Debug** consoles easier to read.

## Install from disk

1. Settings > Plugins > gear icon > **Install Plugin from Disk...**
2. Select `clean-log-1.0.3.zip` (do not unzip it).
3. Run your program again. Turn it on or off in **Tools > Clean Log** (applies to new lines).

## Labels

| Label | Origin |
|---|---|
| APP | your code |
| SPRNG / SEC | Spring / Spring Security |
| JPA / SQL | Hibernate and JPA / SQL statements |
| H2 / DB / MIGR | H2 / Hikari, drivers and Spring Data / Flyway and Liquibase |
| WEB / QUEUE | Tomcat, Jetty, Netty / Kafka, RabbitMQ |
| JAVA / LIB | JDK / other libraries |

Your project's package is learned from Spring Boot's "Starting ... using Java" line.
Without it, any package that is not a known library is labeled APP.

## Terminal

The plugin does not apply to the Terminal tool window. Use `clean-log-terminal.jar` (Java 17+) there:

    java -jar clean-log-terminal.jar mvn spring-boot:run

Add `--all` before the command to only add colors, without shortening anything.

## Development

- Colors: `src/main/java/br/loglimpo/Cores.java`
- Libraries and labels: `src/main/java/br/loglimpo/Origem.java`
- `buildPlugin` creates the zip in `build/distributions`; `runIde` opens a test IDE (Gradle 9, Java 17+).
- Parser test: run the `main` method of `AnalisadorTeste`.

## License

MIT
