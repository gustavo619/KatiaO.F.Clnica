package com.clinicaestoque.service;

import com.clinicaestoque.dto.consulta.AnexoExameResponse;
import com.clinicaestoque.entity.Consulta;
import com.clinicaestoque.entity.ExameAnexo;
import com.clinicaestoque.exception.NegocioException;
import com.clinicaestoque.exception.RecursoNaoEncontradoException;
import com.clinicaestoque.repository.ConsultaRepository;
import com.clinicaestoque.repository.ExameAnexoRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Armazena as imagens de exame diretamente no sistema de arquivos (fora do
 * classpath/static, portanto nunca servidas publicamente pelo Spring) e
 * guarda no banco apenas os metadados + caminho relativo. O acesso ao
 * conteudo do arquivo sempre passa pelo controller autenticado, nunca por
 * URL estatica.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class ExameAnexoService {

    private static final Set<String> TIPOS_ACEITOS = Set.of("image/jpeg", "image/png", "image/pjpeg");

    private final ExameAnexoRepository exameAnexoRepository;
    private final ConsultaRepository consultaRepository;

    @Value("${app.upload.dir}")
    private String diretorioUploadBase;

    @Value("${app.upload.tamanho-maximo-bytes}")
    private long tamanhoMaximoBytes;

    @Transactional
    public List<AnexoExameResponse> upload(Long consultaId, MultipartFile[] arquivos) {
        Consulta consulta = buscarConsulta(consultaId);

        if (arquivos == null || arquivos.length == 0) {
            throw new NegocioException("Nenhum arquivo foi enviado.");
        }

        return List.of(arquivos).stream()
                .map(arquivo -> salvarUm(consulta, arquivo))
                .map(this::toResponse)
                .toList();
    }

    private ExameAnexo salvarUm(Consulta consulta, MultipartFile arquivo) {
        if (arquivo.isEmpty()) {
            throw new NegocioException("Arquivo '" + arquivo.getOriginalFilename() + "' esta vazio.");
        }

        String tipoMime = arquivo.getContentType();
        if (tipoMime == null || !TIPOS_ACEITOS.contains(tipoMime.toLowerCase())) {
            throw new NegocioException("Arquivo '" + arquivo.getOriginalFilename()
                    + "' nao e uma imagem valida. Apenas JPG, JPEG e PNG sao aceitos.");
        }

        if (arquivo.getSize() > tamanhoMaximoBytes) {
            long limiteMb = tamanhoMaximoBytes / (1024 * 1024);
            throw new NegocioException("Arquivo '" + arquivo.getOriginalFilename()
                    + "' excede o limite de " + limiteMb + "MB por imagem.");
        }

        String nomeOriginal = arquivo.getOriginalFilename() != null ? arquivo.getOriginalFilename() : "exame";
        String extensao = extrairExtensao(nomeOriginal, tipoMime);
        String nomeArmazenado = UUID.randomUUID() + extensao;
        String caminhoRelativo = "exames/" + consulta.getId() + "/" + nomeArmazenado;

        Path destino = Paths.get(diretorioUploadBase).resolve(caminhoRelativo).normalize();

        try {
            Files.createDirectories(destino.getParent());
            arquivo.transferTo(destino);
        } catch (IOException e) {
            log.error("Falha ao salvar anexo de exame no disco: {}", destino, e);
            throw new NegocioException("Erro ao salvar o arquivo no servidor. Tente novamente.");
        }

        ExameAnexo anexo = ExameAnexo.builder()
                .consulta(consulta)
                .nomeOriginal(nomeOriginal)
                .tipoMime(tipoMime)
                .tamanho(arquivo.getSize())
                .caminhoArquivo(caminhoRelativo)
                .dataCriacao(LocalDateTime.now())
                .build();

        return exameAnexoRepository.save(anexo);
    }

    private String extrairExtensao(String nomeOriginal, String tipoMime) {
        int ponto = nomeOriginal.lastIndexOf('.');
        if (ponto >= 0 && ponto < nomeOriginal.length() - 1) {
            return nomeOriginal.substring(ponto).toLowerCase();
        }
        return switch (tipoMime.toLowerCase()) {
            case "image/png" -> ".png";
            default -> ".jpg";
        };
    }

    @Transactional(readOnly = true)
    public List<AnexoExameResponse> listar(Long consultaId) {
        buscarConsulta(consultaId);
        return exameAnexoRepository.findByConsulta_IdOrderByDataCriacaoAsc(consultaId).stream()
                .map(this::toResponse)
                .toList();
    }

    public record ArquivoCarregado(byte[] conteudo, String tipoMime, String nomeOriginal) {}

    @Transactional(readOnly = true)
    public ArquivoCarregado buscarArquivo(Long consultaId, Long anexoId) {
        ExameAnexo anexo = buscarAnexoDaConsulta(consultaId, anexoId);
        Path caminho = Paths.get(diretorioUploadBase).resolve(anexo.getCaminhoArquivo()).normalize();

        try {
            byte[] conteudo = Files.readAllBytes(caminho);
            return new ArquivoCarregado(conteudo, anexo.getTipoMime(), anexo.getNomeOriginal());
        } catch (IOException e) {
            log.error("Falha ao ler anexo de exame do disco: {}", caminho, e);
            throw new RecursoNaoEncontradoException("Arquivo do exame nao encontrado no servidor.");
        }
    }

    @Transactional
    public void excluir(Long consultaId, Long anexoId) {
        ExameAnexo anexo = buscarAnexoDaConsulta(consultaId, anexoId);
        Path caminho = Paths.get(diretorioUploadBase).resolve(anexo.getCaminhoArquivo()).normalize();

        exameAnexoRepository.delete(anexo);

        try {
            Files.deleteIfExists(caminho);
        } catch (IOException e) {
            // Nao impede a exclusao do registro: o metadado ja foi removido do banco,
            // e um arquivo orfao no disco nao expoe nada (nao ha mais URL valida para ele).
            log.warn("Nao foi possivel remover o arquivo fisico do anexo {} ({}), mas o registro foi excluido.", anexoId, caminho, e);
        }
    }

    private Consulta buscarConsulta(Long consultaId) {
        return consultaRepository.findById(consultaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Consulta nao encontrada."));
    }

    private ExameAnexo buscarAnexoDaConsulta(Long consultaId, Long anexoId) {
        return exameAnexoRepository.findByIdAndConsulta_Id(anexoId, consultaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Exame anexado nao encontrado."));
    }

    private AnexoExameResponse toResponse(ExameAnexo anexo) {
        return AnexoExameResponse.builder()
                .id(anexo.getId())
                .nomeOriginal(anexo.getNomeOriginal())
                .tipoMime(anexo.getTipoMime())
                .tamanho(anexo.getTamanho())
                .dataCriacao(anexo.getDataCriacao())
                .url("/consultas/" + anexo.getConsulta().getId() + "/anexos/" + anexo.getId() + "/arquivo")
                .build();
    }
}
