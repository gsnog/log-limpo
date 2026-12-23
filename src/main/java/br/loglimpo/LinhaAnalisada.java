package br.loglimpo;

import java.util.List;

/** posicaoEtiqueta só vale quando origem não é null. */
public record LinhaAnalisada(List<Trecho> trechos, Origem origem, int posicaoEtiqueta) {
}
