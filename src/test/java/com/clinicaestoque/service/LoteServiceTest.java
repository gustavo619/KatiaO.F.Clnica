package com.clinicaestoque.service;

import com.clinicaestoque.dto.lote.LoteResponse;
import com.clinicaestoque.entity.Lote;
import com.clinicaestoque.entity.Produto;
import com.clinicaestoque.entity.enums.StatusLote;
import com.clinicaestoque.repository.LoteRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LoteServiceTest {

    @Mock private LoteRepository loteRepository;

    @Test
    void listarDeveMarcarComoVencidoLoteComDataDeValidadePassadaAindaAtivo() {
        LoteService loteService = new LoteService(loteRepository);

        Produto produto = Produto.builder().id(1L).nome("Seringa 5ml").build();
        Lote loteVencendo = Lote.builder()
                .id(10L)
                .produto(produto)
                .numeroLote("L001")
                .status(StatusLote.ATIVO) // ainda marcado como ativo no banco, mas a validade ja passou
                .dataValidade(LocalDate.now().minusDays(3))
                .quantidadeAtual(15)
                .precoCompra(BigDecimal.TEN)
                .build();

        when(loteRepository.findAllByOrderByDataValidadeAsc()).thenReturn(List.of(loteVencendo));

        List<LoteResponse> resultado = loteService.listar();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).status()).isEqualTo(StatusLote.VENCIDO);
        assertThat(loteVencendo.getStatus()).isEqualTo(StatusLote.VENCIDO); // efeito colateral esperado: o objeto foi atualizado
        verify(loteRepository).save(loteVencendo); // e persistido de volta
    }

    @Test
    void listarNaoDeveAlterarLoteAindaDentroDaValidade() {
        LoteService loteService = new LoteService(loteRepository);

        Produto produto = Produto.builder().id(1L).nome("Álcool 70%").build();
        Lote loteValido = Lote.builder()
                .id(11L)
                .produto(produto)
                .numeroLote("L002")
                .status(StatusLote.ATIVO)
                .dataValidade(LocalDate.now().plusMonths(2))
                .quantidadeAtual(30)
                .precoCompra(BigDecimal.ONE)
                .build();

        when(loteRepository.findAllByOrderByDataValidadeAsc()).thenReturn(List.of(loteValido));

        List<LoteResponse> resultado = loteService.listar();

        assertThat(resultado.get(0).status()).isEqualTo(StatusLote.ATIVO);
        verify(loteRepository, never()).save(any());
    }

    @Test
    void listarNaoDeveQuebrarComLoteSemDataDeValidade() {
        LoteService loteService = new LoteService(loteRepository);

        Produto produto = Produto.builder().id(1L).nome("Gaze estéril").build();
        Lote loteSemData = Lote.builder()
                .id(12L)
                .produto(produto)
                .numeroLote("L003")
                .status(StatusLote.ATIVO)
                .dataValidade(null)
                .quantidadeAtual(10)
                .precoCompra(BigDecimal.ONE)
                .build();

        when(loteRepository.findAllByOrderByDataValidadeAsc()).thenReturn(List.of(loteSemData));

        List<LoteResponse> resultado = loteService.listar();

        assertThat(resultado).hasSize(1);
        assertThat(resultado.get(0).status()).isEqualTo(StatusLote.ATIVO);
    }
}
