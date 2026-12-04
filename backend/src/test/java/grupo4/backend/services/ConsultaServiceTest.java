package grupo4.backend.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import grupo4.backend.dto.ConsultaRequest;
import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RecursoNaoEncontradoException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.Consulta;
import grupo4.backend.models.ConsultaEspecializada;
import grupo4.backend.models.ConsultaRotina;
import grupo4.backend.models.Paciente;
import grupo4.backend.models.ProfissionalSaude;
import grupo4.backend.models.enums.Especialidade;
import grupo4.backend.models.enums.StatusConsulta;
import grupo4.backend.repositories.ConsultaRepository;
import grupo4.backend.repositories.PacienteRepository;
import grupo4.backend.repositories.ProfissionalSaudeRepository;
import grupo4.backend.support.Fixtures;

@ExtendWith(MockitoExtension.class)
class ConsultaServiceTest {

    @Mock
    private ConsultaRepository consultaRepository;

    @Mock
    private PacienteRepository pacienteRepository;

    @Mock
    private ProfissionalSaudeRepository profissionalRepository;

    @InjectMocks
    private ConsultaService service;

    private final LocalDate amanha = LocalDate.now().plusDays(1);
    private final LocalTime nove = LocalTime.of(9, 0);

    private ConsultaRequest pedido(String tipo, Especialidade especialidade) {
        return new ConsultaRequest(tipo, amanha, nove, "Check-up", 1, 2,
                especialidade);
    }

    private void paciente1ProfissionalEncontrados(ProfissionalSaude profissional) {
        Paciente paciente = Fixtures.paciente();
        when(pacienteRepository.findById(1)).thenReturn(Optional.of(paciente));
        when(profissionalRepository.findById(2))
                .thenReturn(Optional.of(profissional));
    }

    // ---------- cadastro ----------

    @Test
    void cadastraConsultaDeRotinaComClinicoGeral() {
        paciente1ProfissionalEncontrados(Fixtures.clinico());
        when(consultaRepository.save(any(Consulta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Consulta consulta = service.cadastrar(pedido("ROTINA", null));

        assertInstanceOf(ConsultaRotina.class, consulta);
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatusConsulta());
        verify(consultaRepository).save(consulta);
    }

    @Test
    void cadastraConsultaEspecializadaComEspecialistaCompativel() {
        paciente1ProfissionalEncontrados(
                Fixtures.especialista(Especialidade.CARDIOLOGIA));
        when(consultaRepository.save(any(Consulta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Consulta consulta = service.cadastrar(
                pedido("ESPECIALIZADA", Especialidade.CARDIOLOGIA));

        assertInstanceOf(ConsultaEspecializada.class, consulta);
    }

    @Test
    void tipoDaConsultaNaoDependeDeMaiusculas() {
        paciente1ProfissionalEncontrados(Fixtures.clinico());
        when(consultaRepository.save(any(Consulta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        assertInstanceOf(ConsultaRotina.class,
                service.cadastrar(pedido("rotina", null)));
    }

    @Test
    void consultaDeRotinaRejeitaMedicoEspecialista() {
        paciente1ProfissionalEncontrados(
                Fixtures.especialista(Especialidade.NEUROLOGIA));

        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido("ROTINA", null)));
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void consultaEspecializadaRejeitaClinicoGeral() {
        paciente1ProfissionalEncontrados(Fixtures.clinico());

        assertThrows(DadosInvalidosException.class, () -> service
                .cadastrar(pedido("ESPECIALIZADA", Especialidade.CARDIOLOGIA)));
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void consultaEspecializadaExigeEspecialidade() {
        paciente1ProfissionalEncontrados(
                Fixtures.especialista(Especialidade.CARDIOLOGIA));

        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido("ESPECIALIZADA", null)));
    }

    @Test
    void consultaEspecializadaRejeitaEspecialidadeIncompativelComOMedico() {
        paciente1ProfissionalEncontrados(
                Fixtures.especialista(Especialidade.CARDIOLOGIA));

        assertThrows(DadosInvalidosException.class, () -> service
                .cadastrar(pedido("ESPECIALIZADA", Especialidade.ORTOPEDIA)));
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void rejeitaTipoInvalido() {
        paciente1ProfissionalEncontrados(Fixtures.clinico());

        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido("URGENCIA", null)));
    }

    @Test
    void rejeitaTipoEmBrancoOuNulo() {
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido(" ", null)));
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(pedido(null, null)));
    }

    @Test
    void rejeitaPedidoSemPacienteOuProfissional() {
        ConsultaRequest semPaciente = new ConsultaRequest("ROTINA", amanha,
                nove, "Check-up", null, 2, null);
        ConsultaRequest semProfissional = new ConsultaRequest("ROTINA", amanha,
                nove, "Check-up", 1, null, null);

        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(semPaciente));
        assertThrows(DadosInvalidosException.class,
                () -> service.cadastrar(semProfissional));
    }

    @Test
    void pacienteInexistenteLancaNaoEncontrado() {
        when(pacienteRepository.findById(1)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.cadastrar(pedido("ROTINA", null)));
    }

    @Test
    void profissionalInexistenteLancaNaoEncontrado() {
        when(pacienteRepository.findById(1))
                .thenReturn(Optional.of(Fixtures.paciente()));
        when(profissionalRepository.findById(2)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.cadastrar(pedido("ROTINA", null)));
    }

    // ---------- busca / atualização / exclusão ----------

    @Test
    void buscarConsultaInexistenteLancaNaoEncontrado() {
        when(consultaRepository.findById(99)).thenReturn(Optional.empty());

        assertThrows(RecursoNaoEncontradoException.class,
                () -> service.buscarPorId(99));
    }

    @Test
    void atualizaDataHorarioEMotivoDeConsultaAgendada() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        when(consultaRepository.findById(5)).thenReturn(Optional.of(consulta));
        when(consultaRepository.save(any(Consulta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Consulta atualizada = service.atualizar(5, new ConsultaRequest(
                "ROTINA", amanha.plusDays(2), LocalTime.of(15, 30), "Retorno",
                1, 2, null));

        assertEquals("Retorno", atualizada.getMotivo());
        assertEquals(LocalTime.of(15, 30), atualizada.getHorario());
        assertEquals(amanha.plusDays(2), atualizada.getData());
    }

    @Test
    void naoAtualizaConsultaQueNaoEstaAgendada() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        consulta.alterarStatus(StatusConsulta.CONFIRMADA);
        when(consultaRepository.findById(5)).thenReturn(Optional.of(consulta));

        assertThrows(RegraDeNegocioException.class,
                () -> service.atualizar(5, pedido("ROTINA", null)));
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void atualizacaoExigeMotivo() {
        when(consultaRepository.findById(5))
                .thenReturn(Optional.of(Fixtures.consultaRotina()));

        ConsultaRequest semMotivo = new ConsultaRequest("ROTINA", amanha, nove,
                " ", 1, 2, null);

        assertThrows(DadosInvalidosException.class,
                () -> service.atualizar(5, semMotivo));
    }

    @Test
    void excluiApenasConsultaAgendada() {
        ConsultaRotina agendada = Fixtures.consultaRotina();
        when(consultaRepository.findById(1)).thenReturn(Optional.of(agendada));

        service.excluir(1);

        verify(consultaRepository).delete(agendada);
    }

    @Test
    void naoExcluiConsultaCancelada() {
        ConsultaRotina cancelada = Fixtures.consultaRotina();
        cancelada.cancelar();
        when(consultaRepository.findById(1)).thenReturn(Optional.of(cancelada));

        assertThrows(RegraDeNegocioException.class, () -> service.excluir(1));
        verify(consultaRepository, never()).delete(any());
    }

    // ---------- situação da consulta ----------

    @Test
    void mudaDeSituacaoQuandoOFluxoPermite() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        when(consultaRepository.findById(1)).thenReturn(Optional.of(consulta));
        when(consultaRepository.save(any(Consulta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Consulta confirmada = service.mudarStatus(1, StatusConsulta.CONFIRMADA);

        assertEquals(StatusConsulta.CONFIRMADA, confirmada.getStatusConsulta());
    }

    @Test
    void rejeitaMudancaIncompativelComOAndamento() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        when(consultaRepository.findById(1)).thenReturn(Optional.of(consulta));

        assertThrows(RegraDeNegocioException.class,
                () -> service.mudarStatus(1, StatusConsulta.CONCLUIDA));
        assertEquals(StatusConsulta.AGENDADA, consulta.getStatusConsulta());
        verify(consultaRepository, never()).save(any());
    }

    @Test
    void consultaCanceladaNaoVoltaAAgendada() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        consulta.cancelar();
        when(consultaRepository.findById(1)).thenReturn(Optional.of(consulta));

        assertThrows(RegraDeNegocioException.class,
                () -> service.mudarStatus(1, StatusConsulta.AGENDADA));
    }

    @Test
    void realizarConcluiARegistraObservacoes() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        consulta.alterarStatus(StatusConsulta.CONFIRMADA);
        consulta.alterarStatus(StatusConsulta.EM_ATENDIMENTO);
        when(consultaRepository.findById(1)).thenReturn(Optional.of(consulta));
        when(consultaRepository.save(any(Consulta.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        Consulta concluida = service.realizar(1, "Exames normais");

        assertEquals(StatusConsulta.CONCLUIDA, concluida.getStatusConsulta());
        assertEquals("Exames normais", concluida.getObservacoesMedicas());
    }

    @Test
    void realizarSemObservacoesLancaDadosInvalidos() {
        ConsultaRotina consulta = Fixtures.consultaRotina();
        consulta.alterarStatus(StatusConsulta.CONFIRMADA);
        consulta.alterarStatus(StatusConsulta.EM_ATENDIMENTO);
        when(consultaRepository.findById(1)).thenReturn(Optional.of(consulta));

        assertThrows(DadosInvalidosException.class,
                () -> service.realizar(1, ""));
        verify(consultaRepository, never()).save(any());
    }
}
