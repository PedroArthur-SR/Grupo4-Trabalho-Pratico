package grupo4.backend.controllers;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import grupo4.backend.dto.ConsultaRequest;
import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.GlobalExceptionHandler;
import grupo4.backend.exceptions.RecursoNaoEncontradoException;
import grupo4.backend.exceptions.RegraDeNegocioException;
import grupo4.backend.models.enums.StatusConsulta;
import grupo4.backend.services.ConsultaService;
import grupo4.backend.services.InternacaoService;
import grupo4.backend.services.PacienteService;
import grupo4.backend.services.QuartoService;

/**
 * Verifica se cada exceção vira o status HTTP e a mensagem corretos,
 * usando os controllers reais com os services simulados (Mockito).
 */
class TratamentoDeExcecoesTest {

    private ConsultaService consultaService;
    private PacienteService pacienteService;
    private QuartoService quartoService;
    private InternacaoService internacaoService;
    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        consultaService = mock(ConsultaService.class);
        pacienteService = mock(PacienteService.class);
        quartoService = mock(QuartoService.class);
        internacaoService = mock(InternacaoService.class);

        mvc = MockMvcBuilders
                .standaloneSetup(
                        new ConsultaController(consultaService),
                        new PacienteController(pacienteService),
                        new QuartoController(quartoService),
                        new InternacaoController(internacaoService))
                .setControllerAdvice(new GlobalExceptionHandler())
                .build();
    }

    private String corpo(MvcResult resultado) throws Exception {
        return resultado.getResponse().getContentAsString();
    }

    private static final String CONSULTA_VALIDA = """
            {"tipo":"ROTINA","data":"2030-12-01","horario":"09:00",
             "motivo":"Check-up","pacienteId":1,"profissionalId":2}
            """;

    @Test
    void recursoNaoEncontradoVira404() throws Exception {
        when(consultaService.buscarPorId(99)).thenThrow(
                new RecursoNaoEncontradoException("Consulta não encontrada"));

        MvcResult resultado = mvc.perform(get("/consultas/99"))
                .andExpect(status().isNotFound())
                .andReturn();

        assertTrue(corpo(resultado).contains("Consulta não encontrada"));
        assertTrue(corpo(resultado).contains("\"status\":404"));
    }

    @Test
    void dadosInvalidosViram400() throws Exception {
        when(consultaService.cadastrar(any(ConsultaRequest.class)))
                .thenThrow(new DadosInvalidosException(
                        "Consulta de rotina exige um médico clínico-geral."));

        MvcResult resultado = mvc.perform(post("/consultas")
                .contentType(MediaType.APPLICATION_JSON)
                .content(CONSULTA_VALIDA))
                .andExpect(status().isBadRequest())
                .andReturn();

        assertTrue(corpo(resultado).contains("clínico-geral"));
    }

    @Test
    void regraDeNegocioVira409() throws Exception {
        when(consultaService.mudarStatus(1, StatusConsulta.CANCELADA))
                .thenThrow(new RegraDeNegocioException(
                        "Não é possível mudar a consulta de CONCLUIDA para CANCELADA."));

        MvcResult resultado = mvc.perform(patch("/consultas/1/cancelar"))
                .andExpect(status().isConflict())
                .andReturn();

        assertTrue(corpo(resultado).contains("CONCLUIDA"));
    }

    @Test
    void excecoesGenericasDoJavaTambemSaoTratadas() throws Exception {
        when(consultaService.buscarPorId(1))
                .thenThrow(new IllegalStateException("Estado inválido"));
        when(consultaService.buscarPorId(2))
                .thenThrow(new IllegalArgumentException("Argumento inválido"));

        mvc.perform(get("/consultas/1")).andExpect(status().isConflict());
        mvc.perform(get("/consultas/2")).andExpect(status().isBadRequest());
    }

    @Test
    void jsonMalFormadoVira400() throws Exception {
        mvc.perform(post("/consultas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{isso nao e json"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void valorInvalidoDeEnumVira400() throws Exception {
        mvc.perform(post("/quartos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"numero":1,"andar":1,"capacidadeMaxima":2,
                         "tipo":"CASTELO"}
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void dataInvalidaNoCorpoVira400() throws Exception {
        mvc.perform(post("/consultas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"tipo":"ROTINA","data":"31/12/2030","horario":"09:00",
                         "motivo":"x","pacienteId":1,"profissionalId":2}
                        """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void validacaoDoCorpoListaOsCamposInvalidos() throws Exception {
        MvcResult resultado = mvc.perform(post("/quartos")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                        {"numero":0,"andar":-1,"capacidadeMaxima":0,
                         "tipo":"UTI"}
                        """))
                .andExpect(status().isBadRequest())
                .andReturn();

        String json = corpo(resultado);
        assertTrue(json.contains("numero"));
        assertTrue(json.contains("capacidadeMaxima"));
        assertTrue(json.contains("detalhes"));
    }

    @Test
    void consultaSemCamposObrigatoriosVira400() throws Exception {
        mvc.perform(post("/consultas")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parametroObrigatorioAusenteVira400() throws Exception {
        mvc.perform(patch("/internacoes/1/alta"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void parametroComFormatoInvalidoVira400() throws Exception {
        mvc.perform(patch("/internacoes/1/alta").param("data", "ontem"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void idComFormatoInvalidoVira400() throws Exception {
        mvc.perform(get("/pacientes/abc")).andExpect(status().isBadRequest());
    }

    @Test
    void violacaoDeIntegridadeVira409() throws Exception {
        doThrow(new DataIntegrityViolationException("FK"))
                .when(pacienteService).excluir(1);

        mvc.perform(delete("/pacientes/1")).andExpect(status().isConflict());
    }

    @Test
    void erroInesperadoVira500SemVazarDetalhesInternos() throws Exception {
        when(quartoService.listarTodos())
                .thenThrow(new RuntimeException("senha do banco: 1234"));

        MvcResult resultado = mvc.perform(get("/quartos"))
                .andExpect(status().isInternalServerError())
                .andReturn();

        assertTrue(corpo(resultado).contains("Erro interno"));
        assertFalse(corpo(resultado).contains("senha do banco"));
    }

    @Test
    void caminhoFelizContinuaFuncionando() throws Exception {
        when(quartoService.listarTodos()).thenReturn(List.of());
        when(internacaoService.listarTodos()).thenReturn(List.of());

        mvc.perform(get("/quartos")).andExpect(status().isOk());
        mvc.perform(get("/internacoes")).andExpect(status().isOk());
    }
}
