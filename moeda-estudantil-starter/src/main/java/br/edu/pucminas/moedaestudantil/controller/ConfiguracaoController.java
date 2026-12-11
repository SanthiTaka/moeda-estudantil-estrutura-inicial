package br.edu.pucminas.moedaestudantil.controller;

import br.edu.pucminas.moedaestudantil.dto.request.ConfiguracaoRequest;
import br.edu.pucminas.moedaestudantil.dto.response.ConfiguracaoResponse;
import br.edu.pucminas.moedaestudantil.model.configuracao.ConfiguracaoService;

import jakarta.validation.Valid;

import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/configuracoes")
public class ConfiguracaoController {

    private final ConfiguracaoService service;

    public ConfiguracaoController(ConfiguracaoService service) {
        this.service = service;
    }

    /** Qualquer usuario autenticado consulta as regras vigentes. */
    @GetMapping
    public ConfiguracaoResponse consultar() {
        return service.consultar();
    }

    /** Somente o perfil ADMIN altera as configuracoes. */
    @PutMapping
    public ConfiguracaoResponse atualizar(
            Authentication authentication,
            @Valid @RequestBody ConfiguracaoRequest dados) {

        return service.atualizar(authentication.getName(), dados);
    }
}
