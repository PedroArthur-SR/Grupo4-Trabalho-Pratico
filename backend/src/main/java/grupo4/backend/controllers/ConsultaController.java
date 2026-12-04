
package grupo4.backend.controllers;

import grupo4.backend.dto.ConsultaRequest;
import grupo4.backend.dto.ObservacaoRequest;
import grupo4.backend.models.enums.StatusConsulta;
import jakarta.validation.Valid;
import grupo4.backend.models.Consulta;
import grupo4.backend.services.ConsultaService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/consultas")
public class ConsultaController {

    private final ConsultaService consultaService;

    public ConsultaController(ConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    @GetMapping
    public ResponseEntity<List<Consulta>> listarTodos() {
        return ResponseEntity.ok(
            consultaService.listarTodos()
        );
    }

    @GetMapping("/{id}")
    public ResponseEntity<Consulta> buscarPorId(
            @PathVariable Integer id) {

        return ResponseEntity.ok(
            consultaService.buscarPorId(id)
        );
    }

    @PostMapping
    public ResponseEntity<Consulta> cadastrar(
            @Valid @RequestBody ConsultaRequest dados) {

        Consulta novaConsulta = consultaService.cadastrar(dados);

        return ResponseEntity.status(201).body(novaConsulta);
    }

    @PutMapping("/{id}")
    public ResponseEntity<Consulta> atualizar(
            @PathVariable Integer id,
            @Valid @RequestBody ConsultaRequest dados) {

        Consulta consultaAtualizada =
                consultaService.atualizar(id, dados);

        return ResponseEntity.ok(consultaAtualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
            @PathVariable Integer id) {

        consultaService.excluir(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/confirmar")
    public ResponseEntity<Consulta> confirmar(@PathVariable Integer id) {
        return ResponseEntity.ok(
            consultaService.mudarStatus(id, StatusConsulta.CONFIRMADA)
        );
    }

    @PatchMapping("/{id}/iniciar")
    public ResponseEntity<Consulta> iniciar(@PathVariable Integer id) {
        return ResponseEntity.ok(
            consultaService.mudarStatus(id, StatusConsulta.EM_ATENDIMENTO)
        );
    }

    @PatchMapping("/{id}/realizar")
    public ResponseEntity<Consulta> realizar(
            @PathVariable Integer id,
            @RequestBody ObservacaoRequest dados) {

        return ResponseEntity.ok(
            consultaService.realizar(id, dados.observacoes())
        );
    }

    @PatchMapping("/{id}/cancelar")
    public ResponseEntity<Consulta> cancelar(@PathVariable Integer id) {
        return ResponseEntity.ok(
            consultaService.mudarStatus(id, StatusConsulta.CANCELADA)
        );
    }

    @PatchMapping("/{id}/nao-compareceu")
    public ResponseEntity<Consulta> naoCompareceu(@PathVariable Integer id) {
        return ResponseEntity.ok(
            consultaService.mudarStatus(id, StatusConsulta.NAO_COMPARECEU)
        );
    }
}
