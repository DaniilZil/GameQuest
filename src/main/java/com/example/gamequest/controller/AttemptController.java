package com.example.gamequest.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.example.gamequest.dto.AttemptDtos.*;
import com.example.gamequest.dto.AuthDtos.Account;
import com.example.gamequest.service.AttemptService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@Tag(name = "Attempts")
@RestController
@RequestMapping("/api")
public class AttemptController {
    private final AttemptService attempts;

    public AttemptController(AttemptService attempts) {
        this.attempts = attempts;
    }

    @Operation(summary = "C1 · Record an attempt", security = @SecurityRequirement(name = "bearerAuth"))
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping("/quests/{id}/attempts")
    public ResponseEntity<AttemptResponse> create(@PathVariable Long id, @AuthenticationPrincipal Account actor,
                                                 @Valid @RequestBody AttemptRequest request) {
        var attempt = attempts.create(id, actor, request);
        return ResponseEntity.created(URI.create("/api/attempts/" + attempt.id())).body(attempt);
    }

    @Operation(summary = "C2 · List attempts for a quest")
    @GetMapping("/quests/{id}/attempts")
    public List<AttemptResponse> forQuest(@PathVariable Long id) {
        return attempts.forQuest(id);
    }

    @Operation(summary = "C3 · List my attempts", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/attempts/mine")
    public List<AttemptResponse> mine(@AuthenticationPrincipal Account actor) {
        return attempts.mine(actor);
    }

    @Operation(summary = "C4 · Read an attempt as owner or admin", security = @SecurityRequirement(name = "bearerAuth"))
    @GetMapping("/attempts/{id}")
    public AttemptResponse get(@PathVariable Long id, @AuthenticationPrincipal Account actor) {
        return attempts.get(id, actor);
    }

    @Operation(summary = "C5 · Edit my attempt", security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/attempts/{id}")
    public AttemptResponse update(@PathVariable Long id, @AuthenticationPrincipal Account actor,
                                  @Valid @RequestBody AttemptRequest request) {
        return attempts.update(id, actor, request);
    }

    @Operation(summary = "C6 · Delete an attempt as owner or admin", security = @SecurityRequirement(name = "bearerAuth"))
    @DeleteMapping("/attempts/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id, @AuthenticationPrincipal Account actor) {
        attempts.delete(id, actor);
    }
}
