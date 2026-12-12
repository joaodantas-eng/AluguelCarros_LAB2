package br.pucminas.aluguelcarros.consultas;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Cache em memória simples: cada resposta vale por um tempo. Falhas (exceções) nunca entram no cache. */
public class CacheExpiravel {

    // Passando disso, as entradas vencidas são removidas a cada escrita
    static final int LIMITE_PARA_LIMPAR = 1000;

    private record Item(Object valor, Instant expiraEm) {
    }

    private final Map<String, Item> itens = new ConcurrentHashMap<>();
    private final Duration validade;
    private final Clock relogio;

    public CacheExpiravel(Duration validade, Clock relogio) {
        this.validade = validade;
        this.relogio = relogio;
    }

    @SuppressWarnings("unchecked")
    public <T> T obter(String chave, Supplier<T> busca) {
        Instant agora = relogio.instant();
        Item item = itens.get(chave);
        if (item != null && agora.isBefore(item.expiraEm())) {
            return (T) item.valor();
        }
        T valor = busca.get();
        itens.put(chave, new Item(valor, agora.plus(validade)));
        if (itens.size() > LIMITE_PARA_LIMPAR) {
            // Cache cheio: quem já venceu sai a cada escrita, para a memória não crescer sem fim
            itens.values().removeIf(i -> !agora.isBefore(i.expiraEm()));
        }
        return valor;
    }

    /** Quantas entradas estão guardadas (vencidas ou não); usado nos testes. */
    int tamanho() {
        return itens.size();
    }

    /** Esvazia o cache (usado nos testes). */
    public void limpar() {
        itens.clear();
    }
}
