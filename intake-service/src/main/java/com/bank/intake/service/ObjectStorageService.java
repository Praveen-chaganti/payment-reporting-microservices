package com.bank.intake.service;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
@Service
public class ObjectStorageService {
  private final S3Client s3;
  public ObjectStorageService(S3Client s3) { this.s3 = s3; }
  @Value("${app.minio.raw-bucket}") private String bucket;
  public String putRaw(String key, byte[] content) {
    ensure(bucket);
    s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).build(), RequestBody.fromBytes(content));
    return bucket + "/" + key;
  }
  public byte[] get(String path) {
    ensure(bucket);
    String resolved = path == null ? "" : path.trim();
    String key = resolved.startsWith(bucket + "/") ? resolved.substring(bucket.length() + 1) : resolved;
    ResponseBytes<?> bytes = s3.getObjectAsBytes(GetObjectRequest.builder().bucket(bucket).key(key).build());
    return bytes.asByteArray();
  }
  private void ensure(String name) {
    try { s3.headBucket(HeadBucketRequest.builder().bucket(name).build()); }
    catch (NoSuchBucketException e) { s3.createBucket(CreateBucketRequest.builder().bucket(name).build()); }
    catch (Exception ignored) {}
  }
}
