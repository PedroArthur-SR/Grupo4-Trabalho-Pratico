package grupo4.backend.integration;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import com.jayway.jsonpath.JsonPath;

/**
 * Teste de ponta a ponta: sobe a aplicação inteira com o banco H2 em memória
 * e percorre os fluxos reais da API, como o front-end faz.
 */
@SpringBootTest
class FluxoCompletoIntegracaoTest {

    @Autowired
    private WebApplicationContext contexto;

    private MockMvc mvc;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).build();
    }

    // ---------- utilitários ----------

    private ResultActions enviar(
            org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder requisicao,
            String json) throws Exception {
        return mvc.perform(requisicao
                .contentType(MediaType.APPLICATION_JSON).content(json));
    }

    private int idDe(ResultActions resposta) throws Exception {
        String corpo = resposta.andReturn().getResponse().getContentAsString();
        return JsonPath.read(corpo, "$.id");
    }

    private String corpoDe(ResultActions resposta) throws Exception {
        return resposta.andReturn().getResponse().getContentAsString();
    }

    private String cpfUnico() {
        return "CPF-" + System.nanoTime();
    }

    private int criarPaciente() throws Exception {
        return idDe(enviar(post("/pacientes"), """
                {"nome":"Ana Souza","telefone":"(31) 99876-5432",
                 "email":"ana@email.com","cpf":"%s",
                 "dataNascimento":"1990-03-12",
                 "endereco":{"logradouro":"Rua das Flores","numero":120,
                   "bairro":"Centro","cidade":"Belo Horizonte",
                   "estado":"MG","cep":"30000-000"}}
                """.formatted(cpfUnico())).andExpect(status().isCreated()));
    }

    private int criarClinico() throws Exception {
        return idDe(enviar(post("/profissionais"), """
                {"tipo":"CLINICO_GERAL","nome":"Dra. Marina Alves",
                 "registroProfissional":"CRM-MG 51234",
                 "telefone":"(31) 99555-2020","email":"marina@hospital.com"}
                """).andExpect(status().isCreated()));
    }

    private int criarQuarto(int capacidade) throws Exception {
        return idDe(enviar(post("/quartos"), """
                {"numero":%d,"andar":2,"capacidadeMaxima":%d,"tipo":"ENFERMARIA"}
                """.formatted((int) (Math.abs(System.nanoTime()) % 100000) + 1,
                        capacidade)).andExpect(status().isCreated()));
    }

    private String corpoInternacao(int paciente, int profissional, int quarto) {
        return """
                {"dataEntrada":"2026-11-01","dataPrevistaAlta":"2026-11-10",
                 "observacoes":"Observação","pacienteId":%d,
                 "profissionalId":%d,"quartoId":%d}
                """.formatted(paciente, profissional, quarto);
    }

    // ---------- testes ----------

    @Test
    void registroInexistenteDevolve404ComMensagem() throws Exception {
        ResultActions resposta = mvc.perform(get("/pacientes/999999"))
                .andExpect(status().isNotFound());

        assertTrue(corpoDe(resposta).contains("Paciente não encontrado"));
    }

    @Test
    void cpfDuplicadoDevolve409() throws Exception {
        String cpf = cpfUnico();
        String paciente = """
                {"nome":"Ana","telefone":"1","email":"a@a.com","cpf":"%s",
                 "dataNascimento":"1990-03-12"}
                """.formatted(cpf);

        enviar(post("/pacientes"), paciente).andExpect(status().isCreated());
        enviar(post("/pacientes"), paciente).andExpect(status().isConflict());
    }

    @Test
    void pacienteSemNomeDevolve400() throws Exception {
        enviar(post("/pacientes"), """
                {"nome":" ","cpf":"%s","dataNascimento":"1990-03-12"}
                """.formatted(cpfUnico())).andExpect(status().isBadRequest());
    }

    @Test
    void fluxoCompletoDeUmaConsulta() throws Exception {
        int paciente = criarPaciente();
        int clinico = criarClinico();

        String corpo = """
                {"tipo":"ROTINA","data":"2030-12-01","horario":"09:00",
                 "motivo":"Check-up","pacienteId":%d,"profissionalId":%d}
                """.formatted(paciente, clinico);

        int consulta = idDe(enviar(post("/consultas"), corpo)
                .andExpect(status().isCreated()));

        // a listagem serializa sem laços e traz a situação
        String lista = corpoDe(mvc.perform(get("/consultas"))
                .andExpect(status().isOk()));
        assertTrue(lista.contains("AGENDADA"));
        assertTrue(lista.contains("\"tipo\":\"ROTINA\""));

        // não pode concluir sem passar pelo fluxo
        mvc.perform(patch("/consultas/" + consulta + "/iniciar"))
                .andExpect(status().isConflict());

        mvc.perform(patch("/consultas/" + consulta + "/confirmar"))
                .andExpect(status().isOk());
        mvc.perform(patch("/consultas/" + consulta + "/iniciar"))
                .andExpect(status().isOk());

        // concluir exige observações
        enviar(patch("/consultas/" + consulta + "/realizar"),
                "{\"observacoes\":\"  \"}")
                .andExpect(status().isBadRequest());

        enviar(patch("/consultas/" + consulta + "/realizar"),
                "{\"observacoes\":\"Exames normais\"}")
                .andExpect(status().isOk());

        // consulta concluída não pode ser cancelada nem voltar a agendada
        mvc.perform(patch("/consultas/" + consulta + "/cancelar"))
                .andExpect(status().isConflict());
        mvc.perform(patch("/consultas/" + consulta + "/confirmar"))
                .andExpect(status().isConflict());

        String detalhe = corpoDe(mvc.perform(get("/consultas/" + consulta))
                .andExpect(status().isOk()));
        assertTrue(detalhe.contains("CONCLUIDA"));
        assertTrue(detalhe.contains("Exames normais"));
    }

    @Test
    void consultaDeRotinaComEspecialistaDevolve400() throws Exception {
        int paciente = criarPaciente();
        int especialista = idDe(enviar(post("/profissionais"), """
                {"tipo":"ESPECIALISTA","nome":"Dr. Carlos Lima",
                 "registroProfissional":"CRM-MG 45678",
                 "telefone":"(31) 99555-1010","email":"carlos@hospital.com",
                 "especialidade":"CARDIOLOGIA"}
                """).andExpect(status().isCreated()));

        enviar(post("/consultas"), """
                {"tipo":"ROTINA","data":"2030-12-01","horario":"09:00",
                 "motivo":"Check-up","pacienteId":%d,"profissionalId":%d}
                """.formatted(paciente, especialista))
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultaComPacienteInexistenteDevolve404() throws Exception {
        int clinico = criarClinico();

        enviar(post("/consultas"), """
                {"tipo":"ROTINA","data":"2030-12-01","horario":"09:00",
                 "motivo":"Check-up","pacienteId":999999,"profissionalId":%d}
                """.formatted(clinico)).andExpect(status().isNotFound());
    }

    @Test
    void quartoRespeitaCapacidadeEListaOcupacao() throws Exception {
        int paciente = criarPaciente();
        int clinico = criarClinico();
        int quarto = criarQuarto(1);

        int internacao = idDe(enviar(post("/internacoes"),
                corpoInternacao(paciente, clinico, quarto))
                .andExpect(status().isCreated()));

        // quarto lotado: nova internação é recusada
        enviar(post("/internacoes"),
                corpoInternacao(paciente, clinico, quarto))
                .andExpect(status().isConflict());

        // a listagem de quartos serializa sem laço e mostra a ocupação
        String quartos = corpoDe(mvc.perform(get("/quartos"))
                .andExpect(status().isOk()));
        assertTrue(quartos.contains("\"ocupacaoAtual\":1"));

        // não exclui quarto com internações
        mvc.perform(delete("/quartos/" + quarto))
                .andExpect(status().isConflict());

        // não exclui internação ativa
        mvc.perform(delete("/internacoes/" + internacao))
                .andExpect(status().isConflict());

        // alta antes da entrada é inválida
        mvc.perform(patch("/internacoes/" + internacao + "/alta")
                .param("data", "2026-10-01"))
                .andExpect(status().isBadRequest());

        mvc.perform(patch("/internacoes/" + internacao + "/alta")
                .param("data", "2026-11-05"))
                .andExpect(status().isNoContent());

        // segunda alta é recusada
        mvc.perform(patch("/internacoes/" + internacao + "/alta")
                .param("data", "2026-11-06"))
                .andExpect(status().isConflict());

        // o leito foi liberado e a internação já pode ser excluída
        String depois = corpoDe(mvc.perform(get("/quartos/" + quarto))
                .andExpect(status().isOk()));
        assertTrue(depois.contains("\"ocupacaoAtual\":0"));

        mvc.perform(delete("/internacoes/" + internacao))
                .andExpect(status().isNoContent());
    }

    @Test
    void pacienteComConsultaNaoPodeSerExcluido() throws Exception {
        int paciente = criarPaciente();
        int clinico = criarClinico();

        enviar(post("/consultas"), """
                {"tipo":"ROTINA","data":"2030-12-01","horario":"09:00",
                 "motivo":"Check-up","pacienteId":%d,"profissionalId":%d}
                """.formatted(paciente, clinico))
                .andExpect(status().isCreated());

        mvc.perform(delete("/pacientes/" + paciente))
                .andExpect(status().isConflict());
    }

    @Test
    void pacienteComHistoricoSerializaSemLaco() throws Exception {
        enviar(post("/pacientes"), """
                {"nome":"Joao","telefone":"1","email":"j@j.com","cpf":"%s",
                 "dataNascimento":"1985-07-25",
                 "historico":{"informacoesRelevantes":["Alergia a dipirona"]}}
                """.formatted(cpfUnico())).andExpect(status().isCreated());

        String lista = corpoDe(mvc.perform(get("/pacientes"))
                .andExpect(status().isOk()));
        assertTrue(lista.contains("Alergia a dipirona"));
    }
}
