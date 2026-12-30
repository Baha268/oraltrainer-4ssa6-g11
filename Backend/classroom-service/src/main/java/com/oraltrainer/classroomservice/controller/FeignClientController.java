package com.oraltrainer.classroomservice.controller;

import com.oraltrainer.classroomservice.clientfeign.ContentClient;
import com.oraltrainer.classroomservice.clientfeign.ProgressClient;
import com.oraltrainer.classroomservice.clientfeign.UserClient;
import com.oraltrainer.classroomservice.dto.ProgressSummaryDto;
import com.oraltrainer.classroomservice.dto.SujetOralDto;
import com.oraltrainer.classroomservice.dto.UtilisateurDto;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping(value = "/api/classes/feign", produces = MediaType.APPLICATION_JSON_VALUE)
@Tag(name = "OpenFeign Clients", description = "Appels directs aux méthodes OpenFeign (retour JSON)")
public class FeignClientController {

    private final ProgressClient progressClient;
    private final ContentClient contentClient;
    private final UserClient userClient;

    public FeignClientController(
            ProgressClient progressClient,
            ContentClient contentClient,
            UserClient userClient
    ) {
        this.progressClient = progressClient;
        this.contentClient = contentClient;
        this.userClient = userClient;
    }

    @GetMapping("/progress/summary")
    @Operation(summary = "Appeler progress-service : agréger les progressions en JSON via OpenFeign")
    public List<ProgressSummaryDto> getProgressSummary(@RequestParam List<Long> userIds) {
        return progressClient.getProgressSummary(userIds);
    }

    @GetMapping("/subjects/{id}")
    @Operation(summary = "Appeler content-service : récupérer un sujet oral en JSON via OpenFeign")
    public SujetOralDto getSubject(@PathVariable Long id) {
        return contentClient.getSubjectById(id);
    }

    @GetMapping("/users/{id}")
    @Operation(summary = "Appeler user-service : récupérer un utilisateur en JSON via OpenFeign")
    public UtilisateurDto getUser(@PathVariable Long id) {
        return userClient.getUserById(id);
    }
}
