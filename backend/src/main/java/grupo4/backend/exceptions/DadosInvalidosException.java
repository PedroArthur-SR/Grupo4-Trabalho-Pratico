package grupo4.backend.exceptions;

/** Lançada quando os dados informados são inválidos ou incompletos (HTTP 400). */
public class DadosInvalidosException extends RuntimeException {

    public DadosInvalidosException(String mensagem) {
        super(mensagem);
    }
}
