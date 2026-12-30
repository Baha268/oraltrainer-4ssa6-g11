package com.oraltrainer.classroomservice.clientfeign;

import com.oraltrainer.classroomservice.dto.UtilisateurDto;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/**
 * Client OpenFeign pour récupérer les profils formateurs et apprenants depuis user-service.
 */
@FeignClient(name = "user-service", fallbackFactory = UserClientFallback.class)
public interface UserClient {

    @GetMapping("/api/users/{id}")
    UtilisateurDto getUserById(@PathVariable("id") Long id);
}
