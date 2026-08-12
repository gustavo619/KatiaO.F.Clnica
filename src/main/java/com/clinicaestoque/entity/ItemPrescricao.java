package com.clinicaestoque.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "item_prescricao")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class ItemPrescricao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consulta_id", nullable = false)
    private Consulta consulta;

    @Column(nullable = false, length = 150)
    private String medicamento;

    @Column(length = 150)
    private String posologia;

    @Column(name = "tempo_tratamento", length = 100)
    private String tempoTratamento;
}
