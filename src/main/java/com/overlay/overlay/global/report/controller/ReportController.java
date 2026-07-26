package com.overlay.overlay.global.report.controller;

import com.overlay.overlay.global.report.dto.ReportCreateRequest;
import com.overlay.overlay.global.report.service.ReportService;
import com.overlay.overlay.global.resolver.CurrentUserId;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {

  private final ReportService reportService;

  @PostMapping
  public ResponseEntity<Void> createReport(
      @CurrentUserId Long userId,
      @Valid @RequestBody ReportCreateRequest request
  ) {
    reportService.createReport(userId, request);
    return ResponseEntity.status(HttpStatus.CREATED).build();
  }
}