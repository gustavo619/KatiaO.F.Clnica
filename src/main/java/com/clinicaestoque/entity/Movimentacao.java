package com.clinicaestoque.entity;

import com.clinicaestoque.entity.enums.TipoMovimentacao;
import jakarta.persistence.*;
import lombok.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "movimentacao")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lote_id")
    private Lote lote;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id")
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paciente_id")
    private Paciente paciente;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private TipoMovimentacao tipo;

    @Column(nullable = false)
    private Integer quantidade;

    @Column(length = 255)
    private String motivo;

    @Column(name = "data_movimentacao", nullable = false)
    private LocalDateTime dataMovimentacao;

    /**
     * Preco unitario no momento da movimentacao:
     * - ENTRADA: preco de compra do lote.
     * - SAIDA: preco de venda (produto.valorUnitario) no momento.
     * Nao existe na tabela original do schema-referencia.sql (que e apenas
     * documentacao); e persistido em colunas adicionais criadas via
     * ddl-auto=update para suportar os relatorios financeiros.
     */
    @Column(name = "valor_unitario", precision = 10, scale = 2)
    private BigDecimal valorUnitario;

    /** Custo unitario (preco de compra do lote) usado para calcular lucro nas saidas. */
    @Column(name = "custo_unitario", precision = 10, scale = 2)
    private BigDecimal custoUnitario;
}
