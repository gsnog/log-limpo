package br.loglimpo;

import com.intellij.ide.util.PropertiesComponent;

/** Liga/desliga geral, guardado nas configurações da IDE. */
final class Ligado {
    private static final String CHAVE = "br.loglimpo.ligado";

    private Ligado() {
    }

    static boolean sim() {
        return PropertiesComponent.getInstance().getBoolean(CHAVE, true);
    }

    static void mudar(boolean ligado) {
        PropertiesComponent.getInstance().setValue(CHAVE, ligado, true);
    }
}
