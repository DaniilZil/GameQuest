package com.example.gamequest.controller;

import com.example.gamequest.dto.QuestDtos.*;
import com.example.gamequest.entity.QuestDifficulty;
import com.example.gamequest.service.QuestService;
import jakarta.validation.Valid;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/quests")
public class QuestController {
    private final QuestService quests;

    public QuestController(QuestService quests) {
        this.quests = quests;
    }

    @PostMapping
    public ResponseEntity<QuestResponse> create(@Valid @RequestBody QuestRequest request) {
        var quest = quests.create(request);
        return ResponseEntity.created(URI.create("/api/quests/" + quest.id())).body(quest);
    }

    @GetMapping
    public List<QuestResponse> list(@RequestParam(required = false) QuestDifficulty difficulty) {
        return quests.list(difficulty);
    }

    @GetMapping("/{id}")
    public QuestResponse get(@PathVariable Long id) {
        return quests.get(id);
    }

    @PutMapping("/{id}")
    public QuestResponse update(@PathVariable Long id, @Valid @RequestBody QuestRequest request) {
        return quests.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        quests.delete(id);
    }
}
