package com.example.parser.service;

// Сервис выборки результатов с фильтрацией, сортировкой и пагинацией.
import com.example.parser.dto.responses.AnswerItemResponse;
import com.example.parser.model.ProductSnapshot;
import com.example.parser.model.ProductSource;
import com.example.parser.model.enums.SnapshotStatus;
import com.example.parser.repo.ProductSnapshotRepository;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

@Service
public class AnswerService {

    private final ProductSnapshotRepository productSnapshotRepository;
    private final SnapshotMapper snapshotMapper;

    public AnswerService(ProductSnapshotRepository productSnapshotRepository, SnapshotMapper snapshotMapper) {
        this.productSnapshotRepository = productSnapshotRepository;
        this.snapshotMapper = snapshotMapper;
    }

    public Page<AnswerItemResponse> findAnswers(Pageable pageable,
                                                SnapshotStatus status,
                                                BigDecimal minPrice,
                                                BigDecimal maxPrice,
                                                String sourceContains,
                                                String mode) {
        if ("parallel".equalsIgnoreCase(mode)) {
            return findAnswersParallel(pageable, status, minPrice, maxPrice, sourceContains);
        }

        Specification<ProductSnapshot> specification = (root, query, criteriaBuilder) -> {
            List<Predicate> predicates = new ArrayList<>();

            if (status != null) {
                predicates.add(criteriaBuilder.equal(root.get("status"), status));
            }
            if (minPrice != null) {
                predicates.add(criteriaBuilder.greaterThanOrEqualTo(root.get("price"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(criteriaBuilder.lessThanOrEqualTo(root.get("price"), maxPrice));
            }
            if (sourceContains != null && !sourceContains.isBlank()) {
                Join<ProductSnapshot, ProductSource> sourceJoin = root.join("source", JoinType.LEFT);
                predicates.add(criteriaBuilder.like(
                        criteriaBuilder.lower(sourceJoin.get("url")),
                        "%" + sourceContains.toLowerCase() + "%"
                ));
            }
            return criteriaBuilder.and(predicates.toArray(new Predicate[0]));
        };

        return productSnapshotRepository.findAll(specification, pageable).map(snapshotMapper::toResponse);
    }

    private Page<AnswerItemResponse> findAnswersParallel(Pageable pageable,
                                                         SnapshotStatus status,
                                                         BigDecimal minPrice,
                                                         BigDecimal maxPrice,
                                                         String sourceContains) {
        List<ProductSnapshot> all = productSnapshotRepository.findAll();

        List<ProductSnapshot> filtered = all.parallelStream()
                .filter(snapshot -> status == null || snapshot.getStatus() == status)
                .filter(snapshot -> minPrice == null
                        || (snapshot.getPrice() != null && snapshot.getPrice().compareTo(minPrice) >= 0))
                .filter(snapshot -> maxPrice == null
                        || (snapshot.getPrice() != null && snapshot.getPrice().compareTo(maxPrice) <= 0))
                .filter(snapshot -> {
                    if (sourceContains == null || sourceContains.isBlank()) {
                        return true;
                    }
                    String sourceUrl = snapshot.getSource() == null ? "" : snapshot.getSource().getUrl();
                    return sourceUrl != null && sourceUrl.toLowerCase().contains(sourceContains.toLowerCase());
                })
                .toList();

        Comparator<ProductSnapshot> comparator = buildComparator(pageable.getSort());
        List<ProductSnapshot> sorted = filtered.parallelStream().sorted(comparator).toList();

        int start = Math.toIntExact(pageable.getOffset());
        int end = Math.min(start + pageable.getPageSize(), sorted.size());
        List<AnswerItemResponse> content = start >= sorted.size()
                ? List.of()
                : sorted.subList(start, end).stream().map(snapshotMapper::toResponse).toList();

        return new PageImpl<>(content, pageable, sorted.size());
    }

    private Comparator<ProductSnapshot> buildComparator(Sort sort) {
        if (sort == null || sort.isUnsorted()) {
            return Comparator.comparing(ProductSnapshot::getParsedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                    .reversed();
        }

        Comparator<ProductSnapshot> comparator = null;
        for (Sort.Order order : sort) {
            Comparator<ProductSnapshot> orderComparator = comparatorForOrder(order.getProperty());
            if (order.isDescending()) {
                orderComparator = orderComparator.reversed();
            }
            comparator = comparator == null ? orderComparator : comparator.thenComparing(orderComparator);
        }

        return comparator == null
                ? Comparator.comparing(ProductSnapshot::getParsedAt, Comparator.nullsLast(Comparator.naturalOrder()))
                : comparator;
    }

    private Comparator<ProductSnapshot> comparatorForOrder(String property) {
        return switch (property) {
            case "id" -> Comparator.comparing(ProductSnapshot::getId, Comparator.nullsLast(Comparator.naturalOrder()));
            case "title" -> Comparator.comparing(ProductSnapshot::getTitle, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "price" -> Comparator.comparing(ProductSnapshot::getPrice, Comparator.nullsLast(Comparator.naturalOrder()));
            case "currency" -> Comparator.comparing(ProductSnapshot::getCurrency, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "publishDate" -> Comparator.comparing(ProductSnapshot::getPublishDate, Comparator.nullsLast(Comparator.naturalOrder()));
            case "status" -> Comparator.comparing(snapshot -> snapshot.getStatus().name(), Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "source", "sourceUrl" ->
                    Comparator.comparing(snapshot -> snapshot.getSource() == null ? null : snapshot.getSource().getUrl(),
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));
            case "parsedAt" -> Comparator.comparing(ProductSnapshot::getParsedAt, Comparator.nullsLast(Comparator.naturalOrder()));
            default -> Comparator.comparing(ProductSnapshot::getParsedAt, Comparator.nullsLast(Comparator.naturalOrder()));
        };
    }
}
