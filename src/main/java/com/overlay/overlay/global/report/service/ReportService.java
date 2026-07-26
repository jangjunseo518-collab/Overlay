package com.overlay.overlay.global.report.service;

import com.overlay.overlay.global.report.dto.ReportCreateRequest;

public interface ReportService {

  void createReport(Long userId, ReportCreateRequest request);

}