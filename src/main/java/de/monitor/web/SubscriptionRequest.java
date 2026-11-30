package de.monitor.web;

import de.monitor.comparison.ComparisonMode;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionSettings;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import org.hibernate.validator.constraints.URL;

/**
 * Input for creating or updating a subscription, used both as JSON body of the REST API and as
 * form object of the web UI (which is why it is a mutable class and not a record).
 */
public class SubscriptionRequest {

    /** One week; checking less often than that makes little sense for a change monitor. */
    static final int MAX_INTERVAL_MINUTES = 7 * 24 * 60;

    @NotBlank
    @Size(max = 100)
    private String name;

    @NotBlank
    @Size(max = 2048)
    @URL
    @Pattern(regexp = "(?i)https?://.*", message = "must start with http:// or https://")
    private String url;

    @NotNull
    @Min(1)
    @Max(MAX_INTERVAL_MINUTES)
    private Integer checkIntervalMinutes = 60;

    @NotNull
    private ComparisonMode comparisonMode = ComparisonMode.TEXT;

    public static SubscriptionRequest from(Subscription subscription) {
        SubscriptionRequest request = new SubscriptionRequest();
        request.setName(subscription.getName());
        request.setUrl(subscription.getUrl());
        request.setCheckIntervalMinutes(subscription.getCheckIntervalMinutes());
        request.setComparisonMode(subscription.getComparisonMode());
        return request;
    }

    public SubscriptionSettings toSettings() {
        return new SubscriptionSettings(name.strip(), url.strip(), checkIntervalMinutes, comparisonMode);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Integer getCheckIntervalMinutes() {
        return checkIntervalMinutes;
    }

    public void setCheckIntervalMinutes(Integer checkIntervalMinutes) {
        this.checkIntervalMinutes = checkIntervalMinutes;
    }

    public ComparisonMode getComparisonMode() {
        return comparisonMode;
    }

    public void setComparisonMode(ComparisonMode comparisonMode) {
        this.comparisonMode = comparisonMode;
    }
}
