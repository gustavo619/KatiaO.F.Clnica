package com.clinicaestoque.entity;

import com.clinicaestoque.entity.enums.EstadoCivil;
import com.clinicaestoque.entity.enums.Sexo;
import com.clinicaestoque.entity.enums.TipoSanguineo;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDate;

@Entity
@Table(name = "paciente")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class Paciente {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 150)
    private String nome;

    @Column(length = 20)
    private String cpf;

    @Column(length = 20)
    private String rg;

    private LocalDate dataNascimento;

    @Enumerated(EnumType.STRING)
    @Column(length = 20)
    private Sexo sexo;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_civil", length = 20)
    private EstadoCivil estadoCivil;

    @Column(length = 30)
    private String telefone;

    @Column(length = 30)
    private String celular;

    @Column(length = 150)
    private String email;

    @Column(length = 255)
    private String endereco;

    @Column(length = 100)
    private String cidade;

    @Column(length = 2)
    private String estado;

    @Column(length = 12)
    private String cep;

    @Column(length = 100)
    private String convenio;

    @Column(name = "numero_carteirinha", length = 50)
    private String numeroCarteirinha;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_sanguineo", length = 20)
    private TipoSanguineo tipoSanguineo;

    @Column(length = 500)
    private String alergias;

    @Column(name = "doencas_pre_existentes", length = 500)
    private String doencasPreExistentes;

    @Column(name = "contato_emergencia", length = 200)
    private String contatoEmergencia;

    @Column(length = 1000)
    private String observacoes;

    @Column(nullable = false)
    @Builder.Default
    private Boolean ativo = true;
}
