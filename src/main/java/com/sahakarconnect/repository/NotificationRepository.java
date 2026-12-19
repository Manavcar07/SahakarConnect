
package com.sahakarconnect.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.sahakarconnect.entity.Notification;

public interface NotificationRepository
        extends JpaRepository<Notification, Long> {

    List<Notification> findByRecipientIdOrderByCreatedAtDesc(
            Long recipientId
    );

    List<Notification> findByRecipientIdAndIsReadFalseOrderByCreatedAtDesc(
            Long recipientId
    );

    Optional<Notification> findByIdAndRecipientId(
            Long id,
            Long recipientId
    );

    long countByRecipientIdAndIsReadFalse(Long recipientId);
}
