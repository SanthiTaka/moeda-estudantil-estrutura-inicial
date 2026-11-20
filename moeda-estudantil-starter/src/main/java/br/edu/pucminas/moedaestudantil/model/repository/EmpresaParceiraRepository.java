package br.edu.pucminas.moedaestudantil.model.repository;

import java.util.Optional;

import br.edu.pucminas.moedaestudantil.model.entity.EmpresaParceira;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EmpresaParceiraRepository
        extends JpaRepository<EmpresaParceira, Long> {

    Optional<EmpresaParceira> findByLoginIgnoreCase(String login);
    boolean existsByCnpj(String cnpj);
}
