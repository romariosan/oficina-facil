package br.com.oficinafacil.web;

import br.com.oficinafacil.common.CurrentOficina;
import br.com.oficinafacil.service.DashboardService;
import br.com.oficinafacil.web.dto.OsDtos;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping
    public OsDtos.DashboardResponse dashboard() {
        return dashboardService.montar(CurrentOficina.id());
    }
}