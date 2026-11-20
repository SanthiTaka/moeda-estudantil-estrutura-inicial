package br.edu.pucminas.moedaestudantil.controller;

import java.net.URI;
import java.util.List;

import br.edu.pucminas.moedaestudantil.dto.request.EmpresaParceiraRequest;
import br.edu.pucminas.moedaestudantil.dto.response.EmpresaParceiraResponse;
import br.edu.pucminas.moedaestudantil.model.service.EmpresaParceiraService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/empresas")
public class EmpresaParceiraController {

    private final EmpresaParceiraService service;

    public EmpresaParceiraController(
            EmpresaParceiraService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<EmpresaParceiraResponse> criar(
            @Valid @RequestBody EmpresaParceiraRequest dados) {

        EmpresaParceiraResponse criado = service.criar(dados);

        return ResponseEntity
                .created(URI.create("/api/empresas/" + criado.id()))
                .body(criado);
    }

    @GetMapping
    public List<EmpresaParceiraResponse> listar(
            Authentication auth) {

        return service.listarPorLogin(auth.getName());
    }

    @GetMapping("/{id}")
    public EmpresaParceiraResponse buscar(
            @PathVariable Long id,
            Authentication auth) {

        return service.buscarDoUsuario(id, auth.getName());
    }

    @PutMapping("/{id}")
    public EmpresaParceiraResponse atualizar(
            @PathVariable Long id,
            @Valid @RequestBody EmpresaParceiraRequest dados,
            Authentication auth) {

        return service.atualizarDoUsuario(id, dados, auth.getName());
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(
            @PathVariable Long id,
            Authentication auth) {

        service.excluirDoUsuario(id, auth.getName());

        return ResponseEntity.noContent().build();
    }
}
