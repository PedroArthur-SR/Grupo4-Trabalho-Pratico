package grupo4.backend.exceptions;

/**
 * Lançada quando uma operação viola uma regra de negócio ou é incompatível
 * com o estado atual do registro (HTTP 409). Ex.: concluir consulta cancelada,
 * internar em quarto lotado, CPF duplicado.
 */
public class RegraDeNegocioException extends RuntimeException {

    public RegraDeNegocioException(String mensagem) {
        super(mensagem);
    }
}
