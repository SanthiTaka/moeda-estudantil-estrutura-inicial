package br.edu.pucminas.moedaestudantil.model.repository;

import java.time.LocalDateTime;
import java.util.List;

import br.edu.pucminas.moedaestudantil.model.entity.Resgate;
import br.edu.pucminas.moedaestudantil.model.enums.StatusResgate;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ResgateRepository
        extends JpaRepository<Resgate, Long> {

    boolean existsByVantagem_Id(Long vantagemId);

    boolean existsByAluno_Id(Long alunoId);

    List<Resgate> findByAluno_IdOrderByDataDescIdDesc(
        Long alunoId
    );

    List<Resgate> findByVantagem_Empresa_IdOrderByDataDescIdDesc(
        Long empresaId
    );

    /** Cupons cujo prazo terminou e ainda nao foram expirados. */
    List<Resgate> findByStatusAndDataExpiracaoBefore(
        StatusResgate status,
        LocalDateTime limite
    );
}
