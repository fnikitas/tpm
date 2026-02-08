package com.example.parser.repo;

// Репозиторий для выборок и фильтрации снапшотов.
import com.example.parser.model.ProductSnapshot;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface ProductSnapshotRepository extends JpaRepository<ProductSnapshot, Long>, JpaSpecificationExecutor<ProductSnapshot> {
}
