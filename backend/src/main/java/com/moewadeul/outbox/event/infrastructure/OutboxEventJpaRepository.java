package com.moewadeul.outbox.event.infrastructure;

import com.moewadeul.outbox.event.domain.OutboxEvent;
import com.moewadeul.outbox.event.domain.OutboxEventRepository;
import org.springframework.data.jpa.repository.JpaRepository;

public interface OutboxEventJpaRepository extends JpaRepository<OutboxEvent, Long>, OutboxEventRepository {}
