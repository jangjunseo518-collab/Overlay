package com.overlay.overlay.global.file;

import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import java.io.IOException;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Slf4j
@Service
@RequiredArgsConstructor
public class CloudinaryFileStorageService implements FileStorageService {

  private final Cloudinary cloudinary;

  @Override
  public String store(MultipartFile file, String directory) {
    if (file == null || file.isEmpty()) {
      return null;
    }

    try {
      Map<String, Object> uploadResult = cloudinary.uploader().upload(
          file.getBytes(),
          ObjectUtils.asMap("folder", directory)
      );

      String url = (String) uploadResult.get("secure_url");

      log.info("[Cloudinary] 업로드 완료: url={}", url);

      return url;
    } catch (IOException e) {
      log.error("[Cloudinary] 업로드 실패", e);
      throw new IllegalStateException("이미지 업로드 중 오류가 발생했습니다.", e);
    }
  }
}