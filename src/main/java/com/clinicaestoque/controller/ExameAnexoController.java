package com.clinicaestoque.controller;

import com.clinicaestoque.dto.consulta.AnexoExameResponse;
import com.clinicaestoque.service.ExameAnexoService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * Endpoints de anexos de imagem de exame, vinculados a uma consulta
 * especifica. Protegidos pela mesma regra padrao do SecurityConfig
 * (anyRequest().authenticated()) -- nao ha nenhum permitAll novo aqui, os
 * arquivos so sao acessiveis com um token JWT valido.
 */
@RestController
@RequestMapping("/consultas/{consultaId}/anexos")
@RequiredArgsConstructor
public class ExameAnexoController {

    private final ExameAnexoService exameAnexoService;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public List<AnexoExameResponse> upload(@PathVariable Long consultaId,
                                            @RequestParam("arquivos") MultipartFile[] arquivos) {
        return exameAnexoService.upload(consultaId, arquivos);
    }

    @GetMapping
    public List<AnexoExameResponse> listar(@PathVariable Long consultaId) {
        return exameAnexoService.listar(consultaId);
    }

    @GetMapping("/{anexoId}/arquivo")
    public ResponseEntity<byte[]> baixarArquivo(@PathVariable Long consultaId, @PathVariable Long anexoId) {
        ExameAnexoService.ArquivoCarregado arquivo = exameAnexoService.buscarArquivo(consultaId, anexoId);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(arquivo.tipoMime()))
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(arquivo.nomeOriginal()).build().toString())
                .body(arquivo.conteudo());
    }

    @DeleteMapping("/{anexoId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable Long consultaId, @PathVariable Long anexoId) {
        exameAnexoService.excluir(consultaId, anexoId);
    }
}
