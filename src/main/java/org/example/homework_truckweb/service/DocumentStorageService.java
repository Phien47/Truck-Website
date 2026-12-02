package org.example.homework_truckweb.service;

import java.io.IOException;
import java.nio.file.*;
import java.util.UUID;
import org.example.homework_truckweb.exception.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentStorageService {
  private final Path root;

  public DocumentStorageService(
      @Value("${app.storage.document-dir:uploads/documents}") String directory) {
    try {
      root = Paths.get(directory).toAbsolutePath().normalize();
      Files.createDirectories(root);
    } catch (IOException e) {
      throw new IllegalStateException("Cannot initialize document storage", e);
    }
  }

  public String store(MultipartFile file) {
    if (file.isEmpty()) throw new AppException(ErrorCode.BAD_REQUEST, "Document is empty");
    String name =
        file.getOriginalFilename() == null
            ? "document"
            : file.getOriginalFilename().replaceAll("[^A-Za-z0-9._-]", "_");
    String saved = UUID.randomUUID() + "_" + name;
    try {
      Files.copy(file.getInputStream(), root.resolve(saved), StandardCopyOption.REPLACE_EXISTING);
      return "/api/documents/" + saved;
    } catch (IOException e) {
      throw new AppException(ErrorCode.BAD_REQUEST, "Unable to store document");
    }
  }

  public Path resolve(String name) {
    Path path = root.resolve(name).normalize();
    if (!path.startsWith(root) || !Files.exists(path))
      throw new AppException(ErrorCode.RESOURCE_NOT_FOUND, "Document not found");
    return path;
  }
}
