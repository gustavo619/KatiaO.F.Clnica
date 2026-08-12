package com.clinicaestoque.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "material_consumido")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class MaterialConsumido {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consulta_id", nullable = false)
    private Consulta consulta;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "produto_id", nullable = false)
    private Produto produto;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "movimentacao_id", nullable = false)
    private Movimentacao movimentacao;

    @Column(nullable = false)
    private Integer quantidade;
}
