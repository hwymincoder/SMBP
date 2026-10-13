package com.hwymin.notification.application.usecase;

import com.hwymin.messaging.inbox.InboxGuard;
import com.hwymin.notification.application.command.SendOtpEmailCommand;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.MailSender;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Gửi email chứa OTP do user-service phát: xác minh email lúc đăng ký và đặt lại mật khẩu. */
@Service
public class SendOtpEmailUseCase {

	/** Tên consumer trong consumed_event; đừng đổi giá trị cũ, nếu không event đã xử lý sẽ bị gửi lại. */
	static final String VERIFICATION_CONSUMER = "notification.email.verification-requested";
	static final String PASSWORD_RESET_CONSUMER = "notification.email.password-reset-requested";

	private static final DateTimeFormatter EXPIRES_AT = DateTimeFormatter.ofPattern("HH:mm dd/MM/yyyy")
		.withZone(ZoneId.of("Asia/Ho_Chi_Minh"));

	private final InboxGuard inbox;
	private final MailSender mail;
	private final String from;

	SendOtpEmailUseCase(InboxGuard inbox, MailSender mail, @Value("${notification.mail.from}") String from) {
		this.inbox = inbox;
		this.mail = mail;
		this.from = from;
	}

	@Transactional
	public void sendVerification(SendOtpEmailCommand command) {
		send(command, VERIFICATION_CONSUMER, "Mã xác minh email SMBP", "Mã xác minh của bạn là",
				"Nếu bạn không đăng ký tài khoản, hãy bỏ qua email này.");
	}

	@Transactional
	public void sendPasswordReset(SendOtpEmailCommand command) {
		send(command, PASSWORD_RESET_CONSUMER, "Mã đặt lại mật khẩu SMBP", "Mã đặt lại mật khẩu của bạn là",
				"Nếu bạn không yêu cầu đặt lại mật khẩu, hãy bỏ qua email này; mật khẩu hiện tại vẫn giữ nguyên.");
	}

	/**
	 * Gửi email trong cùng transaction với dòng consumed_event: gửi lỗi thì dòng inbox bị rollback và Kafka giao lại.
	 * Hiếm khi commit lỗi SAU khi đã gửi thì user nhận 2 email cùng mã - chấp nhận được, không mất email nào.
	 */
	private void send(SendOtpEmailCommand command, String consumer, String subject, String intro, String footer) {
		if (!inbox.firstTime(command.eventId(), consumer)) {
			return;
		}
		SimpleMailMessage message = new SimpleMailMessage();
		message.setFrom(from);
		message.setTo(command.email());
		message.setSubject(subject);
		message.setText("""
				%s: %s

				Mã hết hạn lúc %s.
				%s
				""".formatted(intro, command.otp(), EXPIRES_AT.format(command.expiresAt()), footer));
		mail.send(message);
	}
}
