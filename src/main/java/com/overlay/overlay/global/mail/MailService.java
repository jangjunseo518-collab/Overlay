package com.overlay.overlay.global.mail;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailException;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

/**
 * SMTP(Brevo 등)로 인증 메일을 보낸다.
 * 메일 서비스를 바꿀 때는 코드 수정 없이 spring.mail.* 설정(환경변수)만 바꾸면 된다.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

  private final JavaMailSender mailSender;

  @Value("${app.mail.from}")
  private String fromEmail;

  public void sendVerificationEmail(String to, String code) {
    SimpleMailMessage message = new SimpleMailMessage();
    message.setFrom("Overlay <" + fromEmail + ">");
    message.setTo(to);
    message.setSubject("[Overlay] 이메일 인증 코드");
    message.setText(
        "Overlay에 가입해주셔서 감사합니다.\n\n" +
            "아래 인증 코드를 입력해주세요.\n\n" +
            code + "\n\n" +
            "본인이 요청하지 않았다면 이 메일을 무시하셔도 됩니다."
    );

    try {
      mailSender.send(message);
      log.info("[Mail] 인증 메일 발송 완료: to={}", to);
    } catch (MailException e) {
      log.error("[Mail] 인증 메일 발송 실패: to={}", to, e);
      throw new IllegalStateException("이메일 발송 중 오류가 발생했습니다.", e);
    }
  }
}
