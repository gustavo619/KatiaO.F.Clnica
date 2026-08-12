package com.clinicaestoque.service;

import com.clinicaestoque.dto.lote.LoteResponse;
import com.clinicaestoque.entity.Lote;
import com.clinicaestoque.entity.enums.StatusLote;
import com.clinicaestoque.repository.LoteRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

@Service
@RequiredArgsConstructor
public class LoteService {

    private final LoteRepository loteRepository;

    @Transactional
    public List<LoteResponse> listar() {
        List<Lote> lotes = loteRepository.findAllByOrderByDataValidadeAsc();
        atualizarStatusVencidos(lotes);
        return lotes.stream().map(this::toResponse).toList();
    }

    private void atualizarStatusVencidos(List<Lote> lotes) {
        LocalDate hoje = LocalDate.now();
        for (Lote lote : lotes) {
            if (lote.getDataValidade() != null && lote.getDataValidade().isBefore(hoje) && lote.getStatus() != StatusLote.VENCIDO) {
                lote.setStatus(StatusLote.VENCIDO);
                loteRepository.save(lote);
            }
        }
    }

    private LoteResponse toResponse(Lote lote) {
        return LoteResponse.builder()
                .id(lote.getId())
                .produtoNome(lote.getProduto().getNome())
                .numeroLote(lote.getNumeroLote())
                .fabricante(lote.getFabricante())
                .fornecedor(lote.getFornecedor())
                .registroAnvisa(lote.getRegistroAnvisa())
                .quantidadeAtual(lote.getQuantidadeAtual())
                .dataFabricacao(lote.getDataFabricacao())
                .dataValidade(lote.getDataValidade())
                .precoCompra(lote.getPrecoCompra())
                .status(lote.getStatus())
                .build();
    }
}
