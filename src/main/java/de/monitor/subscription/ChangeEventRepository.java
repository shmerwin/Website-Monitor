package de.monitor.subscription;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ChangeEventRepository extends JpaRepository<ChangeEvent, Long> {

    /** Change history of one subscription, newest first. */
    List<ChangeEvent> findBySubscriptionIdOrderByDetectedAtDesc(Long subscriptionId);
}
