package br.pucminas.aluguelcarros.consultas;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

/** Cache em memória simples: cada resposta vale por um tempo. Falhas (exceções) nunca entram no cache. */
public class CacheExpiravel {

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
        return valor;
    }

    /** Esvazia o cache (usado nos testes). */
    public void limpar() {
        itens.clear();
    }
}
