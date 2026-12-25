package com.example.helpdesk.auth;

import java.util.List;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login and logout themselves are handled by the filters set up in {@link SecurityConfig}. */
@RestController
class AuthController {

	private final UserRepository users;

	AuthController(UserRepository users) {
		this.users = users;
	}

	@GetMapping("/api/auth/me")
	CurrentUser me(@AuthenticationPrincipal LoggedInUser user) {
		return new CurrentUser(user.getId(), user.getUsername(), user.getDisplayName(), user.getRole());
	}

	@GetMapping("/api/agents")
	List<Agent> agents() {
		return users.findByRoleOrderByDisplayName(Role.AGENT)
			.stream()
			.map(user -> new Agent(user.getId(), user.getDisplayName()))
			.toList();
	}

	record CurrentUser(Long id, String email, String displayName, Role role) {
	}

	record Agent(Long id, String displayName) {
	}

}
