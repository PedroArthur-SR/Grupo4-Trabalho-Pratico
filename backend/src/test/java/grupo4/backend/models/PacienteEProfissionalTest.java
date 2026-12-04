package grupo4.backend.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.Test;

import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.models.enums.Especialidade;
import grupo4.backend.support.Fixtures;

class PacienteEProfissionalTest {

    private Paciente nascidoEm(LocalDate data) {
        return new Paciente("Teste", "000", "t@t.com", "000", data, null, null);
    }

    @Test
    void calculaIdadeCompleta() {
        assertEquals(30,
                nascidoEm(LocalDate.now().minusYears(30)).calcularIdade());
    }

    @Test
    void naoContaOAnoSeAindaNaoFezAniversario() {
        LocalDate nascimento = LocalDate.now().minusYears(30).plusDays(1);

        assertEquals(29, nascidoEm(nascimento).calcularIdade());
    }

    @Test
    void rejeitaNascimentoFuturoOuNulo() {
        assertThrows(DadosInvalidosException.class,
                () -> nascidoEm(LocalDate.now().plusDays(1)).calcularIdade());
        assertThrows(DadosInvalidosException.class,
                () -> nascidoEm(null).calcularIdade());
    }

    @Test
    void historicoNaoAceitaInformacaoVazia() {
        HistoricoMedico historico = new HistoricoMedico();
        historico.adicionarInformacao("Alergia a dipirona");

        assertEquals(1, historico.getInformacoesRelevantes().size());
        assertThrows(DadosInvalidosException.class,
                () -> historico.adicionarInformacao(" "));
    }

    @Test
    void categoriasDeProfissionalTemSeuTipo() {
        assertEquals("CLINICO_GERAL", Fixtures.clinico().getTipo());
        assertEquals("ESPECIALISTA",
                Fixtures.especialista(Especialidade.NEUROLOGIA).getTipo());
        assertEquals("CIRURGIAO", Fixtures.cirurgiao().getTipo());
    }

    @Test
    void especialistaGuardaSuaEspecialidade() {
        assertEquals(Especialidade.ORTOPEDIA,
                Fixtures.especialista(Especialidade.ORTOPEDIA)
                        .getEspecialidade());
    }

    @Test
    void profissionalSemDisponibilidadeNaoEstaDisponivel() {
        assertFalse(Fixtures.clinico()
                .estaDisponivel(LocalDate.now(), LocalTime.NOON));
        assertFalse(Fixtures.clinico().estaDisponivel(null, null));
    }

    @Test
    void disponibilidadeContemHorarioDeInicioMasNaoDeFim() {
        Disponibilidade disponibilidade = new Disponibilidade(
                DayOfWeek.MONDAY, LocalTime.of(8, 0), LocalTime.of(12, 0));

        assertTrue(disponibilidade.contem(LocalTime.of(8, 0)));
        assertTrue(disponibilidade.contem(LocalTime.of(11, 59)));
        assertFalse(disponibilidade.contem(LocalTime.of(12, 0)));
        assertFalse(disponibilidade.contem(LocalTime.of(7, 59)));
    }

    @Test
    void disponibilidadeExigeInicioAntesDoFim() {
        assertThrows(DadosInvalidosException.class,
                () -> new Disponibilidade(DayOfWeek.MONDAY,
                        LocalTime.of(12, 0), LocalTime.of(8, 0)));
        assertThrows(DadosInvalidosException.class,
                () -> new Disponibilidade(null,
                        LocalTime.of(8, 0), LocalTime.of(12, 0)));
    }
}
