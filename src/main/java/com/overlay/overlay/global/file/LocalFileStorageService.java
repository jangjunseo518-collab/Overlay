package com.overlay.overlay.global.file;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class LocalFileStorageService implements FileStorageService {

  private static final String UPLOAD_ROOT = "uploads";
  private static final String BASE_URL = "http://localhost:8080/images";

  @Override
  public String store(MultipartFile file, String directory) {
    if (file == null || file.isEmpty()) {
      return null;
    }

    try {
      String originalFilename = file.getOriginalFilename();
      String extension = extractExtension(originalFilename);
      String storedFilename = UUID.randomUUID() + extension;

      Path uploadDir = Path.of(UPLOAD_ROOT, directory);
      Files.createDirectories(uploadDir);

      Path targetPath = uploadDir.resolve(storedFilename);
      file.transferTo(targetPath);

      return BASE_URL + "/" + directory + "/" + storedFilename;

    } catch (IOException e) {
      throw new RuntimeException("파일 저장에 실패했습니다.", e);
    }
  }

  private String extractExtension(String filename) {
    if (filename == null || !filename.contains(".")) {
      return "";
    }
    return filename.substring(filename.lastIndexOf("."));
  }
}