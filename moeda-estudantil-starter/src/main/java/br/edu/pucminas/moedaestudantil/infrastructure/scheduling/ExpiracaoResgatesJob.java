package br.edu.pucminas.moedaestudantil.infrastructure.scheduling;

import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import br.edu.pucminas.moedaestudantil.model.service.ResgateService;

/**
 * Dispara a transicao Aguardando utilizacao -> Expirado para os cupons cujo
 * prazo terminou. O agendamento ja esta habilitado em CreditoSemestralJob.
 */
@Component
public class ExpiracaoResgatesJob {

    private final ResgateService resgates;

    public ExpiracaoResgatesJob(ResgateService resgates) {
        this.resgates = resgates;
    }

    @EventListener(ApplicationReadyEvent.class)
    public void aoIniciar() {
        resgates.expirarVencidos();
    }

    // A cada 10 minutos
    @Scheduled(cron = "0 */10 * * * *", zone = "America/Sao_Paulo")
    public void executar() {
        resgates.expirarVencidos();
    }
}
