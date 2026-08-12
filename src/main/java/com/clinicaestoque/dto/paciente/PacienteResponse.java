package com.clinicaestoque.dto.paciente;

import com.clinicaestoque.entity.enums.EstadoCivil;
import com.clinicaestoque.entity.enums.Sexo;
import com.clinicaestoque.entity.enums.TipoSanguineo;
import lombok.Builder;

import java.time.LocalDate;

@Builder
public record PacienteResponse(
        Long id,
        String nome,
        String cpf,
        String rg,
        LocalDate dataNascimento,
        Sexo sexo,
        EstadoCivil estadoCivil,
        String telefone,
        String celular,
        String email,
        String endereco,
        String cidade,
        String estado,
        String cep,
        String convenio,
        String numeroCarteirinha,
        TipoSanguineo tipoSanguineo,
        String alergias,
        String doencasPreExistentes,
        String contatoEmergencia,
        String observacoes,
        Boolean ativo
) {}
