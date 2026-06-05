package com.medimeal.backend.domain.auth.service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import jakarta.mail.internet.MimeMessage;

@Service
public class EmailVerificationService {

	private final JavaMailSender mailSender;
	private final String verifyUri;

	public EmailVerificationService(
		JavaMailSender mailSender,
		@Value("${backend.verify-uri}") String verifyUri
	) {
		this.mailSender = mailSender;
		this.verifyUri = verifyUri;
	}

	public void sendVerificationEmail(String to, String token) {
		try {
			MimeMessage mimeMessage = mailSender.createMimeMessage();
			MimeMessageHelper helper = new MimeMessageHelper(mimeMessage, "UTF-8");
			helper.setFrom("wise7hanho48@gmail.com");
			helper.setTo(to);
			helper.setSubject("[MediMeal] 이메일 인증을 완료해주세요");

			String link = verifyUri + "?token=" + token;
			String html = "<div style='font-family:sans-serif;max-width:480px;margin:0 auto;'>"
				+ "<h2 style='color:#2d6a4f;'>MediMeal 이메일 인증</h2>"
				+ "<p>안녕하세요, MediMeal입니다.</p>"
				+ "<p>아래 버튼을 클릭하면 회원가입이 완료됩니다.</p>"
				+ "<a href='" + link + "' style='display:inline-block;margin:16px 0;padding:12px 24px;"
				+ "background:#2d6a4f;color:#fff;text-decoration:none;border-radius:6px;font-size:16px;'>"
				+ "이메일 인증하기</a>"
				+ "<p style='color:#888;font-size:13px;'>링크는 24시간 동안 유효합니다.<br>"
				+ "본인이 요청하지 않은 경우 이 메일을 무시해주세요.</p>"
				+ "</div>";

			helper.setText(html, true);
			mailSender.send(mimeMessage);
		} catch (jakarta.mail.MessagingException e) {
			throw new RuntimeException("이메일 발송 중 오류가 발생했습니다.", e);
		}
	}
}
