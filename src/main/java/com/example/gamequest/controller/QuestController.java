package com.example.gamequest.controller;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import com.example.gamequest.dto.QuestDtos.*;
import com.example.gamequest.entity.QuestDifficulty;
import com.example.gamequest.service.QuestService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@Tag(name = "Quests")
@RestController
@RequestMapping("/api/quests")
public class QuestController {
    private final QuestService quests;

    public QuestController(QuestService quests) {
        this.quests = quests;
    }

    @Operation(summary = "P1 · Publish a quest", security = @SecurityRequirement(name = "bearerAuth"))
    @ResponseStatus(HttpStatus.CREATED)
    @PostMapping
    public ResponseEntity<QuestResponse> create(@Valid @RequestBody QuestRequest request) {
        var quest = quests.create(request);
        return ResponseEntity.created(URI.create("/api/quests/" + quest.id())).body(quest);
    }

    @Operation(summary = "P2 · List quests by optional difficulty")
    @GetMapping
    public List<QuestResponse> list(@RequestParam(required = false) QuestDifficulty difficulty) {
        return quests.list(difficulty);
    }

    @Operation(summary = "P3 · Read one quest")
    @GetMapping("/{id}")
    public QuestResponse get(@PathVariable Long id) {
        return quests.get(id);
    }

    @Operation(summary = "P4 · Update a quest", security = @SecurityRequirement(name = "bearerAuth"))
    @PutMapping("/{id}")
    public QuestResponse update(@PathVariable Long id, @Valid @RequestBody QuestRequest request) {
        return quests.update(id, request);
    }

    @Operation(summary = "P5 · Delete an empty quest", security = @SecurityRequirement(name = "bearerAuth"))
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        quests.delete(id);
    }
}
