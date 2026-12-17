package ru.ulstu.tracker.time;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class TimeController {

    private final TimeEntryService timeService;

    public TimeController(TimeEntryService timeService) {
        this.timeService = timeService;
    }

    @GetMapping("/tasks/{taskId}/time")
    public TimeSummaryResponse list(Authentication authentication, @PathVariable Long taskId) {
        return timeService.list(authentication.getName(), taskId);
    }

    @PostMapping("/tasks/{taskId}/time")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeEntryResponse add(Authentication authentication, @PathVariable Long taskId,
            @Valid @RequestBody TimeRequest request) {
        return timeService.add(authentication.getName(), taskId, request);
    }

    @DeleteMapping("/time/{entryId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication authentication, @PathVariable Long entryId) {
        timeService.delete(authentication.getName(), entryId);
    }
}
