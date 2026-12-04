
package grupo4.backend.services;

import grupo4.backend.exceptions.DadosInvalidosException;
import grupo4.backend.exceptions.RecursoNaoEncontradoException;
import grupo4.backend.exceptions.RegraDeNegocioException;

import grupo4.backend.models.HistoricoMedico;
import grupo4.backend.models.Paciente;
import grupo4.backend.repositories.PacienteRepository;

import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.List;
import java.util.Objects;

@Service
public class PacienteService {

    private final PacienteRepository pacienteRepository;

    public PacienteService(PacienteRepository pacienteRepository) {
        this.pacienteRepository = pacienteRepository;
    }

    public List<Paciente> listarTodos() {
        return pacienteRepository.findAll();
    }

    public Paciente buscarPorId(Integer id) {
        return pacienteRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente não encontrado"));
    }

    public Paciente cadastrar(Paciente paciente) {
        validar(paciente);

        if (pacienteRepository.existsByCpf(paciente.getCpf())) {
            throw new RegraDeNegocioException(
                "Já existe um paciente cadastrado com este CPF."
            );
        }

        return pacienteRepository.save(paciente);
    }

    public Paciente atualizar(Integer id, Paciente dadosAtualizados) {
        validar(dadosAtualizados);

        Paciente paciente = buscarPorId(id);

        boolean cpfAlterado =
            !Objects.equals(paciente.getCpf(), dadosAtualizados.getCpf());

        if (cpfAlterado
                && pacienteRepository.existsByCpf(dadosAtualizados.getCpf())) {
            throw new RegraDeNegocioException(
                "Já existe um paciente cadastrado com este CPF."
            );
        }

        paciente.setNome(dadosAtualizados.getNome());
        paciente.setTelefone(dadosAtualizados.getTelefone());
        paciente.setEmail(dadosAtualizados.getEmail());
        paciente.setCpf(dadosAtualizados.getCpf());
        paciente.setDataNascimento(dadosAtualizados.getDataNascimento());
        paciente.setEndereco(dadosAtualizados.getEndereco());

        return pacienteRepository.save(paciente);
    }

    public void excluir(Integer id) {
        Paciente paciente = buscarPorId(id);

        HistoricoMedico historico = paciente.getHistorico();

        if (historico != null) {
            historico.setPaciente(null);
        }

        pacienteRepository.delete(paciente);
    }

    private void validar(Paciente paciente) {
        if (paciente == null) {
            throw new DadosInvalidosException(
                "Os dados do paciente não foram informados."
            );
        }

        if (paciente.getNome() == null || paciente.getNome().isBlank()) {
            throw new DadosInvalidosException("Informe o nome do paciente.");
        }

        if (paciente.getCpf() == null || paciente.getCpf().isBlank()) {
            throw new DadosInvalidosException("Informe o CPF do paciente.");
        }

        if (paciente.getDataNascimento() == null) {
            throw new DadosInvalidosException(
                "Informe a data de nascimento do paciente."
            );
        }

        if (paciente.getDataNascimento().isAfter(LocalDate.now())) {
            throw new DadosInvalidosException(
                "A data de nascimento não pode ser futura."
            );
        }
    }
}
