package com.truyen24h.service;

import io.minio.*;
import io.minio.errors.MinioException;
import jakarta.annotation.PostConstruct;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;

@Service
@Slf4j
public class MinioStorageService {

    @Autowired(required = false)
    private MinioClient minioClient;

    @Value("${minio.bucketName:truyen24h}")
    private String bucketName;

    @Value("${app.storage.local-dir:./data/storage}")
    private String localDir;

    private boolean minioConnected = false;

    @PostConstruct
    public void init() {
        // Ensure local fallback folder exists
        try {
            Files.createDirectories(Paths.get(localDir));
        } catch (IOException e) {
            log.warn("Could not create local storage dir: {}", e.getMessage());
        }

        // Test MinIO connection and create bucket
        if (minioClient != null) {
            try {
                boolean found = minioClient.bucketExists(BucketExistsArgs.builder().bucket(bucketName).build());
                if (!found) {
                    minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucketName).build());
                    log.info("Created MinIO bucket: {}", bucketName);
                }
                minioConnected = true;
                log.info("MinIO connection established successfully for bucket '{}'", bucketName);
            } catch (Exception e) {
                log.warn("MinIO service not reachable at startup ({}), using local disk storage fallback at '{}'", e.getMessage(), localDir);
                minioConnected = false;
            }
        }
    }

    /**
     * Uploads bytes to MinIO with disk fallback.
     */
    public String uploadFile(String objectName, byte[] data, String contentType) throws IOException {
        // Always store a local copy as cache/fallback
        Path localPath = Paths.get(localDir, objectName);
        Files.createDirectories(localPath.getParent());
        Files.write(localPath, data);

        if (minioConnected && minioClient != null) {
            try {
                ByteArrayInputStream bais = new ByteArrayInputStream(data);
                minioClient.putObject(
                        PutObjectArgs.builder()
                                .bucket(bucketName)
                                .object(objectName)
                                .stream(bais, data.length, -1)
                                .contentType(contentType)
                                .build()
                );
                log.debug("Uploaded {} to MinIO", objectName);
            } catch (Exception e) {
                log.warn("MinIO upload failed for {}, falling back to local file: {}", objectName, e.getMessage());
            }
        }

        return objectName;
    }

    /**
     * Reads file bytes from MinIO or disk fallback.
     */
    public byte[] getFile(String objectName) throws IOException {
        if (minioConnected && minioClient != null) {
            try {
                InputStream stream = minioClient.getObject(
                        GetObjectArgs.builder()
                                .bucket(bucketName)
                                .object(objectName)
                                .build()
                );
                return stream.readAllBytes();
            } catch (Exception e) {
                log.debug("MinIO fetch failed for {}, trying local disk: {}", objectName, e.getMessage());
            }
        }

        // Fallback to local disk
        Path localPath = Paths.get(localDir, objectName);
        if (Files.exists(localPath)) {
            return Files.readAllBytes(localPath);
        }

        throw new FileNotFoundException("File not found in MinIO or local storage: " + objectName);
    }
}
