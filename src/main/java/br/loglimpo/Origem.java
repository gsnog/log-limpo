package br.loglimpo;

/**
 * De onde veio a linha. Para reconhecer mais uma biblioteca, acrescente o pacote dela aqui.
 * A ordem importa: o primeiro que combinar vence, então os pacotes mais específicos vêm antes.
 */
public enum Origem {
    APP("APP"),
    H2("H2", "org.h2", "h2database"),
    HIBERNATE("JPA", "org.hibernate", "jakarta.persistence", "org.springframework.orm", "org.springframework.data.jpa"),
    SEGURANCA("SECUR", "org.springframework.security"),
    BANCO("BANCO", "com.zaxxer.hikari", "org.postgresql", "com.mysql", "org.mariadb", "oracle.jdbc",
            "com.microsoft.sqlserver", "org.mongodb", "redis.clients", "io.lettuce",
            "org.springframework.jdbc", "org.springframework.data"),
    MIGRACAO("MIGR", "org.flywaydb", "liquibase"),
    SERVIDOR("WEB", "org.apache.catalina", "org.apache.coyote", "org.apache.tomcat", "org.apache.jasper",
            "org.eclipse.jetty", "io.undertow", "io.netty", "reactor.netty",
            "org.springframework.boot.web", "org.springframework.boot.tomcat"),
    MENSAGERIA("FILA", "org.apache.kafka", "org.springframework.kafka", "com.rabbitmq", "org.springframework.amqp"),
    SPRING("SPRNG", "org.springframework"),
    JAVA("JAVA", "java", "javax", "jakarta", "jdk", "sun", "com.sun"),
    OUTRA("LIB", "org.apache", "com.fasterxml", "ch.qos.logback", "org.slf4j", "io.micrometer", "io.quarkus",
            "org.junit", "org.mockito", "org.gradle", "org.jboss", "net.bytebuddy", "com.google", "kotlin", "lombok"),
    SQL("SQL");

    /** Texto da etiqueta, com no máximo 5 letras. */
    public final String etiqueta;
    private final String[][] pacotes;

    Origem(String etiqueta, String... pacotes) {
        this.etiqueta = etiqueta;
        this.pacotes = new String[pacotes.length][];
        for (int i = 0; i < pacotes.length; i++) this.pacotes[i] = pacotes[i].split("\\.");
    }

    public boolean ehBiblioteca() {
        return this != APP && this != SQL;
    }

    /** Biblioteca conhecida dona desta classe, ou null. Aceita nomes abreviados, como o.s.b.w.Classe. */
    static Origem daBiblioteca(String classe) {
        String[] partes = classe.split("\\.");
        String nome = partes[partes.length - 1];
        // O Spring corta nomes longos e às vezes sobra só a classe
        if (partes.length == 1 && (nome.contains("Jpa") || nome.contains("Hibernate"))) return HIBERNATE;
        if (combina(partes, new String[]{"org", "springframework"})) {
            if (nome.startsWith("H2")) return H2; // ex.: o.s.b.a.h2.H2ConsoleAutoConfiguration
            // Abreviado, "o.s.s" pode ser security ou scheduling; o nome da classe desempata
            if (partes.length > 2 && partes[2].equals("s")) return nome.contains("Security") ? SEGURANCA : SPRING;
        }
        for (Origem origem : values()) {
            for (String[] pacote : origem.pacotes) if (combina(partes, pacote)) return origem;
        }
        return null;
    }

    static boolean combina(String[] classe, String[] pacote) {
        if (classe.length < pacote.length || classe.length == 1 && pacote.length == 1 && !classe[0].equals(pacote[0])) {
            return false;
        }
        for (int i = 0; i < pacote.length; i++) {
            String parte = classe[i];
            boolean inicial = parte.length() == 1 && pacote.length > 1 && pacote[i].startsWith(parte)
                    || i == 0 && parte.isEmpty() && pacote.length > 1; // ".s.d.r.X": a primeira letra foi cortada
            if (!parte.equals(pacote[i]) && !inicial) return false;
        }
        // "o.h.X" serve para org.h2 e org.hibernate; na dúvida fica com o Hibernate, que é quem loga mais.
        return !(pacote.length == 2 && pacote[1].equals("h2") && classe[1].equals("h"));
    }
}
