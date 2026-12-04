
package grupo4.backend.models;

import grupo4.backend.exceptions.DadosInvalidosException;

import java.util.List;
import java.util.ArrayList;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

@Entity
public class HistoricoMedico {
    @OneToOne(mappedBy = "historico")
    private Paciente paciente;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private int id;

    @ElementCollection
    private List<String> informacoesRelevantes = new ArrayList<>();

    protected HistoricoMedico() {}

    public void adicionarInformacao(String info) {
        if (info == null || info.isBlank()) {
            throw new DadosInvalidosException(
                "A informação não pode ser vazia."
            );
        }

        informacoesRelevantes.add(info);
    }

    public int getId() {
        return id;
    }

    public List<String> getInformacoesRelevantes() {
        return informacoesRelevantes;
    }

    public void setInformacoesRelevantes(
            List<String> informacoesRelevantes) {
        this.informacoesRelevantes = informacoesRelevantes;
    }
    @JsonIgnore
    public Paciente getPaciente() {
        return paciente;
    }
    public void setPaciente(Paciente paciente) {
        this.paciente = paciente;
    }
}
