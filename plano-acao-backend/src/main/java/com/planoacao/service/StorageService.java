package com.planoacao.service;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

@Slf4j
@Service
@RequiredArgsConstructor
public class StorageService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;

    @Value("${app.storage.bucket}")
    private String bucket;

    public void upload(String chave, byte[] conteudo, String contentType) {
        garantirBucketExiste();
        String tipoSeguro = (contentType != null && !contentType.isBlank())
                ? contentType
                : "application/octet-stream";

        PutObjectRequest request = PutObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .contentType(tipoSeguro)
                .build();

        s3Client.putObject(request, RequestBody.fromBytes(conteudo));
    }

    public String gerarUrlDownloadPresignada(String chave, String nomeOriginal, Duration validade) {
        String contentDisposition = montarContentDispositionSeguro(nomeOriginal);

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .responseContentDisposition(contentDisposition)
                .build();

        GetObjectPresignRequest presignRequest = GetObjectPresignRequest.builder()
                .signatureDuration(validade)
                .getObjectRequest(getObjectRequest)
                .build();

        return s3Presigner.presignGetObject(presignRequest).url().toString();
    }

    public String montarContentDispositionSeguro(String nomeOriginal) {
        String limpo = (nomeOriginal == null ? "documento" : nomeOriginal)
                .replaceAll("[\\r\\n\\t\\x00-\\x1F\\x7F\\\\/\";]", "_")
                .trim();
        if (limpo.isEmpty()) {
            limpo = "documento";
        }
        String asciiFallback = limpo.replaceAll("[^a-zA-Z0-9._ -]", "_");
        String utf8Encoded = URLEncoder.encode(limpo, StandardCharsets.UTF_8).replace("+", "%20");
        return "attachment; filename=\"" + asciiFallback + "\"; filename*=UTF-8''" + utf8Encoded;
    }

    public void removerSilenciosamente(String chave) {
        try {
            remover(chave);
        } catch (Exception e) {
            log.error("Falha ao remover objeto '{}' do storage: {}", chave, e.getMessage());
        }
    }

    public void remover(String chave) {
        DeleteObjectRequest request = DeleteObjectRequest.builder()
                .bucket(bucket)
                .key(chave)
                .build();
        s3Client.deleteObject(request);
    }

    private void garantirBucketExiste() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (NoSuchBucketException e) {
            s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
        } catch (S3Exception e) {
            if (e.statusCode() == 404) {
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            } else {
                throw e;
            }
        }
    }
}
