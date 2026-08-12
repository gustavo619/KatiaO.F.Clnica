package com.clinicaestoque.entity;

import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;

/**
 * Anexo de imagem de exame (ex.: foto/scan de um exame de laboratório),
 * vinculado a uma Consulta. Diferente de {@link Exame}, que representa um
 * item de texto (nome do exame solicitado + resultado). O arquivo em si
 * fica no disco (fora do classpath/static), este registro guarda apenas
 * os metadados e o caminho relativo do arquivo.
 */
@Entity
@Table(name = "exame_anexo")
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
public class ExameAnexo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "consulta_id", nullable = false)
    private Consulta consulta;

    @Column(name = "nome_original", nullable = false, length = 255)
    private String nomeOriginal;

    @Column(name = "tipo_mime", nullable = false, length = 100)
    private String tipoMime;

    @Column(nullable = false)
    private Long tamanho;

    /** Caminho relativo ao diretorio de upload configurado (app.upload.dir), nao um caminho absoluto. */
    @Column(name = "caminho_arquivo", nullable = false, length = 500)
    private String caminhoArquivo;

    @Column(name = "data_criacao", nullable = false)
    private LocalDateTime dataCriacao;
}
