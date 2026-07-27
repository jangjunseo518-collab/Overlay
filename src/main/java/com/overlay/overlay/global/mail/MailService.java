package com.overlay.overlay.global.mail;

import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class MailService {

  @Value("${sendgrid.api-key}")
  private String apiKey;

  @Value("${sendgrid.from-email}")
  private String fromEmail;

  public void sendVerificationEmail(String to, String code) {
    Email from = new Email(fromEmail, "Overlay");
    Email toEmail = new Email(to);
    String subject = "[Overlay] 이메일 인증 코드";

    Content content = new Content(
        "text/plain",
        "Overlay에 가입해주셔서 감사합니다.\n\n" +
            "아래 인증 코드를 입력해주세요.\n\n" +
            code + "\n\n" +
            "본인이 요청하지 않았다면 이 메일을 무시하셔도 됩니다."
    );

    Mail mail = new Mail(from, subject, toEmail, content);

    SendGrid sg = new SendGrid(apiKey);
    Request request = new Request();

    try {
      request.setMethod(Method.POST);
      request.setEndpoint("mail/send");
      request.setBody(mail.build());

      Response response = sg.api(request);

      log.info("[SendGrid] 메일 발송 완료: to={}, statusCode={}", to, response.getStatusCode());

      if (response.getStatusCode() >= 400) {
        log.error("[SendGrid] 메일 발송 실패 응답: {}", response.getBody());
        throw new IllegalStateException("이메일 발송에 실패했습니다.");
      }
    } catch (Exception e) {
      log.error("[SendGrid] 메일 발송 실패", e);
      throw new IllegalStateException("이메일 발송 중 오류가 발생했습니다.", e);
    }
  }
}