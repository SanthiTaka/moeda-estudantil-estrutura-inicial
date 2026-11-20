package br.edu.pucminas.moedaestudantil.controller;

import java.util.List;

import br.edu.pucminas.moedaestudantil.dto.response.InstituicaoResponse;
import br.edu.pucminas.moedaestudantil.model.service.InstituicaoService;

import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/instituicoes")
public class InstituicaoController {

    private final InstituicaoService service;

    public InstituicaoController(InstituicaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<InstituicaoResponse> listar() {
        return service.listar();
    }
}
