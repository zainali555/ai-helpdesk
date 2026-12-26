package com.example.helpdesk.ticket;

import java.util.List;
import java.util.Optional;

import org.springframework.data.domain.Limit;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface TicketRepository extends JpaRepository<Ticket, Long> {

	@EntityGraph(attributePaths = "assignedTo")
	List<Ticket> findByCreatedByIdOrderByIdDesc(Long userId);

	Optional<Ticket> findByIdAndCreatedById(Long id, Long userId);

	/** Tickets without a priority come first, because any of them could be urgent. */
	@Query("""
			select t from Ticket t join fetch t.createdBy left join fetch t.assignedTo
			where t.status <> Status.RESOLVED
			order by case t.priority
				when Priority.URGENT then 1
				when Priority.HIGH then 2
				when Priority.MEDIUM then 3
				when Priority.LOW then 4
				else 0 end, t.id
			""")
	List<Ticket> findActive();

	@EntityGraph(attributePaths = { "createdBy", "assignedTo" })
	List<Ticket> findByStatusOrderByResolvedAtDesc(Status status, Limit limit);

}
