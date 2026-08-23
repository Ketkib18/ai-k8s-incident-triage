package com.triage.controller;

import com.triage.model.Incident;
import com.triage.model.IncidentRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentRepository repo;

    public IncidentController(IncidentRepository repo) {
        this.repo = repo;
    }

    @GetMapping
    public List<Incident> getAll() { return repo.findAll(); }

    @GetMapping("/{id}")
    public Incident getOne(@PathVariable Long id) {
        return repo.findById(id).orElseThrow();
    }
}
