package br.edu.pucminas.moedaestudantil.model.service;

import java.util.List;

import br.edu.pucminas.moedaestudantil.dto.response.InstituicaoResponse;
import br.edu.pucminas.moedaestudantil.model.repository.InstituicaoRepository;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class InstituicaoService {

    private final InstituicaoRepository repository;

    public InstituicaoService(InstituicaoRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<InstituicaoResponse> listar() {
        return repository.findAll(Sort.by("nome"))
                .stream()
                .map(i -> new InstituicaoResponse(
                        i.getId(),
                        i.getNome()
                ))
                .toList();
    }
}
