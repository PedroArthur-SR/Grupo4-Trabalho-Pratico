package grupo4.backend.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.enums.StatusProcedimento;
import grupo4.backend.support.Fixtures;

class ProcedimentoCirurgicoTest {

    private ProcedimentoCirurgico novo() {
        return new ProcedimentoCirurgico("Reconstrução do ligamento", "Eletiva",
                "Jejum de 8h", LocalDate.now().plusDays(3), LocalTime.of(8, 0),
                Fixtures.paciente(), Fixtures.cirurgiao());
    }

    @Test
    void procedimentoNovoComecaAgendado() {
        ProcedimentoCirurgico procedimento = novo();

        assertEquals(StatusProcedimento.AGENDADO,
                procedimento.getStatusProcedimento());
        assertNull(procedimento.getDataRealizada());
    }

    @Test
    void naoPermiteConcluirSemTerIniciado() {
        ProcedimentoCirurgico procedimento = novo();

        assertThrows(RegraDeNegocioException.class,
                () -> procedimento.concluir("Tudo certo"));
        assertEquals(StatusProcedimento.AGENDADO,
                procedimento.getStatusProcedimento());
    }

    @Test
    void iniciarRegistraDataEHorarioEfetivos() {
        ProcedimentoCirurgico procedimento = novo();
        procedimento.iniciar();

        assertEquals(StatusProcedimento.EM_ANDAMENTO,
                procedimento.getStatusProcedimento());
        assertNotNull(procedimento.getDataRealizada());
        assertNotNull(procedimento.getHorarioRealizado());
    }

    @Test
    void fluxoCompletoAteConcluir() {
        ProcedimentoCirurgico procedimento = novo();
        procedimento.iniciar();
        procedimento.concluir("Sem intercorrências");

        assertEquals(StatusProcedimento.CONCLUIDO,
                procedimento.getStatusProcedimento());
        assertEquals("Sem intercorrências",
                procedimento.getObservacoesPosOperatorias());
    }

    @Test
    void concluirExigeObservacoesPosOperatorias() {
        ProcedimentoCirurgico procedimento = novo();
        procedimento.iniciar();

        assertThrows(DadosInvalidosException.class,
                () -> procedimento.concluir(" "));
    }

    @Test
    void procedimentoAgendadoPodeSerCancelado() {
        ProcedimentoCirurgico procedimento = novo();
        procedimento.cancelar();

        assertEquals(StatusProcedimento.CANCELADO,
                procedimento.getStatusProcedimento());
    }

    @Test
    void procedimentoEmAndamentoNaoPodeSerCancelado() {
        ProcedimentoCirurgico procedimento = novo();
        procedimento.iniciar();

        assertThrows(RegraDeNegocioException.class, procedimento::cancelar);
    }

    @Test
    void procedimentoCanceladoNaoPodeSerIniciado() {
        ProcedimentoCirurgico procedimento = novo();
        procedimento.cancelar();

        assertThrows(RegraDeNegocioException.class, procedimento::iniciar);
    }

    @Test
    void exigeDescricaoETipoECirurgiaoEPaciente() {
        LocalDate data = LocalDate.now().plusDays(1);
        LocalTime hora = LocalTime.of(8, 0);

        assertThrows(DadosInvalidosException.class,
                () -> new ProcedimentoCirurgico(" ", "Eletiva", null, data,
                        hora, Fixtures.paciente(), Fixtures.cirurgiao()));
        assertThrows(DadosInvalidosException.class,
                () -> new ProcedimentoCirurgico("Cirurgia", null, null, data,
                        hora, Fixtures.paciente(), Fixtures.cirurgiao()));
        assertThrows(DadosInvalidosException.class,
                () -> new ProcedimentoCirurgico("Cirurgia", "Eletiva", null,
                        data, hora, Fixtures.paciente(), null));
        assertThrows(DadosInvalidosException.class,
                () -> new ProcedimentoCirurgico("Cirurgia", "Eletiva", null,
                        data, hora, null, Fixtures.cirurgiao()));
    }
}
