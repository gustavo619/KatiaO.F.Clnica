package com.clinicaestoque.service;

import com.clinicaestoque.dto.dashboard.*;
import com.clinicaestoque.entity.Lote;
import com.clinicaestoque.entity.Produto;
import com.clinicaestoque.entity.enums.TipoMovimentacao;
import com.clinicaestoque.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.TextStyle;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class DashboardService {

    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;
    private final MovimentacaoRepository movimentacaoRepository;
    private final PacienteRepository pacienteRepository;
    private final ConsultaRepository consultaRepository;
    private final ProdutoService produtoService;

    @Transactional(readOnly = true)
    public IndicadoresResponse obterIndicadores() {
        List<Produto> produtos = produtoRepository.findByAtivoTrueOrderByNomeAsc();
        List<Lote> lotes = loteRepository.findAllByOrderByDataValidadeAsc();
        LocalDate hoje = LocalDate.now();

        long estoqueBaixo = produtos.stream()
                .filter(p -> produtoService.quantidadeAtual(p) <= estoqueMinimoSeguro(p))
                .count();

        BigDecimal valorTotalEstoque = lotes.stream()
                .filter(l -> l.getDataValidade() != null && !l.getDataValidade().isBefore(hoje))
                .map(l -> precoCompraSeguro(l).multiply(BigDecimal.valueOf(quantidadeSegura(l))))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        YearMonth mesAtual = YearMonth.now();
        LocalDateTime inicioMes = mesAtual.atDay(1).atStartOfDay();
        LocalDateTime fimMes = mesAtual.atEndOfMonth().atTime(23, 59, 59);
        long entradasMes = movimentacaoRepository
                .findByTipoAndDataMovimentacaoBetween(TipoMovimentacao.ENTRADA, inicioMes, fimMes)
                .size();

        List<Lote> lotesComValidade = lotes.stream().filter(l -> l.getDataValidade() != null).toList();
        long vencidos = lotesComValidade.stream().filter(l -> quantidadeSegura(l) > 0 && l.getDataValidade().isBefore(hoje)).count();
        long vence30 = lotesComValidade.stream().filter(l -> quantidadeSegura(l) > 0 && !l.getDataValidade().isBefore(hoje) && l.getDataValidade().isBefore(hoje.plusDays(30))).count();
        long vence60 = lotesComValidade.stream().filter(l -> quantidadeSegura(l) > 0 && !l.getDataValidade().isBefore(hoje) && l.getDataValidade().isBefore(hoje.plusDays(60))).count();
        long vence90 = lotesComValidade.stream().filter(l -> quantidadeSegura(l) > 0 && !l.getDataValidade().isBefore(hoje) && l.getDataValidade().isBefore(hoje.plusDays(90))).count();

        long totalPacientes = pacienteRepository.count();
        long consultasHoje = consultaRepository.countByDataConsulta(hoje);
        long consultasMes = consultaRepository.findByDataConsultaBetween(mesAtual.atDay(1), mesAtual.atEndOfMonth()).size();

        return IndicadoresResponse.builder()
                .totalProdutos(produtos.size())
                .produtosEstoqueBaixo(estoqueBaixo)
                .entradasDoMes(entradasMes)
                .valorTotalEstoque(valorTotalEstoque)
                .produtosVencidos(vencidos)
                .produtosProximosDoVencimento(vence30)
                .produtosVencimento60Dias(vence60)
                .produtosVencimento90Dias(vence90)
                .totalPacientes(totalPacientes)
                .consultasHoje(consultasHoje)
                .consultasMes(consultasMes)
                .build();
    }

    @Transactional(readOnly = true)
    public List<FluxoDiaResponse> fluxoSemanal() {
        List<FluxoDiaResponse> resultado = new ArrayList<>();
        LocalDate hoje = LocalDate.now();

        for (int i = 6; i >= 0; i--) {
            LocalDate dia = hoje.minusDays(i);
            LocalDateTime inicio = dia.atStartOfDay();
            LocalDateTime fim = dia.atTime(23, 59, 59);

            List<com.clinicaestoque.entity.Movimentacao> movs = movimentacaoRepository.findByDataMovimentacaoBetween(inicio, fim);
            long entradas = movs.stream().filter(m -> m.getTipo() == TipoMovimentacao.ENTRADA).mapToLong(com.clinicaestoque.entity.Movimentacao::getQuantidade).sum();
            long saidas = movs.stream().filter(m -> m.getTipo() == TipoMovimentacao.SAIDA).mapToLong(com.clinicaestoque.entity.Movimentacao::getQuantidade).sum();

            resultado.add(FluxoDiaResponse.builder().data(dia).entradas(entradas).saidas(saidas).build());
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<FluxoMesResponse> fluxoMensal() {
        List<FluxoMesResponse> resultado = new ArrayList<>();
        YearMonth mesAtual = YearMonth.now();

        for (int i = 11; i >= 0; i--) {
            YearMonth mes = mesAtual.minusMonths(i);
            LocalDateTime inicio = mes.atDay(1).atStartOfDay();
            LocalDateTime fim = mes.atEndOfMonth().atTime(23, 59, 59);

            List<com.clinicaestoque.entity.Movimentacao> movs = movimentacaoRepository.findByDataMovimentacaoBetween(inicio, fim);
            long entradas = movs.stream().filter(m -> m.getTipo() == TipoMovimentacao.ENTRADA).mapToLong(com.clinicaestoque.entity.Movimentacao::getQuantidade).sum();
            long saidas = movs.stream().filter(m -> m.getTipo() == TipoMovimentacao.SAIDA).mapToLong(com.clinicaestoque.entity.Movimentacao::getQuantidade).sum();

            String label = mes.getMonth().getDisplayName(TextStyle.SHORT, new Locale("pt", "BR")) + "/" + mes.getYear();
            resultado.add(FluxoMesResponse.builder().mes(label).entradas(entradas).saidas(saidas).build());
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<ProdutoRankingResponse> produtosMaisVendidos(int limite) {
        return rankingVendas(limite, true);
    }

    @Transactional(readOnly = true)
    public List<ProdutoRankingResponse> produtosMenosVendidos(int limite) {
        return rankingVendas(limite, false);
    }

    private List<ProdutoRankingResponse> rankingVendas(int limite, boolean maisVendidos) {
        List<com.clinicaestoque.entity.Movimentacao> saidas = movimentacaoRepository
                .buscarComFiltros(null, TipoMovimentacao.SAIDA, null, null);

        Map<String, Long> porProduto = saidas.stream()
                .collect(Collectors.groupingBy(m -> m.getProduto().getNome(), Collectors.summingLong(com.clinicaestoque.entity.Movimentacao::getQuantidade)));

        Comparator<Map.Entry<String, Long>> comparador = Map.Entry.comparingByValue();
        if (maisVendidos) comparador = comparador.reversed();

        return porProduto.entrySet().stream()
                .sorted(comparador)
                .limit(limite)
                .map(e -> ProdutoRankingResponse.builder().produtoNome(e.getKey()).quantidadeVendida(e.getValue()).build())
                .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoriaResumoResponse> categorias() {
        List<Produto> produtos = produtoRepository.findByAtivoTrueOrderByNomeAsc();
        Map<com.clinicaestoque.entity.enums.Categoria, List<Produto>> porCategoria = produtos.stream()
                .collect(Collectors.groupingBy(Produto::getCategoria));

        List<CategoriaResumoResponse> resultado = new ArrayList<>();
        for (var entrada : porCategoria.entrySet()) {
            BigDecimal valorTotal = BigDecimal.ZERO;
            long quantidadeTotal = 0;
            for (Produto produto : entrada.getValue()) {
                int qtd = produtoService.quantidadeAtual(produto);
                quantidadeTotal += qtd;
                BigDecimal valorUnitario = produto.getValorUnitario() != null ? produto.getValorUnitario() : BigDecimal.ZERO;
                valorTotal = valorTotal.add(valorUnitario.multiply(BigDecimal.valueOf(qtd)));
            }
            resultado.add(CategoriaResumoResponse.builder()
                    .categoria(entrada.getKey())
                    .valorTotal(valorTotal)
                    .quantidadeTotal(quantidadeTotal)
                    .build());
        }
        return resultado;
    }

    @Transactional(readOnly = true)
    public List<VencimentoProximoResponse> proximosVencimento() {
        LocalDate hoje = LocalDate.now();
        List<Lote> lotes = loteRepository.findByDataValidadeBetween(hoje, hoje.plusDays(30));

        return lotes.stream()
                .filter(l -> quantidadeSegura(l) > 0 && l.getDataValidade() != null)
                .sorted(Comparator.comparing(Lote::getDataValidade))
                .map(l -> VencimentoProximoResponse.builder()
                        .produtoNome(l.getProduto().getNome())
                        .numeroLote(l.getNumeroLote())
                        .diasRestantes(java.time.temporal.ChronoUnit.DAYS.between(hoje, l.getDataValidade()))
                        .build())
                .toList();
    }

    /** Lotes com dados incompletos (importados manualmente, de versoes antigas etc.) nao podem derrubar o dashboard. */
    private int quantidadeSegura(Lote lote) {
        return lote.getQuantidadeAtual() != null ? lote.getQuantidadeAtual() : 0;
    }

    private BigDecimal precoCompraSeguro(Lote lote) {
        return lote.getPrecoCompra() != null ? lote.getPrecoCompra() : BigDecimal.ZERO;
    }

    private int estoqueMinimoSeguro(Produto produto) {
        return produto.getEstoqueMinimo() != null ? produto.getEstoqueMinimo() : 0;
    }
}
