package com.example.gamequest.controller;

import com.example.gamequest.dto.AttemptDtos.*;
import com.example.gamequest.dto.AuthDtos.Account;
import com.example.gamequest.service.AttemptService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
public class AttemptController {
    private final AttemptService attempts;

    public AttemptController(AttemptService attempts) {
        this.attempts = attempts;
    }

    @PostMapping("/quests/{id}/attempts")
    public ResponseEntity<AttemptResponse> create(@PathVariable Long id, @AuthenticationPrincipal Account actor,
                                                 @Valid @RequestBody AttemptRequest request) {
        var attempt = attempts.create(id, actor, request);
        return ResponseEntity.created(URI.create("/api/attempts/" + attempt.id())).body(attempt);
    }

    @GetMapping("/quests/{id}/attempts")
    public List<AttemptResponse> forQuest(@PathVariable Long id) {
        return attempts.forQuest(id);
    }

    @GetMapping("/attempts/mine")
    public List<AttemptResponse> mine(@AuthenticationPrincipal Account actor) {
        return attempts.mine(actor);
    }

    @GetMapping("/attempts/{id}")
    public AttemptResponse get(@PathVariable Long id, @AuthenticationPrincipal Account actor) {
        return attempts.get(id, actor);
    }

    @PutMapping("/attempts/{id}")
    public AttemptResponse update(@PathVariable Long id, @AuthenticationPrincipal Account actor,
                                  @Valid @RequestBody AttemptRequest request) {
        return attempts.update(id, actor, request);
    }

    @DeleteMapping("/attempts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Account actor) {
        attempts.delete(id, actor);
    }
}
