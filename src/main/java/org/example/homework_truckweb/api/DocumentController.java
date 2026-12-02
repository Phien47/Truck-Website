package org.example.homework_truckweb.api;

import java.nio.file.Path;
import java.util.UUID;
import org.example.homework_truckweb.service.*;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.*;
import org.springframework.security.core.Authentication;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/documents")
public class DocumentController {
  private final DocumentStorageService storage;
  private final OperationsService operations;

  public DocumentController(DocumentStorageService storage, OperationsService operations) {
    this.storage = storage;
    this.operations = operations;
  }

  @PostMapping(value = "/schedules/{scheduleId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAuthority('DOCUMENT_UPLOAD')")
  public String upload(
      @PathVariable UUID scheduleId,
      @RequestPart("file") MultipartFile file,
      Authentication authentication) {
    operations.assertCanUploadDocument(scheduleId, authentication.getName());
    return operations.attachDocument(scheduleId, authentication.getName(), storage.store(file));
  }

  @PutMapping(value = "/schedules/{scheduleId}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  @PreAuthorize("hasAuthority('DOCUMENT_UPLOAD')")
  public String replace(
      @PathVariable UUID scheduleId,
      @RequestPart("file") MultipartFile file,
      Authentication authentication) {
    operations.assertCanUploadDocument(scheduleId, authentication.getName());
    return operations.replaceDocument(scheduleId, authentication.getName(), storage.store(file));
  }

  @GetMapping("/{filename:.+}")
  @PreAuthorize("hasAuthority('DOCUMENT_READ')")
  public ResponseEntity<FileSystemResource> download(
      @PathVariable String filename, Authentication authentication) {
    operations.assertCanAccessDocument(filename, authentication.getName());
    Path path = storage.resolve(filename);
    return ResponseEntity.ok()
        .contentType(MediaType.APPLICATION_OCTET_STREAM)
        .body(new FileSystemResource(path));
  }
}
