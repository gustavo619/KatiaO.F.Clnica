package com.clinicaestoque.service;

import com.clinicaestoque.dto.produto.ProdutoRequest;
import com.clinicaestoque.dto.produto.ProdutoResponse;
import com.clinicaestoque.entity.Lote;
import com.clinicaestoque.entity.Produto;
import com.clinicaestoque.entity.enums.StatusLote;
import com.clinicaestoque.entity.enums.StatusProduto;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.LoteRepository;
import com.clinicaestoque.repository.ProdutoRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProdutoService {

    private final ProdutoRepository produtoRepository;
    private final LoteRepository loteRepository;

    @Transactional(readOnly = true)
    public List<ProdutoResponse> listar() {
        return produtoRepository.findAllByOrderByNomeAsc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProdutoResponse buscarPorId(Long id) {
        return toResponse(buscarEntidade(id));
    }

    @Transactional
    public ProdutoResponse criar(ProdutoRequest dto) {
        if (produtoRepository.existsByNomeIgnoreCase(dto.nome().trim())) {
            throw new NegocioException("Ja existe um produto cadastrado com esse nome.");
        }

        Produto produto = Produto.builder()
                .nome(dto.nome())
                .categoria(dto.categoria())
                .unidadeMedida(dto.unidadeMedida())
                .estoqueMinimo(dto.estoqueMinimo())
                .valorUnitario(dto.valorUnitario())
                .ativo(true)
                .build();
        produto = produtoRepository.save(produto);
        return toResponse(produto);
    }

    @Transactional
    public ProdutoResponse atualizar(Long id, ProdutoRequest dto) {
        Produto produto = buscarEntidade(id);

        if (produtoRepository.existsByNomeIgnoreCaseAndIdNot(dto.nome().trim(), id)) {
            throw new NegocioException("Ja existe outro produto cadastrado com esse nome.");
        }

        produto.setNome(dto.nome());
        produto.setCategoria(dto.categoria());
        produto.setUnidadeMedida(dto.unidadeMedida());
        produto.setEstoqueMinimo(dto.estoqueMinimo());
        produto.setValorUnitario(dto.valorUnitario());
        return toResponse(produtoRepository.save(produto));
    }

    @Transactional
    public void excluir(Long id) {
        Produto produto = buscarEntidade(id);
        // Exclusao logica: preserva o historico de movimentacoes/lotes ja existentes.
        produto.setAtivo(false);
        produtoRepository.save(produto);
    }

    protected Produto buscarEntidade(Long id) {
        return produtoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto nao encontrado."));
    }

    public int quantidadeAtual(Produto produto) {
        return loteRepository.findByProduto(produto).stream()
                .filter(l -> l.getStatus() != StatusLote.VENCIDO)
                .mapToInt(this::quantidadeSegura)
                .sum();
    }

    /** Lotes antigos/importados manualmente podem ter quantidade_atual nula no banco; trata como 0 em vez de quebrar. */
    private int quantidadeSegura(Lote lote) {
        return lote.getQuantidadeAtual() != null ? lote.getQuantidadeAtual() : 0;
    }

    public StatusProduto calcularStatus(Produto produto, int quantidadeAtual) {
        List<Lote> lotes = loteRepository.findByProduto(produto);
        LocalDate hoje = LocalDate.now();

        boolean temVencido = lotes.stream()
                .filter(l -> l.getDataValidade() != null)
                .anyMatch(l -> quantidadeSegura(l) > 0 && l.getDataValidade().isBefore(hoje));
        if (temVencido) return StatusProduto.VENCIDO;

        boolean temProximoValidade = lotes.stream()
                .filter(l -> l.getDataValidade() != null)
                .anyMatch(l -> quantidadeSegura(l) > 0
                        && !l.getDataValidade().isBefore(hoje)
                        && l.getDataValidade().isBefore(hoje.plusDays(30)));
        if (temProximoValidade) return StatusProduto.PROXIMO_VALIDADE;

        if (quantidadeAtual <= (produto.getEstoqueMinimo() != null ? produto.getEstoqueMinimo() : 0)) return StatusProduto.ESTOQUE_BAIXO;

        return StatusProduto.NORMAL;
    }

    private ProdutoResponse toResponse(Produto produto) {
        int quantidade = quantidadeAtual(produto);
        return ProdutoResponse.builder()
                .id(produto.getId())
                .nome(produto.getNome())
                .categoria(produto.getCategoria())
                .unidadeMedida(produto.getUnidadeMedida())
                .estoqueMinimo(produto.getEstoqueMinimo())
                .valorUnitario(produto.getValorUnitario())
                .quantidadeAtual(quantidade)
                .status(calcularStatus(produto, quantidade))
                .ativo(produto.getAtivo())
                .build();
    }

    void validarAtivo(Produto produto) {
        if (!Boolean.TRUE.equals(produto.getAtivo())) {
            throw new NegocioException("Produto inativo nao pode receber movimentacoes.");
        }
    }
}
