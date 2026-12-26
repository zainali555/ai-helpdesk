package com.example.helpdesk.ticket;

/** The ticket is not in a state that allows this change. */
class TicketConflictException extends RuntimeException {

	TicketConflictException(String message) {
		super(message);
	}

}
