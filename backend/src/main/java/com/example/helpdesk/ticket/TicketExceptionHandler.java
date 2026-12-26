package com.example.helpdesk.ticket;

import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
class TicketExceptionHandler {

	static final String CHANGED = "Someone else changed this ticket. Check the latest version and try again.";

	@ExceptionHandler
	ProblemDetail handle(TicketConflictException conflict) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, conflict.getMessage());
	}

	/** Two agents saved at the same moment and the other one was first. */
	@ExceptionHandler
	ProblemDetail handle(OptimisticLockingFailureException conflict) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, CHANGED);
	}

}
