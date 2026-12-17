package ru.ulstu.tracker.tasks;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StatusChangeRepository extends JpaRepository<StatusChange, Long> {

    List<StatusChange> findByTaskIdOrderByChangedAtAsc(Long taskId);

    List<StatusChange> findByTaskProjectIdOrderByChangedAtAscIdAsc(Long projectId);
}
