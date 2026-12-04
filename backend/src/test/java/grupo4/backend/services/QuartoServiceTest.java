package grupo4.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import grupo4.backend.dto.QuartoRequest;
import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RecursoNaoEncontradoException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.Internacao;
import grupo4.backend.models.Quarto;
import grupo4.backend.models.enums.TipoQuarto;
import grupo4.backend.repositories.QuartoRepository;
import grupo4.backend.support.Fixtures;

@ExtendWith(MockitoExtension.class)
class QuartoServiceTest {

    @Mock
    private QuartoRepository repository;

    @InjectMocks
    private QuartoService service;

    private void internar(Quarto quarto) {
        LocalDate hoje = LocalDate.now();
        new Internacao(hoje, hoje.plusDays(3), null, Fixtures.paciente(),
                Fixtures.clinico(), quarto);
    }

    @Test
    void cadastraQuartoValido() {
        when(repository.save(any(Quarto.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Quarto quarto = service.cadastrar(
                new QuartoRequest(204, 2, 4, TipoQuarto.ENFERMARIA));

        assertEquals(204, quarto.getNumero());
        assertEquals(TipoQuarto.ENFERMARIA, quarto.getTipo());
    }

    @Test
    void rejeitaDadosInvalidos() {
        assertThrows(DadosInvalidosException.class, () -> service
                .cadastrar(new QuartoRequest(0, 2, 4, TipoQuarto.UTI)));
        assertThrows(DadosInvalidosException.class, () -> service
                .cadastrar(new QuartoRequest(1, -1, 4, TipoQuarto.UTI)));
        assertThrows(DadosInvalidosException.class, () -> service
                .cadastrar(new QuartoRequest(1, 1, 0, TipoQuarto.UTI)));
        assertThrows(DadosInvalidosException.class, () -> service
                .cadastrar(new QuartoRequest(1, 1, 4, null)));
        verify(repository, never()).save(any());
    }

    @Test
    void quartoInexistenteLancaNaoEncontrado() {
        when(repository.findById(7)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.buscarPorId(7));
    }

    @Test
    void capacidadeNaoPodeFicarMenorQueAOcupacaoAtual() {
        Quarto quarto = new Quarto(10, 1, 2, TipoQuarto.ENFERMARIA);
        internar(quarto);
        internar(quarto);
        when(repository.findById(1)).thenReturn(Optional.of(quarto));

        assertThrows(RegraDeNegocioException.class, () -> service.atualizar(1,
                new QuartoRequest(10, 1, 1, TipoQuarto.ENFERMARIA)));
    }

    @Test
    void atualizaQuartoSemConflito() {
        Quarto quarto = new Quarto(10, 1, 2, TipoQuarto.ENFERMARIA);
        when(repository.findById(1)).thenReturn(Optional.of(quarto));
        when(repository.save(quarto)).thenReturn(quarto);

        Quarto atualizado = service.atualizar(1,
                new QuartoRequest(11, 2, 3, TipoQuarto.APARTAMENTO));

        assertEquals(11, atualizado.getNumero());
        assertEquals(3, atualizado.getCapacidadeMaxima());
    }

    @Test
    void naoExcluiQuartoComInternacoesAssociadas() {
        Quarto quarto = new Quarto(10, 1, 2, TipoQuarto.ENFERMARIA);
        internar(quarto);
        when(repository.findById(1)).thenReturn(Optional.of(quarto));

        assertThrows(RegraDeNegocioException.class, () -> service.excluir(1));
        verify(repository, never()).delete(any());
    }

    @Test
    void excluiQuartoSemInternacoes() {
        Quarto quarto = new Quarto(10, 1, 2, TipoQuarto.ENFERMARIA);
        when(repository.findById(1)).thenReturn(Optional.of(quarto));

        service.excluir(1);

        verify(repository).delete(quarto);
    }
}
