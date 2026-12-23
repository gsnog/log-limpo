package br.loglimpo;

import com.intellij.execution.filters.Filter;
import com.intellij.execution.impl.InlayProvider;
import com.intellij.openapi.editor.Editor;
import com.intellij.openapi.editor.EditorCustomElementRenderer;
import com.intellij.openapi.editor.Inlay;
import com.intellij.openapi.editor.colors.EditorFontType;
import com.intellij.openapi.editor.markup.TextAttributes;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

/** Etiqueta colorida (APP, H2, SPRNG...) desenhada na linha. É só visual: não entra no texto copiado. */
final class Etiqueta extends Filter.ResultItem implements InlayProvider {
    private final Origem origem;

    Etiqueta(int posicao, Origem origem) {
        super(posicao, posicao, null);
        this.origem = origem;
    }

    @Override
    public EditorCustomElementRenderer createInlayRenderer(Editor editor) {
        return new Desenho(origem);
    }

    private record Desenho(Origem origem) implements EditorCustomElementRenderer {
        @Override
        public int calcWidthInPixels(Inlay inlay) {
            // Largura fixa, para as colunas continuarem alinhadas
            return metrica(inlay.getEditor()).charWidth('M') * 7;
        }

        @Override
        public void paint(Inlay inlay, Graphics g, Rectangle area, TextAttributes atributos) {
            FontMetrics metrica = metrica(inlay.getEditor());
            pintar((Graphics2D) g, area, metrica.getFont(), metrica, origem.etiqueta, Cores.daEtiqueta(origem));
        }

        private static FontMetrics metrica(Editor editor) {
            Font fonte = editor.getColorsScheme().getFont(EditorFontType.CONSOLE_BOLD);
            return editor.getContentComponent().getFontMetrics(fonte);
        }
    }

    static void pintar(Graphics2D original, Rectangle area, Font fonte, FontMetrics metrica, String texto, Color fundo) {
        Graphics2D g = (Graphics2D) original.create();
        try {
            g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            int letra = metrica.charWidth('M');
            int largura = letra * 6;
            int altura = Math.min(area.height - 2, metrica.getAscent() + metrica.getDescent());
            int y = area.y + (area.height - altura) / 2;
            g.setColor(fundo);
            g.fillRoundRect(area.x, y, largura, altura, 6, 6);
            g.setColor(Color.WHITE);
            g.setFont(fonte);
            int x = area.x + (largura - metrica.stringWidth(texto)) / 2;
            g.drawString(texto, x, y + (altura - metrica.getHeight()) / 2 + metrica.getAscent());
        } finally {
            g.dispose();
        }
    }
}
