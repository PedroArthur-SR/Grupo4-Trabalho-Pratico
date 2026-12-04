package grupo4.backend.exceptions;

import java.time.LocalDateTime;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

/**
 * Traduz as exceções da aplicação em respostas HTTP com um JSON padronizado
 * ({@link ErroResposta}). Assim o front-end sempre recebe uma mensagem clara.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log =
            LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(RecursoNaoEncontradoException.class)
    public ResponseEntity<ErroResposta> tratarNaoEncontrado(
            RecursoNaoEncontradoException ex) {
        return montar(HttpStatus.NOT_FOUND, ex.getMessage(), List.of());
    }

    @ExceptionHandler({DadosInvalidosException.class,
            IllegalArgumentException.class})
    public ResponseEntity<ErroResposta> tratarDadosInvalidos(
            RuntimeException ex) {
        return montar(HttpStatus.BAD_REQUEST, ex.getMessage(), List.of());
    }

    @ExceptionHandler({RegraDeNegocioException.class,
            IllegalStateException.class})
    public ResponseEntity<ErroResposta> tratarRegraDeNegocio(
            RuntimeException ex) {
        return montar(HttpStatus.CONFLICT, ex.getMessage(), List.of());
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErroResposta> tratarValidacao(
            MethodArgumentNotValidException ex) {
        List<String> detalhes = ex.getBindingResult().getFieldErrors().stream()
                .map(erro -> erro.getField() + ": " + erro.getDefaultMessage())
                .toList();
        return montar(HttpStatus.BAD_REQUEST,
                "Há campos inválidos na requisição.", detalhes);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErroResposta> tratarCorpoIlegivel(
            HttpMessageNotReadableException ex) {
        return montar(HttpStatus.BAD_REQUEST,
                "Corpo da requisição inválido. Verifique o formato do JSON, "
                + "as datas (AAAA-MM-DD), os horários (HH:mm) e os valores "
                + "permitidos para tipos e especialidades.",
                List.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErroResposta> tratarTipoIncorreto(
            MethodArgumentTypeMismatchException ex) {
        return montar(HttpStatus.BAD_REQUEST,
                "Valor inválido para o parâmetro '" + ex.getName() + "'.",
                List.of());
    }

    @ExceptionHandler(MissingServletRequestParameterException.class)
    public ResponseEntity<ErroResposta> tratarParametroAusente(
            MissingServletRequestParameterException ex) {
        return montar(HttpStatus.BAD_REQUEST,
                "Parâmetro obrigatório ausente: '" + ex.getParameterName()
                + "'.", List.of());
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ErroResposta> tratarIntegridade(
            DataIntegrityViolationException ex) {
        return montar(HttpStatus.CONFLICT,
                "Operação não permitida: o registro está vinculado a outros "
                + "registros ou viola uma restrição de integridade.",
                List.of());
    }

    /** Qualquer outra falha: erros do próprio Spring mantêm seu status. */
    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErroResposta> tratarInesperado(Exception ex) {
        if (ex instanceof ErrorResponse resposta) {
            String detalhe = resposta.getBody().getDetail();
            return montar(resposta.getStatusCode(),
                    detalhe != null ? detalhe : "Erro na requisição.",
                    List.of());
        }

        log.error("Erro inesperado", ex);
        return montar(HttpStatus.INTERNAL_SERVER_ERROR,
                "Erro interno do servidor. Tente novamente mais tarde.",
                List.of());
    }

    private ResponseEntity<ErroResposta> montar(
            HttpStatusCode status, String mensagem, List<String> detalhes) {

        String erro = status instanceof HttpStatus http
                ? http.getReasonPhrase()
                : String.valueOf(status.value());

        ErroResposta corpo = new ErroResposta(
                LocalDateTime.now().toString(),
                status.value(),
                erro,
                mensagem,
                detalhes);

        return ResponseEntity.status(status).body(corpo);
    }
}
