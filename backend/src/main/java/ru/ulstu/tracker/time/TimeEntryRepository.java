package ru.ulstu.tracker.time;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TimeEntryRepository extends JpaRepository<TimeEntry, Long> {

    List<TimeEntry> findByTaskIdOrderByWorkDateDescIdDesc(Long taskId);

    List<TimeEntry> findByTaskProjectId(Long projectId);
}
