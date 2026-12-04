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

import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RecursoNaoEncontradoException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.Paciente;
import grupo4.backend.repositories.PacienteRepository;
import grupo4.backend.support.Fixtures;

@ExtendWith(MockitoExtension.class)
class PacienteServiceTest {

    @Mock
    private PacienteRepository repository;

    @InjectMocks
    private PacienteService service;

    private Paciente paciente(String nome, String cpf, LocalDate nascimento) {
        return new Paciente(nome, "(31) 90000-0000", "p@email.com", cpf,
                nascimento, null, null);
    }

    @Test
    void cadastraPacienteValido() {
        Paciente novo = Fixtures.paciente();
        when(repository.existsByCpf(novo.getCpf())).thenReturn(false);
        when(repository.save(novo)).thenReturn(novo);

        assertEquals(novo, service.cadastrar(novo));
    }

    @Test
    void naoCadastraCpfDuplicado() {
        Paciente novo = Fixtures.paciente();
        when(repository.existsByCpf(novo.getCpf())).thenReturn(true);

        assertThrows(RegraDeNegocioException.class,
                () -> service.cadastrar(novo));
        verify(repository, never()).save(any());
    }

    @Test
    void exigeNomeCpfENascimento() {
        LocalDate nasc = LocalDate.of(1990, 1, 1);

        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(paciente(" ", "111", nasc)));
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(paciente("Ana", null, nasc)));
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(paciente("Ana", "111", null)));
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(null));
    }

    @Test
    void rejeitaNascimentoFuturo() {
        assertThrows(DadosInvalidosException.class, () -> service.cadastrar(
                paciente("Ana", "111", LocalDate.now().plusDays(1))));
    }

    @Test
    void buscarPacienteInexistenteLancaNaoEncontrado() {
        when(repository.findById(42)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.buscarPorId(42));
    }

    @Test
    void atualizarNaoPermiteTrocarParaCpfDeOutroPaciente() {
        Paciente existente = paciente("Ana", "111", LocalDate.of(1990, 1, 1));
        when(repository.findById(1)).thenReturn(Optional.of(existente));
        when(repository.existsByCpf("222")).thenReturn(true);

        Paciente dados = paciente("Ana", "222", LocalDate.of(1990, 1, 1));

        assertThrows(RegraDeNegocioException.class,
                () -> service.atualizar(1, dados));
        assertEquals("111", existente.getCpf());
    }

    @Test
    void atualizarMantendoOMesmoCpfFunciona() {
        Paciente existente = paciente("Ana", "111", LocalDate.of(1990, 1, 1));
        when(repository.findById(1)).thenReturn(Optional.of(existente));
        when(repository.save(existente)).thenReturn(existente);

        Paciente dados = paciente("Ana Maria", "111", LocalDate.of(1990, 1, 1));
        Paciente atualizado = service.atualizar(1, dados);

        assertEquals("Ana Maria", atualizado.getNome());
    }

    @Test
    void excluiPacienteExistente() {
        Paciente existente = Fixtures.paciente();
        when(repository.findById(1)).thenReturn(Optional.of(existente));

        service.excluir(1);

        verify(repository).delete(existente);
    }
}
