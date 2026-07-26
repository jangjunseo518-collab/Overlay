package com.overlay.overlay.global.file;

import org.springframework.web.multipart.MultipartFile;

public interface FileStorageService {

  String store(MultipartFile file, String directory);

}
