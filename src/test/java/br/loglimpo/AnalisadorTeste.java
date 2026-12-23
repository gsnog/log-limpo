package br.loglimpo;

import java.util.List;

/** Teste simples, sem bibliotecas: rode o main. */
public final class AnalisadorTeste {
    private static int falhas;

    public static void main(String[] args) {
        String sb = "2026-12-22T18:22:01.104-03:00  %s 1 --- [loja] [           main] %s : %s";
        Analisador a = new Analisador();
        origem(a, sb, "com.example.loja.LojaApplication", "Starting LojaApplication using Java 21", Origem.APP);
        origem(a, sb, "c.e.loja.web.ProdutoController", "x", Origem.APP);
        origem(a, sb, "c.e.l.w.ProdutoController", "x", Origem.APP);
        origem(a, sb, "com.outra.coisa.Classe", "x", Origem.OUTRA);
        origem(a, sb, "o.s.b.w.embedded.tomcat.TomcatWebServer", "x", Origem.SERVIDOR);
        origem(a, sb, "o.a.c.c.C.[Tomcat].[localhost].[/]", "x", Origem.SERVIDOR);
        origem(a, sb, "o.s.web.servlet.DispatcherServlet", "x", Origem.SPRING);
        origem(a, sb, ".s.d.r.c.RepositoryConfigurationDelegate", "x", Origem.BANCO);
        origem(a, sb, "JpaBaseConfiguration$JpaWebConfiguration", "x", Origem.HIBERNATE);
        origem(a, sb, "o.h.e.t.j.p.i.JtaPlatformInitiator", "x", Origem.HIBERNATE);
        origem(a, sb, "org.hibernate.SQL", "x", Origem.HIBERNATE);
        origem(a, sb, "org.h2.server.TcpServer", "x", Origem.H2);
        origem(a, sb, "o.s.b.a.h2.H2ConsoleAutoConfiguration", "x", Origem.H2);
        origem(a, sb, "com.zaxxer.hikari.HikariDataSource", "x", Origem.BANCO);
        origem(a, sb, "o.s.s.web.DefaultSecurityFilterChain", "x", Origem.SEGURANCA);
        origem(a, sb, "o.s.s.c.ThreadPoolTaskScheduler", "x", Origem.SPRING);
        origem(a, sb, "o.apache.kafka.clients.NetworkClient", "x", Origem.MENSAGERIA);

        Analisador b = new Analisador();
        igual("app sem pacote conhecido", Origem.APP, b.analisar("10:00:00.123 [main] INFO  com.foo.Bar -- oi").origem());
        tipo(b, "2022-01-01 10:00:00.123  INFO 9 --- [  main] com.foo.Bar  : boot 2", Trecho.Tipo.NIVEL_INFO);
        tipo(b, "2026-12-22 18:22:01,123 WARN  [io.quarkus] (main) oi", Trecho.Tipo.TEXTO_AVISO);
        tipo(b, "[ERROR] COMPILATION ERROR :", Trecho.Tipo.TEXTO_ERRO);
        tipo(b, "SEVERE: quebrou", Trecho.Tipo.TEXTO_ERRO);
        tipo(b, "java.lang.IllegalStateException: x", Trecho.Tipo.TEXTO_ERRO);
        tipo(b, "Caused by: org.h2.jdbc.JdbcSQLException: x", Trecho.Tipo.TEXTO_ERRO);
        tipo(b, "Exception in thread \"main\" java.lang.Error", Trecho.Tipo.TEXTO_ERRO);
        tipo(b, "\tat com.foo.Bar.baz(Bar.java:1)", Trecho.Tipo.FRAME_APP);
        tipo(b, "\tat java.base/java.lang.Thread.run(Thread.java:1)", Trecho.Tipo.RUIDO);
        tipo(b, "\t... 12 more", Trecho.Tipo.RUIDO);
        tipo(b, "Hibernate: ", Trecho.Tipo.RUIDO);
        tipo(b, "    select p.id", Trecho.Tipo.SQL);
        for (String comum : List.of("", "\n", "Olá mundo", "INFORMATION schema", "total: 10", "    texto recuado")) {
            igual("sem destaque: " + comum, null, b.analisar(comum));
        }
        igual("dobra lib", Origem.JAVA, Analisador.bibliotecaDoFrame("\tat java.base/java.lang.Thread.run(Thread.java:1)\n"));
        igual("não dobra app", null, Analisador.bibliotecaDoFrame("\tat com.foo.Bar.baz(Bar.java:1)\n"));

        if (falhas > 0) throw new AssertionError(falhas + " falha(s)");
        System.out.println("Todos os testes passaram");
    }

    private static void origem(Analisador a, String formato, String logger, String msg, Origem esperada) {
        for (String nivel : List.of("INFO", "ERROR", "DEBUG")) {
            String linha = formato.formatted(nivel, logger, msg);
            LinhaAnalisada r = a.analisar(linha + "\r\n");
            igual(logger, esperada, r == null ? null : r.origem());
            if (r != null) trechosValidos(linha, r);
        }
    }

    private static void tipo(Analisador a, String linha, Trecho.Tipo tipo) {
        LinhaAnalisada r = a.analisar(linha + "\n");
        igual(linha, true, r != null && r.trechos().stream().anyMatch(t -> t.tipo() == tipo));
        if (r != null) trechosValidos(linha, r);
    }

    /** Trechos em ordem, sem sobreposição e dentro da linha. */
    private static void trechosValidos(String linha, LinhaAnalisada r) {
        int anterior = 0;
        for (Trecho t : r.trechos()) {
            igual("trecho em " + linha, true, t.inicio() >= anterior && t.fim() > t.inicio() && t.fim() <= linha.length());
            anterior = t.fim();
        }
    }

    private static void igual(String nome, Object esperado, Object obtido) {
        if (java.util.Objects.equals(esperado, obtido)) return;
        falhas++;
        System.out.println("FALHOU " + nome + ": esperado " + esperado + ", veio " + obtido);
    }
}
