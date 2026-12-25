package com.example.helpdesk.auth;

import org.springframework.security.core.authority.AuthorityUtils;

/** The principal kept in the session. Spring Security clears its password hash after login. */
public class LoggedInUser extends org.springframework.security.core.userdetails.User {

	private final Long id;

	private final String displayName;

	private final Role role;

	LoggedInUser(User user) {
		super(user.getEmail(), user.getPasswordHash(), AuthorityUtils.createAuthorityList("ROLE_" + user.getRole()));
		this.id = user.getId();
		this.displayName = user.getDisplayName();
		this.role = user.getRole();
	}

	public Long getId() {
		return id;
	}

	public String getDisplayName() {
		return displayName;
	}

	public Role getRole() {
		return role;
	}

}
