package com.example.parser.repo;

// Репозиторий для работы с источниками товаров.
import com.example.parser.model.ProductSource;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductSourceRepository extends JpaRepository<ProductSource, Long> {

    Optional<ProductSource> findByUrl(String url);

    List<ProductSource> findByActiveTrue();
}
