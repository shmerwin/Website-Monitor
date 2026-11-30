package de.monitor.subscription;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.Instant;
import java.util.List;

public interface SubscriptionRepository extends JpaRepository<Subscription, Long> {

    /**
     * Ids of all subscriptions whose next check is due, most overdue first. Only the ids are
     * loaded, so the (potentially large) stored page content is not read on every scheduler run.
     */
    @Query("select s.id from Subscription s where s.nextCheckAt <= :now order by s.nextCheckAt")
    List<Long> findIdsDueAt(Instant now);
}
