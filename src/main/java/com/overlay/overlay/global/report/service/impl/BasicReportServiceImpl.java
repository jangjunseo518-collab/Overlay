package com.overlay.overlay.global.report.service.impl;

import com.overlay.overlay.avatar.repository.AvatarRepository;
import com.overlay.overlay.global.exception.CustomException;
import com.overlay.overlay.global.exception.ErrorCode;
import com.overlay.overlay.global.report.dto.ReportCreateRequest;
import com.overlay.overlay.global.report.entity.Report;
import com.overlay.overlay.global.report.repository.ReportRepository;
import com.overlay.overlay.global.report.service.ReportService;
import com.overlay.overlay.post.repository.CommentRepository;
import com.overlay.overlay.post.repository.PostRepository;
import com.overlay.overlay.user.entity.User;
import com.overlay.overlay.user.repository.UserRepository;
import com.overlay.overlay.world.repository.WorldRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BasicReportServiceImpl implements ReportService {

  private final ReportRepository reportRepository;
  private final UserRepository userRepository;
  private final PostRepository postRepository;
  private final CommentRepository commentRepository;
  private final AvatarRepository avatarRepository;
  private final WorldRepository worldRepository;

  @Override
  @Transactional
  public void createReport(Long userId, ReportCreateRequest request) {
    log.info("[Report] 신고 접수 요청: userId={}, targetType={}, targetId={}",
        userId, request.targetType(), request.targetId());

    User user = userRepository.findById(userId)
        .orElseThrow(() -> new CustomException(ErrorCode.USER_NOT_FOUND));

    validateTargetExists(request.targetType(), request.targetId());

    Report report = Report.builder()
        .reporter(user)
        .targetType(request.targetType())
        .targetId(request.targetId())
        .reason(request.reason())
        .build();

    Report saved = reportRepository.save(report);

    log.info("[Report] 신고 접수 완료: reportId={}, userId={}", saved.getId(), userId);
  }

  private void validateTargetExists(com.overlay.overlay.global.report.entity.ReportTargetType targetType, Long targetId) {
    boolean exists = switch (targetType) {
      case POST -> postRepository.existsById(targetId);
      case COMMENT -> commentRepository.existsById(targetId);
      case AVATAR -> avatarRepository.existsById(targetId);
      case WORLD -> worldRepository.existsById(targetId);
    };

    if (!exists) {
      throw new CustomException(ErrorCode.INVALID_REPORT_TARGET);
    }
  }
}