package br.pucminas.aluguelcarros.publicacao;

import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * A hospedagem chama este endereço para saber se o servidor está de pé. Não consulta o banco: uma queda curta do banco
 * não pode fazer a hospedagem reiniciar o servidor.
 */
@RestController
public class SaudeController {

    @GetMapping("/api/saude")
    public Map<String, String> saude() {
        return Map.of("situacao", "ok");
    }
}
