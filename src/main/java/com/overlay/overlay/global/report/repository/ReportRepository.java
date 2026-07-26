package com.overlay.overlay.global.report.repository;

import com.overlay.overlay.global.report.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReportRepository extends JpaRepository<Report, Long> {
}