package school.sptech.cursos.service;

import org.springframework.stereotype.Service;
import school.sptech.cursos.dto.dashboard.DashFaturamentoTotalResponse;
import school.sptech.cursos.dto.dashboard.DashLucroSemanaResponse;
import school.sptech.cursos.dto.dashboard.DashTicketMedioResponse;
import school.sptech.cursos.projection.dashboard.DashQtdComprasNumDeterminadoIntervaloProjection;
import school.sptech.cursos.projection.dashboard.DashTop5Projection;
import school.sptech.cursos.projection.dashboard.DashTotalFaturamentoNaSemanaProjection;
import school.sptech.cursos.repository.IDashFinanceira;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;

@Service
public class DashboardService {

    private final IDashFinanceira dashFinanceira;

    private final Clock relogio;

    public DashboardService(IDashFinanceira dashFinanceira, Clock relogio) {
        this.dashFinanceira = dashFinanceira;
        this.relogio = relogio;
    }

    public List<DashTop5Projection> top5() {
        return dashFinanceira.top5MaisVendidos();
    }

    public List<DashQtdComprasNumDeterminadoIntervaloProjection> qtdVendasNumDeterminadoIntervalo(LocalDate dataInicio, LocalDate dataFim) {
        return dashFinanceira.qtdCursoVendidosNumIntervaloDeTempo(dataInicio, dataFim);
    }

    public DashLucroSemanaResponse totalFaturamentoNaSemana() {
        List<DashTotalFaturamentoNaSemanaProjection> semana =
                dashFinanceira.qtdDeFaturamentoNaSemana(LocalDate.now(relogio));

        BigDecimal lucroSemanaPassada = BigDecimal.ZERO;
        BigDecimal lucroSemanaAtual = BigDecimal.ZERO;

        for (DashTotalFaturamentoNaSemanaProjection venda : semana) {
            if ("SemanaPassada".equals(venda.getPeriodo())) {
                lucroSemanaPassada = lucroSemanaPassada.add(lucro(venda));
            } else {
                lucroSemanaAtual = lucroSemanaAtual.add(lucro(venda));
            }
        }
        return new DashLucroSemanaResponse(lucroSemanaPassada, lucroSemanaAtual);
    }

    private static BigDecimal lucro(DashTotalFaturamentoNaSemanaProjection venda) {
        if (venda.getFaturamentoTotal() == null || venda.getPorcentagemLucro() == null) {
            return BigDecimal.ZERO;
        }
        return venda.getFaturamentoTotal()
                .multiply(BigDecimal.valueOf(venda.getPorcentagemLucro()))
                .divide(BigDecimal.valueOf(100));
    }

    public DashFaturamentoTotalResponse faturamentoTotal() {
        return new DashFaturamentoTotalResponse(dashFinanceira.faturamentoTotal());
    }

    public DashTicketMedioResponse ticketMedio(){
        return new DashTicketMedioResponse(dashFinanceira.ticketMedio());
    }
}
