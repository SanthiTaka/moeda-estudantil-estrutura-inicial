package br.edu.pucminas.moedaestudantil.model.repository;

import br.edu.pucminas.moedaestudantil.model.entity.ParametroConfiguracao;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParametroConfiguracaoRepository
        extends JpaRepository<ParametroConfiguracao, String> {
}
