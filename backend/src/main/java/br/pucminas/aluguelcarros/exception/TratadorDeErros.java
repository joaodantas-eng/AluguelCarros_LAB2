package br.pucminas.aluguelcarros.exception;

import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.multipart.MultipartException;
import jakarta.persistence.OptimisticLockException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.ErrorResponse;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.support.MissingServletRequestPartException;

/**
 * Transforma as exceções em respostas JSON simples: { "mensagem": "..." }
 * Assim o front-end consegue mostrar o erro para o usuário.
 */
@RestControllerAdvice
public class TratadorDeErros {

    private static final Logger log = LoggerFactory.getLogger(TratadorDeErros.class);

    @ExceptionHandler(RegraNegocioException.class)
    public ResponseEntity<Map<String, String>> regraNegocio(RegraNegocioException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(CredenciaisInvalidasException.class)
    public ResponseEntity<Map<String, String>> credenciaisInvalidas(CredenciaisInvalidasException e) {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(MuitasTentativasException.class)
    public ResponseEntity<Map<String, String>> muitasTentativas(MuitasTentativasException e) {
        return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS).body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(AcessoNegadoException.class)
    public ResponseEntity<Map<String, String>> acessoNegado(AcessoNegadoException e) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(NaoEncontradoException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(NaoEncontradoException e) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensagem", e.getMessage()));
    }

    @ExceptionHandler(ServicoExternoIndisponivelException.class)
    public ResponseEntity<Map<String, String>> servicoExterno(ServicoExternoIndisponivelException e) {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("mensagem", e.getMessage()));
    }

    // Erros das anotações de validação (@NotBlank, @Size...) dos DTOs
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> validacao(MethodArgumentNotValidException e) {
        String mensagem = "Dados inválidos";
        var erro = e.getBindingResult().getFieldError();
        if (erro != null) {
            // Campo aninhado ("regras.franquiaSeguro"): o caminho é técnico e a frase já diz tudo
            mensagem = erro.getField().contains(".") ? erro.getDefaultMessage()
                    : erro.getField() + ": " + erro.getDefaultMessage();
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("mensagem", mensagem));
    }

    // JSON mal formado ou valor em formato errado (ex.: data fora do padrão ISO)
    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<Map<String, String>> corpoInvalido(HttpMessageNotReadableException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("mensagem", "Dados inválidos na requisição"));
    }

    // Parâmetro de URL com valor que não serve (ex.: ?categoria=XYZ)
    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<Map<String, String>> parametroInvalido(MethodArgumentTypeMismatchException e) {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST)
                .body(Map.of("mensagem", "Valor inválido para o campo " + e.getName()));
    }

    // Envio de arquivo sem a parte "arquivo" ou com multipart malformado (a de tamanho tem tratador próprio, mais específico)
    @ExceptionHandler({ MissingServletRequestPartException.class, MultipartException.class })
    public ResponseEntity<Map<String, String>> envioSemArquivo(Exception e) {
        log.warn("Envio malformado: {}", e.getMessage());
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("mensagem", "Envie um arquivo"));
    }

    // Arquivo maior que o limite do multipart (application.properties), antes de chegar ao serviço
    @ExceptionHandler(MaxUploadSizeExceededException.class)
    public ResponseEntity<Map<String, String>> arquivoGrandeDemais(MaxUploadSizeExceededException e, HttpServletRequest requisicao) {
        // O limite do multipart vale para tudo; a mensagem segue a rota (contrato, logo ou foto)
        String uri = requisicao.getRequestURI();
        String mensagem;
        if (uri.endsWith("/contrato/assinado")) {
            mensagem = "O contrato pode ter no máximo 10 MB";
        } else if (uri.endsWith("/configuracoes/logo")) {
            mensagem = "O logo pode ter no máximo 1 MB";
        } else {
            mensagem = "A foto pode ter no máximo 5 MB";
        }
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of("mensagem", mensagem));
    }

    // Duas pessoas mexeram no mesmo contrato ao mesmo tempo
    @ExceptionHandler(ConflitoException.class)
    public ResponseEntity<Map<String, String>> conflito(ConflitoException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensagem", e.getMessage()));
    }

    // A trava de uma linha (contrato ou carro) não saiu a tempo: outra pessoa estava gravando
    @ExceptionHandler(PessimisticLockingFailureException.class)
    public ResponseEntity<Map<String, String>> travaOcupada(PessimisticLockingFailureException e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensagem",
                "Outra pessoa está mexendo nisto agora. Atualize a página e tente de novo."));
    }

    // Duas pessoas mexeram no mesmo pedido ao mesmo tempo (@Version)
    @ExceptionHandler({ ObjectOptimisticLockingFailureException.class, OptimisticLockException.class })
    public ResponseEntity<Map<String, String>> conflitoDeVersao(Exception e) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("mensagem",
                "Este pedido acabou de ser alterado por outra pessoa. Atualize a página e tente de novo."));
    }

    // Último recurso: erro inesperado vira 500 no formato padrão, sem expor detalhes
    // Exceções que o Spring já resolve com status próprio (ErrorResponse) ou o Spring Security trata são relançadas
    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, String>> inesperado(Exception e) throws Exception {
        if (e instanceof ErrorResponse || e instanceof AccessDeniedException || e instanceof AuthenticationException) {
            throw e;
        }
        log.error("Erro inesperado", e);
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("mensagem", "Algo deu errado. Tente de novo em instantes."));
    }
}
