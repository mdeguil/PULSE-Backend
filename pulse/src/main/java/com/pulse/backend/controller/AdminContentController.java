package com.pulse.backend.controller;

import com.pulse.backend.auth.client.AuthenticatedUser;
import com.pulse.backend.auth.client.Role;
import com.pulse.backend.dto.AdminContentRequest;
import com.pulse.backend.dto.AdminContentResponse;
import com.pulse.backend.security.RequiresRole;
import com.pulse.backend.service.AdminContentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Content administration (US-ADM-04, SHOULD): {@code FUNCTIONAL_ADMIN} only (RG-ADM-01). */
@RestController
@RequestMapping("/api/v1/admin/contents")
@RequiresRole(Role.FUNCTIONAL_ADMIN)
@RequiredArgsConstructor
public class AdminContentController {

    private final AdminContentService adminContentService;

    @GetMapping
    public List<AdminContentResponse> list() {
        return adminContentService.list();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminContentResponse create(AuthenticatedUser admin, @Valid @RequestBody AdminContentRequest request) {
        return adminContentService.create(admin.userId(), request);
    }

    @PutMapping("/{contentId}")
    public AdminContentResponse update(@PathVariable String contentId,
                                       @Valid @RequestBody AdminContentRequest request) {
        return adminContentService.update(contentId, request);
    }
}
