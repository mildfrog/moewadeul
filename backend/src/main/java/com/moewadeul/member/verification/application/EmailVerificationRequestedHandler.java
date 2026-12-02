package com.moewadeul.member.verification.application;

import com.moewadeul.common.mail.MailSender;
import com.moewadeul.common.transaction.OutsideTransaction;
import com.moewadeul.member.verification.domain.EmailVerificationEvents;
import com.moewadeul.member.verification.domain.EmailVerificationMailFactory;
import com.moewadeul.member.verification.domain.IssuedVerification;
import com.moewadeul.outbox.event.domain.OutboxEventHandler;
import com.moewadeul.outbox.event.domain.OutboxLane;
import com.moewadeul.outbox.event.domain.OutboxMessage;
import java.util.Optional;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

@Component
@RequiredArgsConstructor
class EmailVerificationRequestedHandler implements OutboxEventHandler {

    private final EmailVerificationIssuer emailVerificationIssuer;
    private final MailSender mailSender;
    private final JsonMapper jsonMapper;

    @Override
    public Set<String> eventTypes() {
        return Set.of(EmailVerificationEvents.EVENT_TYPE);
    }

    @Override
    public OutboxLane lane() {
        return OutboxLane.MAIL;
    }

    @Override
    public void handle(OutboxMessage message) {
        OutsideTransaction.require("메일 서버 응답을 기다리는 동안 DB 커넥션을 쥐면 안 된다.");
        EmailVerificationEvents.Payload payload = parse(message);
        Optional<IssuedVerification> issued =
                emailVerificationIssuer.issueFor(message.aggregateId(), payload.requestIp(), message.eventId());
        issued.ifPresent(this::sendMail);
    }

    private void sendMail(IssuedVerification issued) {
        mailSender.send(EmailVerificationMailFactory.create(issued.email(), issued.code()));
    }

    private EmailVerificationEvents.Payload parse(OutboxMessage message) {
        try {
            EmailVerificationEvents.Payload payload =
                    jsonMapper.readValue(message.payload(), EmailVerificationEvents.Payload.class);
            if (payload == null) {
                throw new IllegalArgumentException("이메일 인증 이벤트 payload가 비어 있습니다. eventId=" + message.eventId());
            }
            return payload;
        } catch (JacksonException e) {
            throw new IllegalArgumentException("이메일 인증 이벤트 payload를 읽을 수 없습니다. eventId=" + message.eventId());
        }
    }
}
