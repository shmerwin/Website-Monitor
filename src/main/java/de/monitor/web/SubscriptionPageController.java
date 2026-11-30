package de.monitor.web;

import de.monitor.comparison.ComparisonMode;
import de.monitor.monitoring.MonitorService;
import de.monitor.subscription.Subscription;
import de.monitor.subscription.SubscriptionNotFoundException;
import de.monitor.subscription.SubscriptionService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Server-rendered web UI (Thymeleaf). Uses plain HTML forms and the Post/Redirect/Get pattern, so
 * it works without any JavaScript.
 */
@Controller
public class SubscriptionPageController {

    private final SubscriptionService subscriptionService;
    private final MonitorService monitorService;

    public SubscriptionPageController(SubscriptionService subscriptionService, MonitorService monitorService) {
        this.subscriptionService = subscriptionService;
        this.monitorService = monitorService;
    }

    @ModelAttribute("comparisonModes")
    ComparisonMode[] comparisonModes() {
        return ComparisonMode.values();
    }

    @GetMapping("/")
    public String dashboard(Model model) {
        model.addAttribute("subscriptions", subscriptionService.findAll());
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", new SubscriptionRequest());
        }
        return "subscriptions/list";
    }

    @PostMapping("/subscriptions")
    public String create(@Valid @ModelAttribute("form") SubscriptionRequest form, BindingResult result,
                         Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("subscriptions", subscriptionService.findAll());
            return "subscriptions/list";
        }
        Subscription created = subscriptionService.create(form.toSettings());
        redirect.addFlashAttribute("message", "Now watching \"" + created.getName() + "\".");
        return "redirect:/";
    }

    @GetMapping("/subscriptions/{id}")
    public String detail(@PathVariable long id, Model model) {
        Subscription subscription = subscriptionService.get(id);
        model.addAttribute("subscription", subscription);
        model.addAttribute("changes", subscriptionService.history(id));
        if (!model.containsAttribute("form")) {
            model.addAttribute("form", SubscriptionRequest.from(subscription));
        }
        return "subscriptions/detail";
    }

    @PostMapping("/subscriptions/{id}")
    public String update(@PathVariable long id, @Valid @ModelAttribute("form") SubscriptionRequest form,
                         BindingResult result, Model model, RedirectAttributes redirect) {
        if (result.hasErrors()) {
            model.addAttribute("subscription", subscriptionService.get(id));
            model.addAttribute("changes", subscriptionService.history(id));
            return "subscriptions/detail";
        }
        subscriptionService.update(id, form.toSettings());
        redirect.addFlashAttribute("message", "Settings saved.");
        return "redirect:/subscriptions/" + id;
    }

    @PostMapping("/subscriptions/{id}/check")
    public String checkNow(@PathVariable long id, RedirectAttributes redirect) {
        boolean changed = monitorService.check(id).isPresent();
        Subscription subscription = subscriptionService.get(id);
        String message;
        if (subscription.getLastError() != null) {
            message = "Check failed: " + subscription.getLastError();
        } else if (changed) {
            message = "Change detected.";
        } else {
            message = "No change since the last check.";
        }
        redirect.addFlashAttribute("message", message);
        return "redirect:/subscriptions/" + id;
    }

    @PostMapping("/subscriptions/{id}/delete")
    public String delete(@PathVariable long id, RedirectAttributes redirect) {
        String name = subscriptionService.get(id).getName();
        subscriptionService.delete(id);
        redirect.addFlashAttribute("message", "Stopped watching \"" + name + "\".");
        return "redirect:/";
    }

    @ExceptionHandler(SubscriptionNotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound() {
        return "error/404";
    }
}
