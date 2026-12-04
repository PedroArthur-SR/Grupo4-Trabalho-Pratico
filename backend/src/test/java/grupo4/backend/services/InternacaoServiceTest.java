package grupo4.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

import grupo4.backend.dto.InternacaoRequest;
import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RecursoNaoEncontradoException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.Internacao;
import grupo4.backend.models.ProfissionalSaude;
import grupo4.backend.models.Quarto;
import grupo4.backend.models.enums.SituacaoQuarto;
import grupo4.backend.models.enums.TipoQuarto;
import grupo4.backend.repositories.InternacaoRepository;
import grupo4.backend.repositories.PacienteRepository;
import grupo4.backend.repositories.ProfissionalSaudeRepository;
import grupo4.backend.repositories.QuartoRepository;
import grupo4.backend.support.Fixtures;

@ExtendWith(MockitoExtension.class)
class InternacaoServiceTest {

    @Mock
    private InternacaoRepository internacaoRepository;

    @Mock
    private PacienteRepository pacienteRepository;

    @Mock
    private ProfissionalSaudeRepository profissionalRepository;

    @Mock
    private QuartoRepository quartoRepository;

    @InjectMocks
    private InternacaoService service;

    private final LocalDate hoje = LocalDate.now();

    private InternacaoRequest pedido() {
        return new InternacaoRequest(hoje, hoje.plusDays(5), "Observação",
                1, 2, 3);
    }

    private Internacao internacaoAtiva(Quarto quarto) {
        return new Internacao(hoje, hoje.plusDays(5), null,
                Fixtures.paciente(), Fixtures.clinico(), quarto);
    }

    private void tudoEncontrado(Quarto quarto) {
        ProfissionalSaude profissional = Fixtures.clinico();
        when(pacienteRepository.findById(1))
                .thenReturn(Optional.of(Fixtures.paciente()));
        when(profissionalRepository.findById(2))
                .thenReturn(Optional.of(profissional));
        when(quartoRepository.findById(3)).thenReturn(Optional.of(quarto));
    }

    @Test
    void internaPacienteEOcupaOQuarto() {
        Quarto quarto = new Quarto(101, 1, 2, TipoQuarto.ENFERMARIA);
        tudoEncontrado(quarto);
        when(internacaoRepository.save(any(Internacao.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Internacao internacao = service.cadastrar(pedido());

        assertEquals(quarto, internacao.getQuarto());
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    void naoInternaEmQuartoSemVagas() {
        Quarto quarto = new Quarto(305, 3, 1, TipoQuarto.UTI);
        internacaoAtiva(quarto);
        tudoEncontrado(quarto);

        assertThrows(RegraDeNegocioException.class,
                () -> service.cadastrar(pedido()));
        verify(internacaoRepository, never()).save(any());
    }

    @Test
    void exigeTodosOsDadosObrigatorios() {
        InternacaoRequest semQuarto = new InternacaoRequest(hoje,
                hoje.plusDays(1), null, 1, 2, null);
        InternacaoRequest semDatas = new InternacaoRequest(null, null, null,
                1, 2, 3);

        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(semQuarto));
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(semDatas));
    }

    @Test
    void pacienteInexistenteLancaNaoEncontrado() {
        when(pacienteRepository.findById(1)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.cadastrar(pedido()));
    }

    @Test
    void quartoInexistenteLancaNaoEncontrado() {
        when(pacienteRepository.findById(1))
                .thenReturn(Optional.of(Fixtures.paciente()));
        when(profissionalRepository.findById(2))
                .thenReturn(Optional.of(Fixtures.clinico()));
        when(quartoRepository.findById(3)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.cadastrar(pedido()));
    }

    @Test
    void registrarAltaLiberaOLeito() {
        Quarto quarto = new Quarto(101, 1, 1, TipoQuarto.ENFERMARIA);
        Internacao internacao = internacaoAtiva(quarto);
        when(internacaoRepository.findById(9))
                .thenReturn(Optional.of(internacao));

        service.registrarAlta(9, hoje);

        assertFalse(internacao.estaAtiva());
        assertEquals(SituacaoQuarto.DISPONIVEL, quarto.getSituacao());
        verify(internacaoRepository).save(internacao);
    }

    @Test
    void naoAtualizaInternacaoEncerrada() {
        Internacao internacao = internacaoAtiva(
                new Quarto(101, 1, 1, TipoQuarto.ENFERMARIA));
        internacao.registrarAlta(hoje);
        when(internacaoRepository.findById(9))
                .thenReturn(Optional.of(internacao));

        assertThrows(RegraDeNegocioException.class,
                () -> service.atualizar(9, pedido()));
    }

    @Test
    void atualizacaoNaoAceitaPrevisaoAnteriorAEntrada() {
        Internacao internacao = internacaoAtiva(
                new Quarto(101, 1, 1, TipoQuarto.ENFERMARIA));
        when(internacaoRepository.findById(9))
                .thenReturn(Optional.of(internacao));

        InternacaoRequest invalido = new InternacaoRequest(hoje,
                hoje.minusDays(2), null, 1, 2, 3);

        assertThrows(DadosInvalidosException.class,
                () -> service.atualizar(9, invalido));
    }

    @Test
    void naoExcluiInternacaoAtiva() {
        Internacao internacao = internacaoAtiva(
                new Quarto(101, 1, 1, TipoQuarto.ENFERMARIA));
        when(internacaoRepository.findById(9))
                .thenReturn(Optional.of(internacao));

        assertThrows(RegraDeNegocioException.class, () -> service.excluir(9));
        verify(internacaoRepository, never()).delete(any());
    }

    @Test
    void excluiInternacaoComAlta() {
        Internacao internacao = internacaoAtiva(
                new Quarto(101, 1, 1, TipoQuarto.ENFERMARIA));
        internacao.registrarAlta(hoje);
        when(internacaoRepository.findById(9))
                .thenReturn(Optional.of(internacao));

        service.excluir(9);

        verify(internacaoRepository).delete(internacao);
    }
}
