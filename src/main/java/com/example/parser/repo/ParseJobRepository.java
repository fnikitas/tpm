package com.example.parser.repo;

// Репозиторий для сохранения и чтения задач парсинга.
import com.example.parser.model.ParseJob;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ParseJobRepository extends JpaRepository<ParseJob, UUID> {
}
