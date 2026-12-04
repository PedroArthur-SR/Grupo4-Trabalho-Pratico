package grupo4.backend.exceptions;

import java.util.List;

/** Corpo padrão devolvido pela API em qualquer erro. */
public record ErroResposta(
        String timestamp,
        int status,
        String erro,
        String mensagem,
        List<String> detalhes) {
}
