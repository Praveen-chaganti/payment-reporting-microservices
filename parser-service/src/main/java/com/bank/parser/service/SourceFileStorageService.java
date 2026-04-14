package com.bank.parser.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class SourceFileStorageService {
    private final S3Client s3Client;

    @Value("${app.storage.bucket:payments-raw}")
    private String bucket;

    public SourceFileStorageService(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    public InputStream readObject(String storagePath) throws IOException {
        if (storagePath == null || storagePath.isBlank()) {
            throw new IOException("storagePath is blank");
        }

        String normalizedPath = storagePath.trim();

        if (storagePath.startsWith("s3://")) {
            String path = storagePath.substring(5);
            int slash = path.indexOf('/');
            String resolvedBucket = slash > 0 ? path.substring(0, slash) : bucket;
            String key = slash > 0 ? path.substring(slash + 1) : path;
            return s3Client.getObject(
                    GetObjectRequest.builder()
                            .bucket(resolvedBucket)
                            .key(key)
                            .build());
        }

        if (storagePath.startsWith("file://")) {
            Path path = Path.of(storagePath.substring(7));
            if (!Files.exists(path)) {
                throw new IOException("File not found: " + storagePath);
            }
            return Files.newInputStream(path);
        }

        Path localPath = Path.of(normalizedPath);
        if (Files.exists(localPath)) {
            return Files.newInputStream(localPath);
        }

        String key = normalizedPath.startsWith(bucket + "/")
                ? normalizedPath.substring(bucket.length() + 1)
                : normalizedPath;

        // Treat plain value like "raw/abc.ach" or "payments-raw/raw/abc.ach" as S3/MinIO object key
        return s3Client.getObject(
                GetObjectRequest.builder()
                        .bucket(bucket)
                        .key(key)
                        .build());
    }
}
