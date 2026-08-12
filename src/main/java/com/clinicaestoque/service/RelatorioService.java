package com.clinicaestoque.service;

import com.clinicaestoque.dto.relatorio.DestaqueDTO;
import com.clinicaestoque.dto.relatorio.ItemRelatorioDTO;
import com.clinicaestoque.dto.relatorio.RelatorioResponse;
import com.clinicaestoque.entity.Movimentacao;
import com.clinicaestoque.entity.enums.PeriodoRelatorio;
import com.clinicaestoque.entity.enums.TipoMovimentacao;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.repository.MovimentacaoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RelatorioService {

    private final MovimentacaoRepository movimentacaoRepository;

    public record Periodo(LocalDate inicio, LocalDate fim) {}

    public Periodo resolverPeriodo(String periodoStr, LocalDate dataInicio, LocalDate dataFim) {
        PeriodoRelatorio periodo;
        try {
            periodo = periodoStr == null ? PeriodoRelatorio.HOJE : PeriodoRelatorio.valueOf(periodoStr);
        } catch (IllegalArgumentException ex) {
            throw new NegocioException("Periodo invalido.");
        }

        LocalDate hoje = LocalDate.now();
        return switch (periodo) {
            case HOJE -> new Periodo(hoje, hoje);
            case SETE_DIAS -> new Periodo(hoje.minusDays(6), hoje);
            case TRINTA_DIAS -> new Periodo(hoje.minusDays(29), hoje);
            case NOVENTA_DIAS -> new Periodo(hoje.minusDays(89), hoje);
            case PERSONALIZADO -> {
                if (dataInicio == null || dataFim == null) {
                    throw new NegocioException("Informe dataInicio e dataFim para periodo personalizado.");
                }
                if (dataInicio.isAfter(dataFim)) {
                    throw new NegocioException("Data inicial nao pode ser depois da data final.");
                }
                yield new Periodo(dataInicio, dataFim);
            }
        };
    }

    @Transactional(readOnly = true)
    public RelatorioResponse gerar(String periodoStr, LocalDate dataInicio, LocalDate dataFim) {
        Periodo periodo = resolverPeriodo(periodoStr, dataInicio, dataFim);
        LocalDateTime inicio = periodo.inicio().atStartOfDay();
        LocalDateTime fim = periodo.fim().atTime(23, 59, 59);

        List<Movimentacao> entradas = movimentacaoRepository.findByTipoAndDataMovimentacaoBetween(TipoMovimentacao.ENTRADA, inicio, fim);
        List<Movimentacao> saidas = movimentacaoRepository.findByTipoAndDataMovimentacaoBetween(TipoMovimentacao.SAIDA, inicio, fim);

        long qtdEntradas = entradas.stream().mapToLong(Movimentacao::getQuantidade).sum();
        long qtdSaidas = saidas.stream().mapToLong(Movimentacao::getQuantidade).sum();

        BigDecimal valorInvestido = entradas.stream()
                .map(m -> nz(m.getValorUnitario()).multiply(BigDecimal.valueOf(m.getQuantidade())))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<String, List<Movimentacao>> saidasPorProduto = saidas.stream()
                .collect(Collectors.groupingBy(m -> m.getProduto().getNome()));

        List<ItemRelatorioDTO> itens = new ArrayList<>();
        BigDecimal valorFaturadoTotal = BigDecimal.ZERO;
        BigDecimal lucroTotal = BigDecimal.ZERO;

        for (var entrada : saidasPorProduto.entrySet()) {
            long quantidade = entrada.getValue().stream().mapToLong(Movimentacao::getQuantidade).sum();
            BigDecimal faturado = entrada.getValue().stream()
                    .map(m -> nz(m.getValorUnitario()).multiply(BigDecimal.valueOf(m.getQuantidade())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal custo = entrada.getValue().stream()
                    .map(m -> nz(m.getCustoUnitario()).multiply(BigDecimal.valueOf(m.getQuantidade())))
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal lucro = faturado.subtract(custo);
            BigDecimal margem = faturado.compareTo(BigDecimal.ZERO) > 0
                    ? lucro.divide(faturado, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO;

            valorFaturadoTotal = valorFaturadoTotal.add(faturado);
            lucroTotal = lucroTotal.add(lucro);

            itens.add(ItemRelatorioDTO.builder()
                    .produtoNome(entrada.getKey())
                    .quantidadeVendida(quantidade)
                    .valorFaturado(faturado)
                    .custoTotal(custo)
                    .lucro(lucro)
                    .margemPercentual(margem)
                    .build());
        }

        itens.sort(Comparator.comparing(ItemRelatorioDTO::quantidadeVendida).reversed());

        DestaqueDTO maisVendido = itens.stream().max(Comparator.comparingLong(ItemRelatorioDTO::quantidadeVendida))
                .map(i -> DestaqueDTO.builder().produtoNome(i.produtoNome()).quantidade(i.quantidadeVendida()).build()).orElse(null);
        DestaqueDTO menosVendido = itens.stream().min(Comparator.comparingLong(ItemRelatorioDTO::quantidadeVendida))
                .map(i -> DestaqueDTO.builder().produtoNome(i.produtoNome()).quantidade(i.quantidadeVendida()).build()).orElse(null);
        DestaqueDTO maiorLucro = itens.stream().max(Comparator.comparing(ItemRelatorioDTO::lucro))
                .map(i -> DestaqueDTO.builder().produtoNome(i.produtoNome()).valor(i.lucro()).build()).orElse(null);
        DestaqueDTO menorMargem = itens.stream().min(Comparator.comparing(ItemRelatorioDTO::margemPercentual))
                .map(i -> DestaqueDTO.builder().produtoNome(i.produtoNome()).valor(i.margemPercentual()).detalhe("margem").build()).orElse(null);
        DestaqueDTO prejuizo = itens.stream().filter(i -> i.lucro().compareTo(BigDecimal.ZERO) < 0)
                .min(Comparator.comparing(ItemRelatorioDTO::lucro))
                .map(i -> DestaqueDTO.builder().produtoNome(i.produtoNome()).valor(i.lucro()).build()).orElse(null);

        return RelatorioResponse.builder()
                .periodoInicio(periodo.inicio())
                .periodoFim(periodo.fim())
                .entradasPeriodo(qtdEntradas)
                .saidasPeriodo(qtdSaidas)
                .valorInvestido(valorInvestido)
                .valorFaturado(valorFaturadoTotal)
                .lucroEstimado(lucroTotal)
                .produtoMaisVendido(maisVendido)
                .produtoMenosVendido(menosVendido)
                .produtoMaiorLucro(maiorLucro)
                .produtoMenorMargem(menorMargem)
                .produtoParado(null)
                .produtoPrejuizo(prejuizo)
                .itens(itens)
                .build();
    }

    private BigDecimal nz(BigDecimal valor) {
        return valor != null ? valor : BigDecimal.ZERO;
    }
}
