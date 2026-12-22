package br.pucminas.aluguelcarros.seguranca;

import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import br.pucminas.aluguelcarros.regras.Senha;

/**
 * Quem administra o AlugaCar e cadastra as locadoras. É uma pessoa só e não pertence a nenhuma locadora: o e-mail e a
 * senha vêm da configuração do servidor (ADMIN_EMAIL e ADMIN_SENHA), nunca do banco. Sem os dois, o painel fica
 * desligado e nenhum login é aceito.
 *
 * Para trocar a senha, muda-se a configuração e reinicia-se o servidor: os tokens emitidos antes de o servidor
 * ligar deixam de valer (ver ValidadorDoAdministrador).
 */
@Component
public class AdministradorDaPlataforma {

    static final int MINIMO_DA_SENHA = 12;

    private final PasswordEncoder encoder;
    private final String email;
    private final String senhaCriptografada;
    private final boolean configurado;
    private final Instant ligadoEm;

    public AdministradorDaPlataforma(@Value("${aluguelcarros.admin.email:}") String email,
            @Value("${aluguelcarros.admin.senha:}") String senha, PasswordEncoder encoder, Clock relogio) {
        this.encoder = encoder;
        this.email = email.trim().toLowerCase(Locale.ROOT);
        this.configurado = !this.email.isEmpty() && !senha.isBlank();
        if (configurado && (senha.length() < MINIMO_DA_SENHA
                || senha.getBytes(StandardCharsets.UTF_8).length > Senha.MAXIMO_DE_BYTES)) {
            throw new IllegalStateException("ADMIN_SENHA precisa ter de " + MINIMO_DA_SENHA + " a 72 caracteres");
        }
        // Sem configuração, compara com uma senha fictícia: o tempo de resposta não revela que o painel está desligado
        this.senhaCriptografada = encoder.encode(configurado ? senha : "painel-desligado");
        this.ligadoEm = relogio.instant().truncatedTo(ChronoUnit.SECONDS);
    }

    public boolean confere(String emailInformado, String senhaInformada) {
        boolean senhaConfere = encoder.matches(senhaInformada, senhaCriptografada);
        return configurado && senhaConfere && email.equals(emailInformado.trim().toLowerCase(Locale.ROOT));
    }

    boolean aceitaTokenDe(Instant emitidoEm) {
        return configurado && emitidoEm != null && !emitidoEm.isBefore(ligadoEm);
    }
}
