package school.sptech.cursos.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import school.sptech.cursos.dto.dashboard.DashFaturamentoTotalResponse;
import school.sptech.cursos.dto.dashboard.DashLucroSemanaResponse;
import school.sptech.cursos.dto.dashboard.DashTicketMedioResponse;
import school.sptech.cursos.projection.dashboard.DashQtdComprasNumDeterminadoIntervaloProjection;
import school.sptech.cursos.projection.dashboard.DashTop5Projection;
import school.sptech.cursos.service.DashboardService;
import org.springframework.security.access.prepost.PreAuthorize;

import java.time.LocalDate;
import java.util.List;

@CrossOrigin(origins = "*")
@RestController
@RequestMapping("/dash")
@PreAuthorize("hasRole('ADMIN')")
public class DashboardController {

    private final DashboardService dash;

    public DashboardController(DashboardService dash) {
        this.dash = dash;
    }

    @GetMapping("/top-5")
    public ResponseEntity<List<DashTop5Projection>> top5(){
        return ResponseEntity.status(200).body(dash.top5());
    }

    @GetMapping("/vendas/quantidade/{dataInicio}/{dataFim}")
    public ResponseEntity<List<DashQtdComprasNumDeterminadoIntervaloProjection>> qtdVendasNumDeterminadoIntervalo(
            @PathVariable LocalDate dataInicio, @PathVariable LocalDate dataFim
            ){
        return ResponseEntity.status(200).body(dash.qtdVendasNumDeterminadoIntervalo(dataInicio, dataFim));
    }

    @GetMapping("/total-lucro-semana")
    public ResponseEntity<DashLucroSemanaResponse> totalFaturamentoSemena(){
        return ResponseEntity.status(200).body(dash.totalFaturamentoNaSemana());
    }

    @GetMapping("/faturamento-total")
    public ResponseEntity<DashFaturamentoTotalResponse> faturamentoTotal(){
        return ResponseEntity.status(200).body(dash.faturamentoTotal());
    }

    @GetMapping("/ticket-medio")
    public ResponseEntity<DashTicketMedioResponse> ticketMedio(){
        return ResponseEntity.status(200).body(dash.ticketMedio());
    }

}
