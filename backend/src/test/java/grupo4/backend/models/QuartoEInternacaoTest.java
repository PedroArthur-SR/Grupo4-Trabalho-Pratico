package grupo4.backend.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;

import org.junit.jupiter.api.Test;

import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.enums.SituacaoQuarto;
import grupo4.backend.models.enums.TipoQuarto;
import grupo4.backend.support.Fixtures;

class QuartoEInternacaoTest {

    private Internacao internar(Quarto quarto) {
        LocalDate hoje = LocalDate.now();
        return new Internacao(hoje, hoje.plusDays(5), "Observação",
                Fixtures.paciente(), Fixtures.clinico(), quarto);
    }

    @Test
    void quartoNovoEstaDisponivel() {
        Quarto quarto = new Quarto(101, 1, 2, TipoQuarto.ENFERMARIA);

        assertEquals(SituacaoQuarto.DISPONIVEL, quarto.getSituacao());
        assertTrue(quarto.possuiVaga());
        assertEquals(0, quarto.getOcupacaoAtual());
    }

    @Test
    void quartoRejeitaDadosInvalidos() {
        assertThrows(DadosInvalidosException.class,
                () -> new Quarto(0, 1, 2, TipoQuarto.UTI));
        assertThrows(DadosInvalidosException.class,
                () -> new Quarto(1, -1, 2, TipoQuarto.UTI));
        assertThrows(DadosInvalidosException.class,
                () -> new Quarto(1, 1, 0, TipoQuarto.UTI));
        assertThrows(DadosInvalidosException.class,
                () -> new Quarto(1, 1, 2, null));
    }

    @Test
    void internacaoOcupaUmLeito() {
        Quarto quarto = new Quarto(204, 2, 2, TipoQuarto.APARTAMENTO);
        internar(quarto);

        assertEquals(1, quarto.getOcupacaoAtual());
        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());
        assertTrue(quarto.possuiVaga());
    }

    @Test
    void quartoNaoUltrapassaSuaCapacidade() {
        Quarto quarto = new Quarto(305, 3, 1, TipoQuarto.UTI);
        internar(quarto);

        assertFalse(quarto.possuiVaga());
        assertThrows(RegraDeNegocioException.class, () -> internar(quarto));
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    void altaLiberaOLeitoEOQuarto() {
        Quarto quarto = new Quarto(305, 3, 1, TipoQuarto.UTI);
        Internacao internacao = internar(quarto);

        internacao.registrarAlta(LocalDate.now());

        assertFalse(internacao.estaAtiva());
        assertTrue(quarto.possuiVaga());
        assertEquals(SituacaoQuarto.DISPONIVEL, quarto.getSituacao());
        assertEquals(0, quarto.getOcupacaoAtual());
    }

    @Test
    void quartoContinuaOcupadoSeAindaHaInternados() {
        Quarto quarto = new Quarto(210, 2, 2, TipoQuarto.ENFERMARIA);
        Internacao primeira = internar(quarto);
        internar(quarto);

        primeira.registrarAlta(LocalDate.now());

        assertEquals(SituacaoQuarto.OCUPADO, quarto.getSituacao());
        assertEquals(1, quarto.getOcupacaoAtual());
    }

    @Test
    void naoPermiteDarAltaDuasVezes() {
        Internacao internacao = internar(
                new Quarto(1, 1, 1, TipoQuarto.ENFERMARIA));
        internacao.registrarAlta(LocalDate.now());

        assertThrows(RegraDeNegocioException.class,
                () -> internacao.registrarAlta(LocalDate.now()));
    }

    @Test
    void altaNaoPodeSerAnteriorAEntrada() {
        Internacao internacao = internar(
                new Quarto(1, 1, 1, TipoQuarto.ENFERMARIA));

        assertThrows(DadosInvalidosException.class,
                () -> internacao.registrarAlta(LocalDate.now().minusDays(1)));
        assertTrue(internacao.estaAtiva());
    }

    @Test
    void dataPrevistaNaoPodeSerAnteriorAEntrada() {
        Quarto quarto = new Quarto(1, 1, 1, TipoQuarto.ENFERMARIA);
        LocalDate hoje = LocalDate.now();

        assertThrows(DadosInvalidosException.class,
                () -> new Internacao(hoje, hoje.minusDays(1), null,
                        Fixtures.paciente(), Fixtures.clinico(), quarto));
        assertTrue(quarto.possuiVaga());
    }

    @Test
    void internacaoExigePacienteProfissionalEQuarto() {
        LocalDate hoje = LocalDate.now();
        Quarto quarto = new Quarto(1, 1, 1, TipoQuarto.ENFERMARIA);

        assertThrows(DadosInvalidosException.class,
                () -> new Internacao(hoje, hoje, null, null,
                        Fixtures.clinico(), quarto));
        assertThrows(DadosInvalidosException.class,
                () -> new Internacao(hoje, hoje, null, Fixtures.paciente(),
                        null, quarto));
        assertThrows(DadosInvalidosException.class,
                () -> new Internacao(hoje, hoje, null, Fixtures.paciente(),
                        Fixtures.clinico(), null));
    }
}
