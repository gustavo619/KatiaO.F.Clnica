package com.clinicaestoque.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "procedimento")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Procedimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consulta_id", nullable = false)
    private Consulta consulta;

    @Column(nullable = false, length = 300)
    private String descricao;
}
