package grupo4.backend.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import grupo4.backend.models.enums.StatusConsulta;

class StatusConsultaTest {

    @ParameterizedTest(name = "{0} -> {1} é permitido")
    @CsvSource({
        "AGENDADA,CONFIRMADA",
        "AGENDADA,CANCELADA",
        "AGENDADA,NAO_COMPARECEU",
        "CONFIRMADA,EM_ATENDIMENTO",
        "CONFIRMADA,CANCELADA",
        "CONFIRMADA,NAO_COMPARECEU",
        "EM_ATENDIMENTO,CONCLUIDA"
    })
    void transicoesPermitidas(StatusConsulta de, StatusConsulta para) {
        assertTrue(de.podeMudarPara(para));
    }

    @ParameterizedTest(name = "{0} -> {1} é proibido")
    @CsvSource({
        "AGENDADA,CONCLUIDA",
        "AGENDADA,EM_ATENDIMENTO",
        "CONFIRMADA,CONCLUIDA",
        "CONFIRMADA,AGENDADA",
        "EM_ATENDIMENTO,AGENDADA",
        "EM_ATENDIMENTO,CANCELADA",
        "CONCLUIDA,AGENDADA",
        "CONCLUIDA,CANCELADA",
        "CANCELADA,AGENDADA",
        "CANCELADA,CONCLUIDA",
        "NAO_COMPARECEU,AGENDADA",
        "NAO_COMPARECEU,CONCLUIDA"
    })
    void transicoesProibidas(StatusConsulta de, StatusConsulta para) {
        assertFalse(de.podeMudarPara(para));
    }

    @Test
    void apenasSituacoesEncerradasSaoFinais() {
        assertTrue(StatusConsulta.CONCLUIDA.isFinal());
        assertTrue(StatusConsulta.CANCELADA.isFinal());
        assertTrue(StatusConsulta.NAO_COMPARECEU.isFinal());
        assertFalse(StatusConsulta.AGENDADA.isFinal());
        assertFalse(StatusConsulta.CONFIRMADA.isFinal());
        assertFalse(StatusConsulta.EM_ATENDIMENTO.isFinal());
    }

    @Test
    void existemTodasAsSituacoesDoEnunciado() {
        assertEquals(6, StatusConsulta.values().length);
    }
}
