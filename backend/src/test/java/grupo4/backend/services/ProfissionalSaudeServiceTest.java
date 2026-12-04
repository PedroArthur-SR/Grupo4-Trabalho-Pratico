package grupo4.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import grupo4.backend.dto.ProfissionalRequest;
import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RecursoNaoEncontradoException;
import grupo4.backend.models.Cirurgiao;
import grupo4.backend.models.MedicoClinicoGeral;
import grupo4.backend.models.MedicoEspecialista;
import grupo4.backend.models.ProfissionalSaude;
import grupo4.backend.models.enums.Especialidade;
import grupo4.backend.repositories.ProfissionalSaudeRepository;
import grupo4.backend.support.Fixtures;

@ExtendWith(MockitoExtension.class)
class ProfissionalSaudeServiceTest {

    @Mock
    private ProfissionalSaudeRepository repository;

    @InjectMocks
    private ProfissionalSaudeService service;

    private ProfissionalRequest pedido(String tipo, Especialidade esp,
            String area) {
        return new ProfissionalRequest(tipo, "Dr. Teste", "CRM-MG 1",
                "(31) 90000-0000", "teste@hospital.com", esp, area);
    }

    private void salvarRetornandoOArgumento() {
        when(repository.save(any(ProfissionalSaude.class)))
                .thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void cadastraClinicoGeral() {
        salvarRetornandoOArgumento();

        assertInstanceOf(MedicoClinicoGeral.class,
                service.cadastrar(pedido("CLINICO_GERAL", null, null)));
    }

    @Test
    void cadastraEspecialistaComSuaEspecialidade() {
        salvarRetornandoOArgumento();

        ProfissionalSaude salvo = service.cadastrar(
                pedido("ESPECIALISTA", Especialidade.CARDIOLOGIA, null));

        assertEquals(Especialidade.CARDIOLOGIA,
                ((MedicoEspecialista) salvo).getEspecialidade());
    }

    @Test
    void cadastraCirurgiaoComAreaCirurgica() {
        salvarRetornandoOArgumento();

        ProfissionalSaude salvo = service.cadastrar(
                pedido("CIRURGIAO", null, "Cardiovascular"));

        assertEquals("Cardiovascular", ((Cirurgiao) salvo).getAreaAtuacao());
    }

    @Test
    void especialistaExigeEspecialidade() {
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido("ESPECIALISTA", null, null)));
        verify(repository, never()).save(any());
    }

    @Test
    void cirurgiaoExigeAreaDeAtuacao() {
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido("CIRURGIAO", null, " ")));
    }

    @Test
    void rejeitaTipoInvalidoOuAusente() {
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido("ENFERMEIRO", null, null)));
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido(null, null, null)));
    }

    @Test
    void naoPermiteAlterarACategoriaDoProfissional() {
        when(repository.findById(1))
                .thenReturn(Optional.of(Fixtures.clinico()));

        assertThrows(DadosInvalidosException.class, () -> service.atualizar(1,
                pedido("ESPECIALISTA", Especialidade.NEUROLOGIA, null)));
    }

    @Test
    void atualizaDadosComunsEEspecialidade() {
        MedicoEspecialista medico =
                Fixtures.especialista(Especialidade.CARDIOLOGIA);
        when(repository.findById(1)).thenReturn(Optional.of(medico));
        salvarRetornandoOArgumento();

        ProfissionalSaude atualizado = service.atualizar(1,
                pedido("ESPECIALISTA", Especialidade.NEUROLOGIA, null));

        assertEquals("Dr. Teste", atualizado.getNome());
        assertEquals(Especialidade.NEUROLOGIA,
                ((MedicoEspecialista) atualizado).getEspecialidade());
    }

    @Test
    void buscarProfissionalInexistenteLancaNaoEncontrado() {
        when(repository.findById(9)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.buscarPorId(9));
    }
}
