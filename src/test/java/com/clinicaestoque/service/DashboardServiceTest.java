package com.clinicaestoque.service;

import com.clinicaestoque.dto.dashboard.IndicadoresResponse;
import com.clinicaestoque.entity.Lote;
import com.clinicaestoque.entity.Produto;
import com.clinicaestoque.entity.enums.Categoria;
import com.clinicaestoque.entity.enums.StatusLote;
import com.clinicaestoque.entity.enums.UnidadeMedida;
import com.clinicaestoque.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class DashboardServiceTest {

    @Mock private ProdutoRepository produtoRepository;
    @Mock private LoteRepository loteRepository;
    @Mock private MovimentacaoRepository movimentacaoRepository;
    @Mock private PacienteRepository pacienteRepository;
    @Mock private ConsultaRepository consultaRepository;
    @Mock private ProdutoService produtoService;

    @InjectMocks
    private DashboardService dashboardService;

    @BeforeEach
    void configurarBancoVazio() {
        when(produtoRepository.findByAtivoTrueOrderByNomeAsc()).thenReturn(List.of());
        when(loteRepository.findAllByOrderByDataValidadeAsc()).thenReturn(List.of());
        when(movimentacaoRepository.findByTipoAndDataMovimentacaoBetween(any(), any(), any())).thenReturn(List.of());
        when(pacienteRepository.count()).thenReturn(0L);
        when(consultaRepository.countByDataConsulta(any())).thenReturn(0L);
        when(consultaRepository.findByDataConsultaBetween(any(), any())).thenReturn(List.of());
    }

    @Test
    void obterIndicadoresComBancoTotalmenteVazioNaoDeveQuebrar() {
        assertThatCode(() -> dashboardService.obterIndicadores()).doesNotThrowAnyException();

        IndicadoresResponse indicadores = dashboardService.obterIndicadores();
        assertThat(indicadores.totalProdutos()).isZero();
        assertThat(indicadores.produtosEstoqueBaixo()).isZero();
        assertThat(indicadores.valorTotalEstoque()).isEqualByComparingTo(BigDecimal.ZERO);
        assertThat(indicadores.totalPacientes()).isZero();
        assertThat(indicadores.consultasHoje()).isZero();
    }

    @Test
    void obterIndicadoresDeveContarProdutoComEstoqueAbaixoDoMinimo() {
        Produto produto = Produto.builder().id(1L).nome("Máscara Cirúrgica").categoria(Categoria.MATERIAL_DESCARTAVEL)
                .unidadeMedida(UnidadeMedida.CX).estoqueMinimo(20).valorUnitario(BigDecimal.TEN).ativo(true).build();
        when(produtoRepository.findByAtivoTrueOrderByNomeAsc()).thenReturn(List.of(produto));
        when(produtoService.quantidadeAtual(produto)).thenReturn(5); // abaixo do minimo de 20

        IndicadoresResponse indicadores = dashboardService.obterIndicadores();

        assertThat(indicadores.totalProdutos()).isEqualTo(1);
        assertThat(indicadores.produtosEstoqueBaixo()).isEqualTo(1);
    }

    @Test
    void obterIndicadoresNaoDeveQuebrarComLoteComCamposNulos() {
        Produto produto = Produto.builder().id(2L).nome("Algodão").estoqueMinimo(5).valorUnitario(BigDecimal.ONE).ativo(true).build();
        Lote loteComDadosIncompletos = Lote.builder()
                .id(1L).produto(produto).status(StatusLote.ATIVO)
                .quantidadeAtual(null) // regressao: ja quebrou o /dashboard com NullPointerException antes de ser corrigido
                .dataValidade(LocalDate.now().plusMonths(1))
                .precoCompra(null)
                .build();

        when(produtoRepository.findByAtivoTrueOrderByNomeAsc()).thenReturn(List.of(produto));
        when(loteRepository.findAllByOrderByDataValidadeAsc()).thenReturn(List.of(loteComDadosIncompletos));
        when(produtoService.quantidadeAtual(produto)).thenReturn(0);

        assertThatCode(() -> dashboardService.obterIndicadores()).doesNotThrowAnyException();
    }
}
