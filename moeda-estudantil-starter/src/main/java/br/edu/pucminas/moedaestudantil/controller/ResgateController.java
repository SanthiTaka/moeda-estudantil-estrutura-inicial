package br.edu.pucminas.moedaestudantil.controller;

import java.net.URI;
import java.util.List;

import br.edu.pucminas.moedaestudantil.dto.request.CancelarResgateRequest;
import br.edu.pucminas.moedaestudantil.dto.request.ResgateRequest;
import br.edu.pucminas.moedaestudantil.dto.response.ResgateResponse;
import br.edu.pucminas.moedaestudantil.model.service.ResgateService;

import jakarta.validation.Valid;

import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/resgates")
public class ResgateController {

    private final ResgateService service;

    public ResgateController(ResgateService service) {
        this.service = service;
    }

    @PostMapping
    public ResponseEntity<ResgateResponse> resgatar(
            Authentication authentication,
            @Valid @RequestBody ResgateRequest dados) {

        ResgateResponse resgate = service.resgatar(
            authentication.getName(),
            dados
        );

        return ResponseEntity
            .created(URI.create(
                "/api/resgates/" + resgate.id()
            ))
            .body(resgate);
    }

    @GetMapping("/me")
    public List<ResgateResponse> meusResgates(
            Authentication authentication) {

        return service.meusResgates(
            authentication.getName()
        );
    }

    @GetMapping("/empresa")
    public List<ResgateResponse> resgatesDaEmpresa(
            Authentication authentication) {

        return service.resgatesDaEmpresa(
            authentication.getName()
        );
    }

    /** Release 03: empresa confirma a utilizacao do cupom. */
    @PostMapping("/{id}/confirmar")
    public ResgateResponse confirmar(
            Authentication authentication,
            @PathVariable Long id) {

        return service.confirmar(authentication.getName(), id);
    }

    /** Release 03: aluno ou empresa cancelam o resgate (com estorno). */
    @PostMapping("/{id}/cancelar")
    public ResgateResponse cancelar(
            Authentication authentication,
            @PathVariable Long id,
            @Valid @RequestBody(required = false) CancelarResgateRequest dados) {

        return service.cancelar(
            authentication.getName(),
            id,
            dados == null ? null : dados.motivo()
        );
    }
}
