package br.pucminas.aluguelcarros.seguranca;

import java.io.IOException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.filter.OncePerRequestFilter;

import br.pucminas.aluguelcarros.repository.LocadoraRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Roda depois da leitura do token: se a locadora do usuário foi desativada,
 * recusa o token (401) mesmo que ele ainda esteja dentro da validade.
 * A situação de cada locadora fica num cache curto em memória para não ir ao banco a cada requisição.
 */
public class FiltroLocadoraAtiva extends OncePerRequestFilter {

    private record Situacao(boolean ativa, Instant validaAte) {
    }

    private final LocadoraRepository locadoras;
    private final Clock relogio;
    private final Duration tempoDeCache;
    private final Map<Long, Situacao> cache = new ConcurrentHashMap<>();

    public FiltroLocadoraAtiva(LocadoraRepository locadoras, Clock relogio, Duration tempoDeCache) {
        this.locadoras = locadoras;
        this.relogio = relogio;
        this.tempoDeCache = tempoDeCache;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest requisicao, HttpServletResponse resposta, FilterChain cadeia)
            throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao instanceof JwtAuthenticationToken token
                && !UsuarioLogado.ehAdministrador(token.getToken())
                && !locadoraAtiva(UsuarioLogado.de(token.getToken()).locadoraId())) {
            SecurityContextHolder.clearContext();
            RespostaDeErro.escrever(resposta, HttpServletResponse.SC_UNAUTHORIZED, RespostaDeErro.NAO_AUTENTICADO);
            return;
        }
        cadeia.doFilter(requisicao, resposta);
    }

    /**
     * Chamado ao ativar ou desativar uma locadora: a situação guardada sai do cache quando a transação termina, e a
     * próxima requisição relê o banco. Assim a mudança vale na hora, sem esperar o cache vencer.
     */
    public void situacaoMudou(Long locadoraId) {
        if (!TransactionSynchronizationManager.isSynchronizationActive()) {
            cache.remove(locadoraId);
            return;
        }
        TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
            @Override
            public void afterCompletion(int status) {
                cache.remove(locadoraId);
            }
        });
    }

    private boolean locadoraAtiva(Long locadoraId) {
        Instant agora = relogio.instant();
        Situacao situacao = cache.get(locadoraId);
        if (situacao == null || !agora.isBefore(situacao.validaAte())) {
            boolean ativa = locadoras.findById(locadoraId).map(l -> l.isAtiva()).orElse(false);
            situacao = new Situacao(ativa, agora.plus(tempoDeCache));
            cache.put(locadoraId, situacao);
        }
        return situacao.ativa();
    }
}
