package com.overlay.overlay.global.mail;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

  private final JavaMailSender mailSender;

  public void sendVerificationEmail(String to, String code) {
    SimpleMailMessage message = new SimpleMailMessage();
    message.setTo(to);
    message.setSubject("[Overlay] 이메일 인증 코드");
    message.setText(
        "Overlay에 가입해주셔서 감사합니다.\n\n" +
            "아래 인증 코드를 입력해주세요.\n\n" +
            code + "\n\n" +
            "본인이 요청하지 않았다면 이 메일을 무시하셔도 됩니다."
    );

    mailSender.send(message);

    log.info("[Mail] 인증 코드 발송 완료: to={}", to);
  }
}