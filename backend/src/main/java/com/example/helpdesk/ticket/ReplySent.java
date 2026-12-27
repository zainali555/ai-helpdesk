package com.example.helpdesk.ticket;

/**
 * Published in the transaction that saves the reply.
 * @param suggestionId the AI suggestion whose draft the agent started from, or null
 */
public record ReplySent(Long ticketId, Long suggestionId, String body) {
}
