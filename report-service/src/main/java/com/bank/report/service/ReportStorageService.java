package com.bank.report.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

@Service
public class ReportStorageService {
    private final S3Client s3Client;

    @Value("${app.minio.reports-bucket}")
    private String bucket;

    public ReportStorageService(S3Client s3Client) {
        this.s3Client = s3Client;
    }

    public String put(String key, byte[] content) {
        ensureBucketExists();
        s3Client.putObject(
                PutObjectRequest.builder().bucket(bucket).key(key).build(),
                RequestBody.fromBytes(content)
        );
        return bucket + "/" + key;
    }

    public byte[] get(String location) {
        String[] parts = splitLocation(location);
        ResponseBytes<GetObjectResponse> object = s3Client.getObjectAsBytes(
                GetObjectRequest.builder().bucket(parts[0]).key(parts[1]).build()
        );
        return object.asByteArray();
    }

    private void ensureBucketExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder().bucket(bucket).build());
        } catch (Exception e) {
            try {
                s3Client.createBucket(CreateBucketRequest.builder().bucket(bucket).build());
            } catch (Exception ignored) {
            }
        }
    }

    private String[] splitLocation(String location) {
        if (location == null || !location.contains("/")) {
            throw new IllegalArgumentException("Invalid report location: " + location);
        }
        int slashIndex = location.indexOf('/');
        return new String[]{location.substring(0, slashIndex), location.substring(slashIndex + 1)};
    }
}
