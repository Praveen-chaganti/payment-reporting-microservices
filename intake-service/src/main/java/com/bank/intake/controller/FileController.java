package com.bank.intake.controller;

import com.bank.intake.model.SourceFile;
import com.bank.intake.repository.SourceFileRepository;
import com.bank.intake.service.IntakeService;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.MediaTypeFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@RestController
@RequestMapping("/api/files")
public class FileController {

  private final IntakeService intakeService;
  private final SourceFileRepository repo;

  public FileController(IntakeService intakeService, SourceFileRepository repo) {
    this.intakeService = intakeService;
    this.repo = repo;
  }

  @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
  public SourceFile upload(@RequestParam("file") MultipartFile file,
                           @RequestParam(value = "type", required = false) String type,
                           @RequestParam(value = "channel", defaultValue = "UI") String channel,
                           Authentication auth) {
    String user = auth == null ? "system" : auth.getName();
    return intakeService.upload(file, channel, user, type);
  }

  @GetMapping
  public List<SourceFile> list() {
    return repo.findAll();
  }

  @GetMapping("/{id}/content")
  public ResponseEntity<ByteArrayResource> content(@PathVariable Long id,
                                                   @RequestParam(value = "disposition", defaultValue = "attachment") String disposition) {
    SourceFile sourceFile = repo.findById(id)
        .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Source file not found"));
    byte[] content = intakeService.getRawFileContent(id);
    MediaType mediaType = MediaTypeFactory.getMediaType(sourceFile.getFileName())
        .orElse(MediaType.APPLICATION_OCTET_STREAM);
    ContentDisposition contentDisposition = ("inline".equalsIgnoreCase(disposition)
        ? ContentDisposition.inline()
        : ContentDisposition.attachment())
        .filename(sourceFile.getFileName(), StandardCharsets.UTF_8)
        .build();

    return ResponseEntity.ok()
        .contentType(mediaType)
        .contentLength(content.length)
        .header(HttpHeaders.CONTENT_DISPOSITION, contentDisposition.toString())
        .body(new ByteArrayResource(content));
  }
}
