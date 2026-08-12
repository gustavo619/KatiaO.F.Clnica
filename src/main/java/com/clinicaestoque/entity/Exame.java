package com.clinicaestoque.entity;

import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "exame")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Exame {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consulta_id", nullable = false)
    private Consulta consulta;

    @Column(name = "nome_exame", nullable = false, length = 150)
    private String nomeExame;

    @Column(length = 500)
    private String resultado;
}
