package com.planoacao.service;

import com.planoacao.domain.entity.AnexoEvento;
import com.planoacao.domain.entity.Evento;
import com.planoacao.domain.entity.Usuario;
import com.planoacao.domain.enums.EtapaAnexo;
import com.planoacao.domain.enums.PerfilUsuario;
import com.planoacao.domain.enums.StatusPlano;
import com.planoacao.dto.anexo.AnexoResponse;
import com.planoacao.dto.anexo.DownloadUrlResponse;
import com.planoacao.repository.AnexoEventoRepository;
import com.planoacao.repository.EventoRepository;
import jakarta.persistence.EntityNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class AnexoService {

    private static final Map<String, String> EXTENSOES_PERMITIDAS = Map.ofEntries(
            Map.entry("pdf", "application/pdf"),
            Map.entry("doc", "application/msword"),
            Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xls", "application/vnd.ms-excel"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("ppt", "application/vnd.ms-powerpoint"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("csv", "text/csv"),
            Map.entry("txt", "text/plain"),
            Map.entry("png", "image/png"),
            Map.entry("jpg", "image/jpeg"),
            Map.entry("jpeg", "image/jpeg"),
            Map.entry("webp", "image/webp")
    );

    private final AnexoEventoRepository anexoRepository;
    private final EventoRepository eventoRepository;
    private final StorageService storageService;
    private final AuditoriaService auditoriaService;

    @Value("${app.storage.presigned-url-minutes:15}")
    private long presignedUrlMinutes;

    @Transactional(readOnly = true)
    public List<AnexoResponse> listarPorEvento(UUID eventoId) {
        if (!eventoRepository.existsById(eventoId)) {
            throw new EntityNotFoundException("Evento não encontrado.");
        }
        return anexoRepository.findByEventoIdOrderByEnviadoEmDesc(eventoId)
                .stream()
                .map(AnexoResponse::from)
                .toList();
    }

    @Transactional
    public AnexoResponse upload(UUID eventoId, EtapaAnexo etapa, MultipartFile arquivo, Usuario autor) {
        if (arquivo == null || arquivo.isEmpty()) {
            throw new IllegalArgumentException("O arquivo enviado não pode estar vazio.");
        }

        Evento evento = eventoRepository.findWithDetailsById(eventoId)
                .orElseThrow(() -> new EntityNotFoundException("Evento não encontrado."));

        if (evento.getPlano().getStatus() == StatusPlano.ENCERRADO) {
            throw new IllegalStateException("Não é possível anexar relatórios em um plano anual encerrado.");
        }
        validarPermissaoUpload(evento, autor);

        String nomeOriginal = sanitizarNomeOriginal(arquivo.getOriginalFilename());
        String extensao = extrairExtensao(nomeOriginal);
        String contentTypeSeguro = EXTENSOES_PERMITIDAS.get(extensao);
        if (contentTypeSeguro == null) {
            throw new IllegalArgumentException(
                    "Tipo de arquivo não permitido. Formatos aceitos: PDF, Office (DOCX/XLSX/PPTX), CSV, TXT, PNG, JPG e WEBP."
            );
        }

        byte[] bytes = lerBytes(arquivo);
        validarAssinaturaBinaria(extensao, bytes);

        String nomeStorage = nomeOriginal.replaceAll("[^a-zA-Z0-9._-]", "_");
        String chaveStorage = String.format("eventos/%s/%s/%s-%s",
                eventoId, etapa.name().toLowerCase(Locale.ROOT), UUID.randomUUID(), nomeStorage);

        storageService.upload(chaveStorage, bytes, contentTypeSeguro);
        registrarLimpezaSeRollback(chaveStorage);

        AnexoEvento anexo = AnexoEvento.builder()
                .evento(evento)
                .etapa(etapa)
                .nomeOriginal(nomeOriginal)
                .contentType(contentTypeSeguro)
                .tamanhoBytes((long) bytes.length)
                .chaveStorage(chaveStorage)
                .enviadoPor(autor)
                .build();

        AnexoEvento salvo = anexoRepository.save(anexo);
        auditoriaService.registrarAcaoEvento(
                eventoId,
                "ANEXO_" + etapa.name(),
                null,
                "Arquivo anexado: " + nomeOriginal,
                autor
        );
        return AnexoResponse.from(salvo);
    }

    @Transactional(readOnly = true)
    public DownloadUrlResponse gerarLinkDownload(UUID anexoId) {
        AnexoEvento anexo = anexoRepository.findById(anexoId)
                .orElseThrow(() -> new EntityNotFoundException("Anexo não encontrado."));

        Duration validade = Duration.ofMinutes(presignedUrlMinutes);
        String url = storageService.gerarUrlDownloadPresignada(
                anexo.getChaveStorage(),
                anexo.getNomeOriginal(),
                validade
        );

        return new DownloadUrlResponse(
                anexo.getId(),
                anexo.getNomeOriginal(),
                url,
                validade.toSeconds()
        );
    }

    @Transactional
    public void remover(UUID anexoId, Usuario autor) {
        AnexoEvento anexo = anexoRepository.findWithDetailsById(anexoId)
                .orElseThrow(() -> new EntityNotFoundException("Anexo não encontrado."));

        if (anexo.getEvento().getPlano().getStatus() == StatusPlano.ENCERRADO) {
            throw new IllegalStateException("Não é possível remover anexos de um plano anual encerrado.");
        }
        validarPermissaoRemocao(anexo, autor);

        String chaveStorage = anexo.getChaveStorage();
        UUID eventoId = anexo.getEvento().getId();
        String campoAuditoria = "ANEXO_" + anexo.getEtapa().name();
        String nomeOriginal = anexo.getNomeOriginal();

        anexoRepository.delete(anexo);
        anexoRepository.flush();

        auditoriaService.registrarAcaoEvento(eventoId, campoAuditoria, nomeOriginal, "Arquivo removido", autor);

        // Só apaga do S3/MinIO depois que o commit no banco for confirmado
        executarAposCommit(() -> storageService.removerSilenciosamente(chaveStorage));
    }

    private void validarPermissaoUpload(Evento evento, Usuario autor) {
        boolean gestorOuAdmin = autor.getPerfil() == PerfilUsuario.ADMIN || autor.getPerfil() == PerfilUsuario.GESTOR;
        boolean ehResponsavelOuCriador = evento.getResponsavel().getId().equals(autor.getId())
                || evento.getCriadoPor().getId().equals(autor.getId());
        if (!gestorOuAdmin && !ehResponsavelOuCriador) {
            throw new AccessDeniedException("Apenas gestores, administradores ou o responsável pelo evento podem anexar relatórios.");
        }
    }

    private void validarPermissaoRemocao(AnexoEvento anexo, Usuario autor) {
        boolean gestorOuAdmin = autor.getPerfil() == PerfilUsuario.ADMIN || autor.getPerfil() == PerfilUsuario.GESTOR;
        boolean ehAutorAnexo = anexo.getEnviadoPor().getId().equals(autor.getId());
        if (!gestorOuAdmin && !ehAutorAnexo) {
            throw new AccessDeniedException("Você não tem permissão para remover este anexo.");
        }
    }

    private String sanitizarNomeOriginal(String nomeBruto) {
        if (nomeBruto == null || nomeBruto.isBlank()) {
            throw new IllegalArgumentException("O nome do arquivo é obrigatório.");
        }
        if (nomeBruto.contains("..") || nomeBruto.contains("/") || nomeBruto.contains("\\")) {
            throw new IllegalArgumentException("Nome de arquivo inválido.");
        }
        String limpo = nomeBruto.replaceAll("[\\r\\n\\t\\x00-\\x1F\\x7F]", "").trim();
        if (limpo.isEmpty() || limpo.length() > 255) {
            throw new IllegalArgumentException("Nome de arquivo inválido.");
        }
        return limpo;
    }

    private String extrairExtensao(String nome) {
        int ponto = nome.lastIndexOf('.');
        if (ponto < 0 || ponto == nome.length() - 1) {
            throw new IllegalArgumentException("O arquivo deve possuir uma extensão válida.");
        }
        return nome.substring(ponto + 1).toLowerCase(Locale.ROOT);
    }

    private byte[] lerBytes(MultipartFile arquivo) {
        try {
            return arquivo.getBytes();
        } catch (IOException e) {
            throw new IllegalArgumentException("Não foi possível ler o conteúdo do arquivo enviado.");
        }
    }

    private void validarAssinaturaBinaria(String ext, byte[] bytes) {
        boolean valido = switch (ext) {
            case "pdf" -> comecaCom(bytes, 0x25, 0x50, 0x44, 0x46, 0x2D); // %PDF-
            case "png" -> comecaCom(bytes, 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A);
            case "jpg", "jpeg" -> comecaCom(bytes, 0xFF, 0xD8, 0xFF);
            case "webp" -> bytes.length >= 12
                    && comecaCom(bytes, 0x52, 0x49, 0x46, 0x46) // RIFF
                    && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P';
            case "docx", "xlsx", "pptx" -> comecaCom(bytes, 0x50, 0x4B, 0x03, 0x04)
                    || comecaCom(bytes, 0x50, 0x4B, 0x05, 0x06);
            case "doc", "xls", "ppt" -> comecaCom(bytes, 0xD0, 0xCF, 0x11, 0xE0, 0xA1, 0xB1, 0x1A, 0xE1);
            case "txt", "csv" -> ehTextoValido(bytes);
            default -> false;
        };

        if (!valido) {
            throw new IllegalArgumentException("O conteúdo do arquivo não corresponde à extensão ." + ext + ".");
        }
    }

    private boolean comecaCom(byte[] bytes, int... assinatura) {
        if (bytes.length < assinatura.length) {
            return false;
        }
        for (int i = 0; i < assinatura.length; i++) {
            if ((bytes[i] & 0xFF) != assinatura[i]) {
                return false;
            }
        }
        return true;
    }

    private boolean ehTextoValido(byte[] bytes) {
        int limite = Math.min(bytes.length, 4096);
        for (int i = 0; i < limite; i++) {
            if (bytes[i] == 0x00) {
                return false;
            }
        }
        String amostra = new String(bytes, 0, Math.min(bytes.length, 512), StandardCharsets.UTF_8)
                .toLowerCase(Locale.ROOT);
        return !amostra.contains("<script") && !amostra.contains("<!doctype html") && !amostra.contains("<html");
    }

    private void registrarLimpezaSeRollback(String chaveStorage) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        storageService.removerSilenciosamente(chaveStorage);
                    }
                }
            });
        }
    }

    private void executarAposCommit(Runnable acao) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    acao.run();
                }
            });
        } else {
            acao.run();
        }
    }
}
