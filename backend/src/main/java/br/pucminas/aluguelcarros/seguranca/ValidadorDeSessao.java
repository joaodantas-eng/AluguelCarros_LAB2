package br.pucminas.aluguelcarros.seguranca;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import br.pucminas.aluguelcarros.model.Funcionario;
import br.pucminas.aluguelcarros.model.Usuario;
import br.pucminas.aluguelcarros.repository.UsuarioRepository;

/**
 * Recusa o token emitido antes da última troca de senha do usuário, o de um usuário que não existe mais
 * e o de um funcionário desativado.
 * Roda dentro da leitura do token (JwtDecoder), então a recusa vira 401.
 *
 * A hora da troca e o ativo ficam num cache curto em memória para não ir ao banco a cada requisição.
 * Quem troca a senha ou ativa/desativa alguém avisa este validador (senhaTrocada, ativoMudou), que
 * troca a entrada do cache na hora: o token antigo morre imediatamente, sem esperar o cache vencer.
 */
@Component
public class ValidadorDeSessao implements OAuth2TokenValidator<Jwt> {

    private record Situacao(boolean existe, boolean ativo, LocalDateTime senhaAlteradaEm, Instant validaAte) {
    }

    // Passando disso, as entradas vencidas são removidas ao ler uma nova
    static final int LIMITE_PARA_LIMPAR = 1000;

    private static final OAuth2Error SESSAO_ENCERRADA = new OAuth2Error(OAuth2ErrorCodes.INVALID_TOKEN,
            "Sessão inválida ou encerrada", null);

    private final UsuarioRepository usuarios;
    private final Clock relogio;
    private final Duration tempoDeCache;
    private final Map<Long, Situacao> cache = new ConcurrentHashMap<>();

    public ValidadorDeSessao(UsuarioRepository usuarios, Clock relogio,
            @Value("${aluguelcarros.seguranca.cache-sessao-segundos:60}") long segundosDeCache) {
        this.usuarios = usuarios;
        this.relogio = relogio;
        this.tempoDeCache = Duration.ofSeconds(segundosDeCache);
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt jwt) {
        Long usuarioId;
        try {
            usuarioId = Long.valueOf(jwt.getSubject());
        } catch (NumberFormatException e) {
            return OAuth2TokenValidatorResult.failure(SESSAO_ENCERRADA);
        }
        Situacao situacao = situacao(usuarioId);
        if (situacao.existe() && situacao.ativo() && emitidoDepoisDaTroca(jwt.getIssuedAt(), situacao.senhaAlteradaEm())) {
            return OAuth2TokenValidatorResult.success();
        }
        return OAuth2TokenValidatorResult.failure(SESSAO_ENCERRADA);
    }

    /**
     * O iat do JWT só tem segundos; a troca é comparada truncada para segundos.
     * Assim o token novo, emitido no mesmo segundo da troca, continua valendo.
     */
    static boolean emitidoDepoisDaTroca(Instant emitidoEm, LocalDateTime senhaAlteradaEm) {
        if (emitidoEm == null) {
            return false;
        }
        if (senhaAlteradaEm == null) {
            return true;
        }
        Instant troca = senhaAlteradaEm.atZone(RelogioConfig.FUSO).toInstant().truncatedTo(ChronoUnit.SECONDS);
        return !emitidoEm.isBefore(troca);
    }

    /**
     * Chamado por quem trocou a senha (depois de usuario.trocarSenha): o cache passa a ter a hora nova já.
     * Se a transação for desfeita, a entrada sai do cache e a próxima requisição relê o banco.
     */
    public void senhaTrocada(Usuario usuario) {
        substituir(usuario);
    }

    /**
     * Chamado ao desativar ou reativar alguém da equipe (depois de setAtivo): a entrada antiga do cache
     * é descartada e trocada pela situação nova, com a mesma regra de transação desfeita.
     */
    public void ativoMudou(Funcionario funcionario) {
        substituir(funcionario);
    }

    private void substituir(Usuario usuario) {
        Long id = usuario.getId();
        boolean ativo = !(usuario instanceof Funcionario funcionario) || funcionario.isAtivo();
        cache.put(id, new Situacao(true, ativo, usuario.getSenhaAlteradaEm(), relogio.instant().plus(tempoDeCache)));
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        cache.remove(id);
                    }
                }
            });
        }
    }

    /** Quantas contas estão no cache (vencidas ou não); usado nos testes. */
    int tamanhoDoCache() {
        return cache.size();
    }

    private Situacao situacao(Long usuarioId) {
        Instant agora = relogio.instant();
        Situacao situacao = cache.get(usuarioId);
        if (situacao != null && agora.isBefore(situacao.validaAte())) {
            return situacao;
        }
        if (cache.size() > LIMITE_PARA_LIMPAR) {
            // Cache cheio: quem já venceu sai, para a memória não crescer com contas que nunca voltam
            cache.values().removeIf(c -> !agora.isBefore(c.validaAte()));
        }
        Situacao lida = usuarios.senhaAlteradaEm(usuarioId)
                .map(s -> new Situacao(true, s.ativo(), s.em(), agora.plus(tempoDeCache)))
                .orElseGet(() -> new Situacao(false, false, null, agora.plus(tempoDeCache)));
        // Se uma troca de senha gravou o cache enquanto o banco era lido, a entrada dela prevalece
        return cache.compute(usuarioId,
                (id, atual) -> atual != null && agora.isBefore(atual.validaAte()) ? atual : lida);
    }
}
