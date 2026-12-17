package ru.ulstu.tracker.reports;

import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/projects/{projectId}/reports")
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/status")
    public StatusReport status(Authentication authentication, @PathVariable Long projectId) {
        return reportService.status(authentication.getName(), projectId);
    }

    @GetMapping("/burndown")
    public BurndownReport burndown(Authentication authentication, @PathVariable Long projectId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.burndown(authentication.getName(), projectId, from, to);
    }

    @GetMapping("/plan-fact")
    public PlanFactReport planFact(Authentication authentication, @PathVariable Long projectId) {
        return reportService.planFact(authentication.getName(), projectId);
    }
}
