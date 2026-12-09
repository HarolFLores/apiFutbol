package com.example.apifutbol.service;

import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.UUID;

@Service
public class MediaStorageService {
    private static final long MAX_BYTES = 8L * 1024 * 1024;
    private final String storage;
    private final Path localDirectory;
    private final String bucket;
    private final S3Client s3;

    public MediaStorageService(
            @Value("${app.media.storage:local}") String storage,
            @Value("${app.media.local-dir:./uploads}") String localDirectory,
            @Value("${app.media.s3.bucket:}") String bucket,
            ObjectProvider<S3Client> s3Provider) {
        this.storage = storage;
        this.localDirectory = Path.of(localDirectory).toAbsolutePath().normalize();
        this.bucket = bucket;
        this.s3 = s3Provider.getIfAvailable();
    }

    public String saveVenueCover(MultipartFile file) {
        return saveImage(file, "venues");
    }

    public String savePaymentQr(MultipartFile file) {
        return saveImage(file, "payment-qrs");
    }

    public String saveTournamentRewardImage(MultipartFile file) {
        return saveImage(file, "tournament-rewards");
    }

    public String saveTeamLogo(MultipartFile file) {
        return saveImage(file, "team-logos");
    }

    public String saveTeamAudio(Long teamId, MultipartFile file) {
        if (teamId == null || teamId <= 0 || file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona una nota de voz válida.");
        }
        if (file.getSize() > 15L * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "El audio no puede superar 15 MB.");
        }
        try {
            byte[] bytes = file.getBytes();
            String extension;
            String contentType;
            if (bytes.length >= 12 && bytes[4] == 'f' && bytes[5] == 't' && bytes[6] == 'y' && bytes[7] == 'p') {
                extension = ".m4a";
                contentType = "audio/mp4";
            } else if (bytes.length >= 4 && bytes[0] == 'O' && bytes[1] == 'g' && bytes[2] == 'g' && bytes[3] == 'S') {
                extension = ".ogg";
                contentType = "audio/ogg";
            } else if (bytes.length >= 4 && (bytes[0] & 0xff) == 0x1a && (bytes[1] & 0xff) == 0x45
                    && (bytes[2] & 0xff) == 0xdf && (bytes[3] & 0xff) == 0xa3) {
                extension = ".webm";
                contentType = "audio/webm";
            } else {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El audio debe ser M4A, OGG o WebM.");
            }
            String key = "team-audios/" + teamId + "/" + UUID.randomUUID() + extension;
            if ("s3".equalsIgnoreCase(storage)) {
                if (s3 == null || !StringUtils.hasText(bucket)) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "El almacenamiento S3 no está configurado.");
                }
                s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key).contentType(contentType).build(),
                        RequestBody.fromBytes(bytes));
            } else {
                Path destination = localDirectory.resolve(key).normalize();
                if (!destination.startsWith(localDirectory)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de audio inválida.");
                Files.createDirectories(destination.getParent());
                Files.write(destination, bytes);
            }
            return key;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo guardar el audio.", e);
        }
    }

    private String saveImage(MultipartFile file, String prefix) {
        byte[] imageBytes = validateAndReadImage(file);
        String contentType = detectContentType(imageBytes);
        String extension = extensionFor(contentType);
        String key = prefix + "/" + UUID.randomUUID() + extension;
        try {
            if ("s3".equalsIgnoreCase(storage)) {
                if (s3 == null || !StringUtils.hasText(bucket)) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "El almacenamiento de imágenes S3 no está configurado.");
                }
                s3.putObject(PutObjectRequest.builder().bucket(bucket).key(key)
                                .contentType(contentType).build(),
                        RequestBody.fromBytes(imageBytes));
            } else {
                Path destination = localDirectory.resolve(key).normalize();
                if (!destination.startsWith(localDirectory)) {
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de imagen inválida.");
                }
                Files.createDirectories(destination.getParent());
                Files.write(destination, imageBytes);
            }
            return key;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR,
                    "No se pudo guardar la imagen.", e);
        }
    }

    public InputStream open(String key) {
        if (!StringUtils.hasText(key) || key.startsWith("/") || key.contains("..") || key.contains("\\")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Ruta de imagen inválida.");
        }
        try {
            if ("s3".equalsIgnoreCase(storage)) {
                if (s3 == null || !StringUtils.hasText(bucket)) {
                    throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                            "El almacenamiento de imágenes S3 no está configurado.");
                }
                ResponseInputStream<GetObjectResponse> object = s3.getObject(
                        GetObjectRequest.builder().bucket(bucket).key(key).build());
                return object;
            }
            Path file = localDirectory.resolve(key).normalize();
            if (!file.startsWith(localDirectory) || !Files.isRegularFile(file)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagen no encontrada.");
            }
            return Files.newInputStream(file);
        } catch (software.amazon.awssdk.services.s3.model.NoSuchKeyException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Imagen no encontrada.");
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "No se pudo leer la imagen.", e);
        }
    }

    private byte[] validateAndReadImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecciona un archivo de imagen.");
        }
        if (file.getSize() > MAX_BYTES) {
            throw new ResponseStatusException(HttpStatus.PAYLOAD_TOO_LARGE, "La imagen no puede superar 8 MB.");
        }
        try {
            byte[] bytes = file.getBytes();
            detectContentType(bytes); // Verify the real file bytes, not the client supplied MIME type.
            return bytes;
        } catch (IOException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "No se pudo leer el archivo de imagen.", e);
        }
    }

    private String detectContentType(byte[] bytes) {
        if (bytes.length >= 3 && (bytes[0] & 0xff) == 0xff && (bytes[1] & 0xff) == 0xd8
                && (bytes[2] & 0xff) == 0xff) {
            return "image/jpeg";
        }
        if (bytes.length >= 8 && (bytes[0] & 0xff) == 0x89 && bytes[1] == 0x50 && bytes[2] == 0x4e
                && bytes[3] == 0x47 && bytes[4] == 0x0d && bytes[5] == 0x0a && bytes[6] == 0x1a
                && bytes[7] == 0x0a) {
            return "image/png";
        }
        if (bytes.length >= 12 && bytes[0] == 'R' && bytes[1] == 'I' && bytes[2] == 'F' && bytes[3] == 'F'
                && bytes[8] == 'W' && bytes[9] == 'E' && bytes[10] == 'B' && bytes[11] == 'P') {
            return "image/webp";
        }
        throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Usa una imagen JPG, PNG o WebP.");
    }

    private String extensionFor(String contentType) {
        return switch (contentType.toLowerCase(Locale.ROOT)) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/webp" -> ".webp";
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato de imagen no válido.");
        };
    }
}
