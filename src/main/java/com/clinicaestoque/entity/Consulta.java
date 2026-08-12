package com.clinicaestoque.entity;

import com.clinicaestoque.entity.enums.StatusConsulta;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "consulta")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Consulta {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "paciente_id", nullable = false)
    private Paciente paciente;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "usuario_id", nullable = false)
    private Usuario usuario;

    @Column(length = 100)
    private String especialidade;

    @Column(name = "tipo_atendimento", length = 100)
    private String tipoAtendimento;

    @Column(name = "data_consulta", nullable = false)
    private LocalDate dataConsulta;

    @Column(nullable = false)
    private LocalTime horario;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusConsulta status;

    @Column(name = "queixa_principal", length = 500)
    private String queixaPrincipal;

    @Column(name = "historia_doenca_atual", length = 1000)
    private String historiaDoencaAtual;

    @Column(length = 500)
    private String sintomas;

    @Column(length = 300)
    private String diagnostico;

    @Column(length = 20)
    private String cid;

    @Column(name = "observacoes_clinicas", length = 1000)
    private String observacoesClinicas;

    @Column(name = "data_retorno")
    private LocalDate dataRetorno;

    @Column(name = "recomendacoes_retorno", length = 500)
    private String recomendacoesRetorno;

    @Column(length = 1000)
    private String observacoes;

    @OneToMany(mappedBy = "consulta", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<ItemPrescricao> prescricoes = new ArrayList<>();

    @OneToMany(mappedBy = "consulta", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Exame> exames = new ArrayList<>();

    @OneToMany(mappedBy = "consulta", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<Procedimento> procedimentos = new ArrayList<>();

    @OneToMany(mappedBy = "consulta", cascade = CascadeType.ALL, orphanRemoval = true)
    @Builder.Default
    private List<MaterialConsumido> materiaisConsumidos = new ArrayList<>();
}
