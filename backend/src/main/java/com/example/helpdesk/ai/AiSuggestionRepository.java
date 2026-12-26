package com.example.helpdesk.ai;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

interface AiSuggestionRepository extends JpaRepository<AiSuggestion, Long> {

	Optional<AiSuggestion> findFirstByStatusOrderById(AiSuggestion.Status status);

	Optional<AiSuggestion> findFirstByTicketIdOrderByIdDesc(Long ticketId);

}
