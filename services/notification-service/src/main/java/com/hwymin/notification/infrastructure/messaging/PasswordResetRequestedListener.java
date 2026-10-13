package com.hwymin.notification.infrastructure.messaging;

import com.hwymin.messaging.event.EventCodec;
import com.hwymin.messaging.event.EventEnvelope;
import com.hwymin.notification.application.command.SendOtpEmailCommand;
import com.hwymin.notification.application.usecase.SendOtpEmailUseCase;
import com.hwymin.notification.infrastructure.messaging.dto.PasswordResetRequested;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
class PasswordResetRequestedListener {

	static final String TOPIC = "user.passwordreset.requested.v1";

	private final EventCodec codec;
	private final SendOtpEmailUseCase sendEmail;

	PasswordResetRequestedListener(EventCodec codec, SendOtpEmailUseCase sendEmail) {
		this.codec = codec;
		this.sendEmail = sendEmail;
	}

	@KafkaListener(topics = TOPIC, groupId = "notification-service")
	void onMessage(String message) {
		EventEnvelope envelope = codec.fromJson(message);
		PasswordResetRequested event = codec.payloadAs(envelope, PasswordResetRequested.class);
		sendEmail.sendPasswordReset(new SendOtpEmailCommand(envelope.eventId(), event.email(), event.otp(),
				event.expiresAt()));
	}
}
