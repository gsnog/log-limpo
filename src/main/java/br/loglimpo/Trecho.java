package br.loglimpo;

/** Pedaço de uma linha (posições relativas ao começo dela) e o papel que ele tem. */
public record Trecho(int inicio, int fim, Tipo tipo) {
    public enum Tipo {
        RUIDO, HORA,
        NIVEL_ERRO, NIVEL_AVISO, NIVEL_INFO, NIVEL_DEBUG,
        TEXTO_ERRO, TEXTO_AVISO, TEXTO_DEBUG,
        LOGGER, LOGGER_APP, FRAME_APP, SQL
    }
}
