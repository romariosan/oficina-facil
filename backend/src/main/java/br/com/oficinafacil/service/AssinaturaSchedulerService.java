package br.com.oficinafacil.service;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

@Service
public class AssinaturaSchedulerService {

    private final PlanoLimiteService planoLimiteService;

    public AssinaturaSchedulerService(PlanoLimiteService planoLimiteService) {
        this.planoLimiteService = planoLimiteService;
    }

    @Scheduled(cron = "0 0 3 * * *", zone = "America/Sao_Paulo")
    public void rebaixarAposCarencia() {
        planoLimiteService.rebaixarExpiradas();
    }
}
