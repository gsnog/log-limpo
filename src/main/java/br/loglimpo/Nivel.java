package br.loglimpo;

/** Nível de uma linha de log. */
public enum Nivel {
    ERRO, AVISO, INFO, DEBUG;

    static Nivel de(String texto) {
        return switch (texto) {
            case "ERROR", "FATAL", "SEVERE" -> ERRO;
            case "WARN", "WARNING" -> AVISO;
            case "INFO" -> INFO;
            default -> DEBUG;
        };
    }
}
