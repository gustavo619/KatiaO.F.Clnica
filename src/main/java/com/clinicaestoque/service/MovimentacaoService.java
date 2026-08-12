package com.clinicaestoque.service;

import com.clinicaestoque.dto.movimentacao.EntradaRequest;
import com.clinicaestoque.dto.movimentacao.MovimentacaoResponse;
import com.clinicaestoque.dto.movimentacao.SaidaRequest;
import com.clinicaestoque.entity.*;
import com.clinicaestoque.entity.enums.StatusLote;
import com.clinicaestoque.entity.enums.TipoMovimentacao;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.*;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Slf4j
public class MovimentacaoService {

    private final MovimentacaoRepository movimentacaoRepository;
    private final LoteRepository loteRepository;
    private final ProdutoRepository produtoRepository;
    private final PacienteRepository pacienteRepository;
    private final ProdutoService produtoService;

    private Usuario usuarioLogado() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof Usuario usuario) {
            return usuario;
        }
        return null;
    }

    @Transactional
    public MovimentacaoResponse registrarEntrada(EntradaRequest dto) {
        Produto produto = produtoRepository.findById(dto.produtoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto nao encontrado."));
        produtoService.validarAtivo(produto);

        if (!dto.dataValidade().isAfter(LocalDate.now().minusDays(1))) {
            throw new NegocioException("Data de validade deve ser futura.");
        }

        Lote lote = Lote.builder()
                .produto(produto)
                .numeroLote(dto.numeroLote())
                .dataValidade(dto.dataValidade())
                .dataFabricacao(dto.dataFabricacao())
                .quantidadeInicial(dto.quantidade())
                .quantidadeAtual(dto.quantidade())
                .fabricante(dto.fabricante())
                .fornecedor(dto.fornecedor())
                .registroAnvisa(dto.registroAnvisa())
                .precoCompra(dto.valor())
                .status(StatusLote.ATIVO)
                .build();
        lote = loteRepository.save(lote);

        Movimentacao movimentacao = Movimentacao.builder()
                .lote(lote)
                .produto(produto)
                .usuario(usuarioLogado())
                .tipo(TipoMovimentacao.ENTRADA)
                .quantidade(dto.quantidade())
                .motivo(dto.motivo())
                .dataMovimentacao(LocalDateTime.now())
                .valorUnitario(dto.valor())
                .custoUnitario(dto.valor())
                .build();
        movimentacao = movimentacaoRepository.save(movimentacao);

        log.info("Entrada registrada: produto='{}' lote='{}' qtd={} usuario={}",
                produto.getNome(), dto.numeroLote(), dto.quantidade(),
                usuarioLogado() != null ? usuarioLogado().getEmail() : "desconhecido");

        return toResponse(movimentacao);
    }

    @Transactional
    public MovimentacaoResponse registrarSaida(SaidaRequest dto) {
        Produto produto = produtoRepository.findById(dto.produtoId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Produto nao encontrado."));
        produtoService.validarAtivo(produto);

        Paciente paciente = null;
        if (dto.pacienteId() != null) {
            paciente = pacienteRepository.findById(dto.pacienteId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException("Paciente nao encontrado."));
        }

        List<Movimentacao> geradas = consumirEstoqueFifo(produto, dto.quantidade(), paciente, dto.motivo());

        // Retorna a ultima movimentacao gerada como representativa da operacao
        // (o front usa apenas a mensagem de sucesso, nao o corpo da resposta).
        return toResponse(geradas.get(geradas.size() - 1));
    }

    /**
     * Consome a quantidade solicitada de um produto seguindo FIFO por
     * validade (lotes que vencem primeiro sao consumidos primeiro; lotes
     * ja vencidos nunca sao usados). Pode gerar mais de uma movimentacao de
     * SAIDA caso a quantidade precise ser retirada de varios lotes.
     * Usado tanto pelo endpoint de saida manual quanto pelo consumo de
     * materiais em consultas.
     */
    @Transactional
    public List<Movimentacao> consumirEstoqueFifo(Produto produto, int quantidadeSolicitada, Paciente paciente, String motivo) {
        List<Lote> lotesDisponiveis = loteRepository
                .findByProdutoAndQuantidadeAtualGreaterThanOrderByDataValidadeAsc(produto, 0)
                .stream()
                .filter(l -> !l.getDataValidade().isBefore(LocalDate.now()))
                .toList();

        int totalDisponivel = lotesDisponiveis.stream().mapToInt(Lote::getQuantidadeAtual).sum();
        if (totalDisponivel < quantidadeSolicitada) {
            throw new NegocioException("Estoque insuficiente para '" + produto.getNome() + "'. Disponivel: " + totalDisponivel + ".");
        }

        int restante = quantidadeSolicitada;
        List<Movimentacao> movimentacoesGeradas = new ArrayList<>();
        Usuario usuario = usuarioLogado();

        for (Lote lote : lotesDisponiveis) {
            if (restante <= 0) break;

            int consumirDoLote = Math.min(restante, lote.getQuantidadeAtual());
            lote.setQuantidadeAtual(lote.getQuantidadeAtual() - consumirDoLote);
            if (lote.getQuantidadeAtual() == 0) {
                lote.setStatus(StatusLote.ESGOTADO);
            }
            loteRepository.save(lote);

            Movimentacao movimentacao = Movimentacao.builder()
                    .lote(lote)
                    .produto(produto)
                    .usuario(usuario)
                    .paciente(paciente)
                    .tipo(TipoMovimentacao.SAIDA)
                    .quantidade(consumirDoLote)
                    .motivo(motivo)
                    .dataMovimentacao(LocalDateTime.now())
                    .valorUnitario(produto.getValorUnitario())
                    .custoUnitario(lote.getPrecoCompra())
                    .build();
            movimentacoesGeradas.add(movimentacaoRepository.save(movimentacao));

            restante -= consumirDoLote;
        }

        log.info("Saida registrada: produto='{}' qtd={} lotes_afetados={} motivo='{}'",
                produto.getNome(), quantidadeSolicitada, movimentacoesGeradas.size(), motivo);

        return movimentacoesGeradas;
    }

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listarHistorico(Long produtoId, TipoMovimentacao tipo, LocalDate dataInicio, LocalDate dataFim) {
        LocalDateTime inicio = dataInicio != null ? dataInicio.atStartOfDay() : null;
        LocalDateTime fim = dataFim != null ? dataFim.atTime(23, 59, 59) : null;

        return movimentacaoRepository.buscarComFiltros(produtoId, tipo, inicio, fim).stream()
                .map(this::toResponse)
                .toList();
    }

    private MovimentacaoResponse toResponse(Movimentacao m) {
        return MovimentacaoResponse.builder()
                .id(m.getId())
                .tipo(m.getTipo())
                .produtoNome(m.getProduto().getNome())
                .quantidade(m.getQuantidade())
                .usuarioNome(m.getUsuario() != null ? m.getUsuario().getNome() : null)
                .pacienteNome(m.getPaciente() != null ? m.getPaciente().getNome() : null)
                .valor(m.getValorUnitario() != null ? m.getValorUnitario().multiply(java.math.BigDecimal.valueOf(m.getQuantidade())) : null)
                .motivo(m.getMotivo())
                .dataMovimentacao(m.getDataMovimentacao())
                .build();
    }
}
