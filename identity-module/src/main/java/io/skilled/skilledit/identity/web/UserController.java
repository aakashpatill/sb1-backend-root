package io.skilled.skilledit.identity.web;

import io.skilled.skilledit.identity.dto.UserResponse;
import io.skilled.skilledit.identity.service.InstructorApprovalService;
import io.skilled.skilledit.identity.web.api.UserApi;
import io.skilled.skilledit.security.AuthenticatedUser;
import io.skilled.skilledit.security.CurrentUser;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/users/me")
@RequiredArgsConstructor
public class UserController implements UserApi {

    private final InstructorApprovalService instructorApprovalService;

    @Override
    @PostMapping("/request-instructor")
    public ResponseEntity<UserResponse> requestInstructor(@CurrentUser AuthenticatedUser user) {
        return ResponseEntity.ok(instructorApprovalService.requestInstructor(user.userId()));
    }
}
