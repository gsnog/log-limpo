package br.loglimpo;

import com.intellij.openapi.editor.markup.TextAttributes;
import com.intellij.ui.JBColor;

import java.awt.Color;
import java.awt.Font;
import java.util.EnumMap;
import java.util.Map;

/** Todas as cores do plugin. O primeiro valor é o do tema claro, o segundo o do escuro. */
final class Cores {
    private static final Color RUIDO = cor(0xA3A8B0, 0x5F636B);
    private static final Color HORA = cor(0x6B717B, 0x8C919A);
    private static final Color ERRO = cor(0xC62828, 0xFF7B7B);
    private static final Color AVISO = cor(0x8F5B00, 0xE8B854);
    private static final Color INFO = cor(0x1B7F4B, 0x6CC295);
    private static final Color DEBUG = cor(0x747A84, 0x868B94);
    private static final Color APP = cor(0x1F5FD0, 0x7FB0FF);
    private static final Color SQL = cor(0x7A3EB1, 0xC79BF0);

    private static final Map<Trecho.Tipo, TextAttributes> ESTILOS = new EnumMap<>(Trecho.Tipo.class);

    static {
        ESTILOS.put(Trecho.Tipo.RUIDO, estilo(RUIDO, null, Font.PLAIN));
        ESTILOS.put(Trecho.Tipo.HORA, estilo(HORA, null, Font.PLAIN));
        ESTILOS.put(Trecho.Tipo.NIVEL_ERRO, estilo(cor(0xFFFFFF, 0xFFFFFF), cor(0xC62828, 0xB3363B), Font.BOLD));
        ESTILOS.put(Trecho.Tipo.NIVEL_AVISO, estilo(cor(0x3D2900, 0x2B1F00), cor(0xFFCF66, 0xE0AC45), Font.BOLD));
        ESTILOS.put(Trecho.Tipo.NIVEL_INFO, estilo(INFO, null, Font.BOLD));
        ESTILOS.put(Trecho.Tipo.NIVEL_DEBUG, estilo(DEBUG, null, Font.PLAIN));
        ESTILOS.put(Trecho.Tipo.TEXTO_ERRO, estilo(ERRO, null, Font.PLAIN));
        ESTILOS.put(Trecho.Tipo.TEXTO_AVISO, estilo(AVISO, null, Font.PLAIN));
        ESTILOS.put(Trecho.Tipo.TEXTO_DEBUG, estilo(DEBUG, null, Font.PLAIN));
        ESTILOS.put(Trecho.Tipo.LOGGER, estilo(HORA, null, Font.PLAIN));
        ESTILOS.put(Trecho.Tipo.LOGGER_APP, estilo(APP, null, Font.BOLD));
        ESTILOS.put(Trecho.Tipo.FRAME_APP, estilo(APP, null, Font.BOLD));
        ESTILOS.put(Trecho.Tipo.SQL, estilo(SQL, null, Font.PLAIN));
    }

    private Cores() {
    }

    static TextAttributes de(Trecho.Tipo tipo) {
        return ESTILOS.get(tipo);
    }

    /** Cor de fundo da etiqueta; o texto dela é sempre branco. */
    static Color daEtiqueta(Origem origem) {
        return switch (origem) {
            case APP -> cor(0x1F5FD0, 0x2F68C9);
            case SPRING, SEGURANCA -> cor(0x3B7D32, 0x3F7A38);
            case HIBERNATE -> cor(0x86652B, 0x80632F);
            case H2, BANCO, MIGRACAO -> cor(0x0B7480, 0x1D727C);
            case SERVIDOR, MENSAGERIA -> cor(0xA64B1C, 0x9A4B25);
            case SQL -> cor(0x7A3EB1, 0x7746A3);
            case JAVA, OUTRA -> cor(0x6B717B, 0x5F646D);
        };
    }

    private static Color cor(int claro, int escuro) {
        return new JBColor(new Color(claro), new Color(escuro));
    }

    private static TextAttributes estilo(Color texto, Color fundo, int fonte) {
        return new TextAttributes(texto, fundo, null, null, fonte);
    }
}
