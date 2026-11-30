package de.monitor.web;

import de.monitor.monitoring.MonitorService;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

/**
 * REST API for managing subscriptions and reading their change history.
 */
@RestController
@RequestMapping("/api/subscriptions")
public class SubscriptionApiController {

    private final SubscriptionService subscriptionService;
    private final MonitorService monitorService;

    public SubscriptionApiController(SubscriptionService subscriptionService, MonitorService monitorService) {
        this.subscriptionService = subscriptionService;
        this.monitorService = monitorService;
    }

    @GetMapping
    public List<SubscriptionResponse> list() {
        return subscriptionService.findAll().stream().map(SubscriptionResponse::from).toList();
    }

    @GetMapping("/{id}")
    public SubscriptionResponse get(@PathVariable long id) {
        return SubscriptionResponse.from(subscriptionService.get(id));
    }

    @PostMapping
    public ResponseEntity<SubscriptionResponse> create(@Valid @RequestBody SubscriptionRequest request) {
        Subscription created = subscriptionService.create(request.toSettings());
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.getId()).toUri();
        return ResponseEntity.created(location).body(SubscriptionResponse.from(created));
    }

    @PutMapping("/{id}")
    public SubscriptionResponse update(@PathVariable long id, @Valid @RequestBody SubscriptionRequest request) {
        return SubscriptionResponse.from(subscriptionService.update(id, request.toSettings()));
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable long id) {
        subscriptionService.delete(id);
    }

    @GetMapping("/{id}/changes")
    public List<ChangeEventResponse> changes(@PathVariable long id) {
        return subscriptionService.history(id).stream().map(ChangeEventResponse::from).toList();
    }

    /** Checks the page right away instead of waiting for the next scheduled check. */
    @PostMapping("/{id}/check")
    public CheckResponse check(@PathVariable long id) {
        boolean changed = monitorService.check(id).isPresent();
        return new CheckResponse(changed, SubscriptionResponse.from(subscriptionService.get(id)));
    }
}
