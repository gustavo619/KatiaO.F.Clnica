package com.clinicaestoque.service;

import com.clinicaestoque.dto.produto.ProdutoRequest;
import com.clinicaestoque.dto.produto.ProdutoResponse;
import com.clinicaestoque.entity.Lote;
import com.clinicaestoque.entity.Produto;
import com.clinicaestoque.entity.enums.Categoria;
import com.clinicaestoque.entity.enums.StatusLote;
import com.clinicaestoque.entity.enums.StatusProduto;
import com.clinicaestoque.entity.enums.UnidadeMedida;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.LoteRepository;
import com.clinicaestoque.repository.ProdutoRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProdutoServiceTest {

    @Mock private ProdutoRepository produtoRepository;
    @Mock private LoteRepository loteRepository;

    @InjectMocks
    private ProdutoService produtoService;

    private Produto produto;

    @BeforeEach
    void configurar() {
        produto = Produto.builder()
                .id(1L)
                .nome("Luva de Procedimento M")
                .categoria(Categoria.MATERIAL_DESCARTAVEL)
                .unidadeMedida(UnidadeMedida.CX)
                .estoqueMinimo(10)
                .valorUnitario(new BigDecimal("35.00"))
                .ativo(true)
                .build();
    }

    @Test
    void criarComNomeJaExistenteDeveLancarNegocioException() {
        when(produtoRepository.existsByNomeIgnoreCase("Luva de Procedimento M")).thenReturn(true);

        ProdutoRequest dto = new ProdutoRequest("Luva de Procedimento M", Categoria.MATERIAL_DESCARTAVEL, UnidadeMedida.CX, 10, new BigDecimal("35.00"));

        assertThatThrownBy(() -> produtoService.criar(dto)).isInstanceOf(NegocioException.class);
    }

    @Test
    void criarComNomeUnicoDeveSalvarComSucesso() {
        when(produtoRepository.existsByNomeIgnoreCase("Luva de Procedimento M")).thenReturn(false);
        when(produtoRepository.save(any(Produto.class))).thenReturn(produto);
        when(loteRepository.findByProduto(any(Produto.class))).thenReturn(List.of());

        ProdutoRequest dto = new ProdutoRequest("Luva de Procedimento M", Categoria.MATERIAL_DESCARTAVEL, UnidadeMedida.CX, 10, new BigDecimal("35.00"));
        ProdutoResponse resposta = produtoService.criar(dto);

        assertThat(resposta.nome()).isEqualTo("Luva de Procedimento M");
        assertThat(resposta.ativo()).isTrue();
    }

    @Test
    void buscarPorIdInexistenteDeveLancarRecursoNaoEncontrado() {
        when(produtoRepository.findById(999L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> produtoService.buscarPorId(999L)).isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void quantidadeAtualDeveSomarLotesNaoVencidosEIgnorarVencidos() {
        Lote loteAtivo = Lote.builder().status(StatusLote.ATIVO).quantidadeAtual(50).dataValidade(LocalDate.now().plusMonths(6)).build();
        Lote loteVencido = Lote.builder().status(StatusLote.VENCIDO).quantidadeAtual(20).dataValidade(LocalDate.now().minusDays(5)).build();
        when(loteRepository.findByProduto(produto)).thenReturn(List.of(loteAtivo, loteVencido));

        assertThat(produtoService.quantidadeAtual(produto)).isEqualTo(50);
    }

    /**
     * Regressao do bug real ja corrigido: lotes legados/importados manualmente
     * podem ter quantidade_atual NULL no banco. Antes disso quebrava com
     * NullPointerException (virava 500 no /produtos e no /dashboard).
     */
    @Test
    void quantidadeAtualNaoDeveQuebrarComLoteDeQuantidadeNula() {
        Lote loteComQuantidadeNula = Lote.builder().status(StatusLote.ATIVO).quantidadeAtual(null).dataValidade(LocalDate.now().plusMonths(3)).build();
        when(loteRepository.findByProduto(produto)).thenReturn(List.of(loteComQuantidadeNula));

        assertThat(produtoService.quantidadeAtual(produto)).isEqualTo(0);
    }

    @Test
    void calcularStatusDeveRetornarEstoqueBaixoQuandoAbaixoDoMinimo() {
        when(loteRepository.findByProduto(produto)).thenReturn(List.of());
        StatusProduto status = produtoService.calcularStatus(produto, 2); // minimo do produto é 10

        assertThat(status).isEqualTo(StatusProduto.ESTOQUE_BAIXO);
    }

    @Test
    void calcularStatusDeveRetornarVencidoQuandoExisteLoteVencidoComEstoque() {
        Lote loteVencido = Lote.builder().status(StatusLote.VENCIDO).quantidadeAtual(5).dataValidade(LocalDate.now().minusDays(1)).build();
        when(loteRepository.findByProduto(produto)).thenReturn(List.of(loteVencido));

        StatusProduto status = produtoService.calcularStatus(produto, 20);

        assertThat(status).isEqualTo(StatusProduto.VENCIDO);
    }

    @Test
    void calcularStatusNaoDeveQuebrarComLoteSemDataDeValidade() {
        Lote loteSemData = Lote.builder().status(StatusLote.ATIVO).quantidadeAtual(10).dataValidade(null).build();
        when(loteRepository.findByProduto(produto)).thenReturn(List.of(loteSemData));

        StatusProduto status = produtoService.calcularStatus(produto, 20);

        assertThat(status).isEqualTo(StatusProduto.NORMAL);
    }
}
