package com.bookcrossing.backend.book;

import com.bookcrossing.backend.common.SearchTextNormalizer;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.domain.Specification;

final class BookSpecifications {

    private BookSpecifications() {
    }

    static Specification<Book> catalog(
        Optional<String> title,
        Optional<String> author,
        Optional<OfferType> offerType,
        Optional<BookCondition> condition,
        Optional<String> ownerCity
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<Object, Object> owner = root.join("owner", JoinType.INNER);
            predicates.add(cb.equal(root.get("status"), BookStatus.AVAILABLE));

            title.filter(t -> !t.isBlank())
                .ifPresent(t -> predicates.add(containsNormalized(cb, root.get("title"), t)));
            author.filter(a -> !a.isBlank())
                .ifPresent(a -> predicates.add(containsNormalized(cb, root.get("author"), a)));
            offerType.ifPresent(ot -> predicates.add(cb.equal(root.get("offerType"), ot)));
            condition.ifPresent(c -> predicates.add(cb.equal(root.get("condition"), c)));
            ownerCity.filter(c -> !c.isBlank())
                .ifPresent(city -> predicates.add(containsNormalized(cb, owner.get("city"), city)));

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    static Specification<Book> ownedBy(
        long ownerId,
        Optional<String> title,
        Optional<String> author,
        Optional<OfferType> offerType,
        Optional<BookCondition> condition,
        Optional<BookStatus> status
    ) {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            Join<Object, Object> owner = root.join("owner", JoinType.INNER);
            predicates.add(cb.equal(owner.get("id"), ownerId));

            title.filter(t -> !t.isBlank())
                .ifPresent(t -> predicates.add(containsNormalized(cb, root.get("title"), t)));
            author.filter(a -> !a.isBlank())
                .ifPresent(a -> predicates.add(containsNormalized(cb, root.get("author"), a)));
            offerType.ifPresent(ot -> predicates.add(cb.equal(root.get("offerType"), ot)));
            condition.ifPresent(c -> predicates.add(cb.equal(root.get("condition"), c)));
            status.ifPresent(s -> predicates.add(cb.equal(root.get("status"), s)));

            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static Predicate containsNormalized(
        jakarta.persistence.criteria.CriteriaBuilder cb,
        jakarta.persistence.criteria.Path<String> path,
        String raw
    ) {
        Expression<String> normalized = SearchTextNormalizer.normalizedLower(cb, path);
        return cb.like(normalized, likePattern(raw), '\\');
    }

    private static String likePattern(String raw) {
        return "%" + escape(SearchTextNormalizer.normalize(raw)) + "%";
    }

    private static String escape(String raw) {
        return raw.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
