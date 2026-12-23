# Log Limpo

Plugin para IntelliJ (2023.3 ou mais novo) que deixa o log da aba **Run/Debug** mais legível.

## Instalar

1. Settings > Plugins > engrenagem > **Install Plugin from Disk...**
2. Escolha `log-limpo-1.0.1.zip` (sem descompactar) e reinicie a IDE se ela pedir.
3. Rode o programa de novo. Para ligar ou desligar: **Tools > Log Limpo** (vale para as próximas linhas).

## Etiquetas

| Etiqueta | Origem |
|---|---|
| APP | seu código |
| SPRNG / SECUR | Spring / Spring Security |
| JPA / SQL | Hibernate e JPA / comandos SQL |
| H2 / BANCO / MIGR | H2 / Hikari, drivers e Spring Data / Flyway e Liquibase |
| WEB / FILA | Tomcat, Jetty, Netty / Kafka, RabbitMQ |
| JAVA / LIB | JDK / outras bibliotecas |

O pacote do seu projeto é descoberto pela linha "Starting ... using Java" do Spring Boot.
Sem essa linha, todo pacote que não é de biblioteca conhecida aparece como APP.

## Mudar

- Cores: `src/main/java/br/loglimpo/Cores.java`
- Bibliotecas e etiquetas: `src/main/java/br/loglimpo/Origem.java`

Depois, abra a pasta no IntelliJ e rode a tarefa `buildPlugin` (Gradle 9, Java 17+). O zip sai em
`build/distributions`. A tarefa `runIde` abre uma IDE separada para testar.

Teste do analisador: rode o `main` de `AnalisadorTeste`.

## Limite

Feito para a aba Run/Debug. Na aba Terminal as cores e etiquetas não aparecem.

## No terminal

`log-limpo-terminal.jar` faz o mesmo em qualquer terminal: `java -jar log-limpo-terminal.jar mvn spring-boot:run`.
Use `--tudo` antes do comando para não resumir nada (só colorir).
Fonte: `Terminal.java`, mais `Analisador`, `LinhaAnalisada`, `Trecho`, `Nivel` e `Origem`.
