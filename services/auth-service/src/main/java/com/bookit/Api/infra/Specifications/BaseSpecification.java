package com.bookit.Api.infra.Specifications;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import org.springframework.data.jpa.domain.Specification;

import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Join;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Order;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;

public class BaseSpecification<T> implements Specification<T> {

    private final List<Function<Root<T>, Join<?, ?>>> includes = new ArrayList<>();
    private Function<CriteriaBuilder, Predicate> criteriaFunction;
    private Function<CriteriaBuilder, List<Order>> orderByFunction;
    private Integer skip;
    private Integer take;

    public BaseSpecification(Function<CriteriaBuilder, Predicate> criteriaFunction) {
        this.criteriaFunction = criteriaFunction;
    }

    @Override
    public Predicate toPredicate(Root<T> root, CriteriaQuery<?> query, CriteriaBuilder criteriaBuilder) {
        // Apply includes (joins)
        for (Function<Root<T>, Join<?, ?>> include : includes) {
            include.apply(root);
        }

        // Apply criteria
        Predicate predicate = null;
        if (criteriaFunction != null) {
            predicate = criteriaFunction.apply(criteriaBuilder);
        }

        // Apply ordering
        if (orderByFunction != null && query != null) {
            query.orderBy(orderByFunction.apply(criteriaBuilder));
        }

        return predicate;
    }

    public BaseSpecification<T> addInclude(String... associationPaths) {
        for (String path : associationPaths) {
            includes.add(root -> (Join<?, ?>) root.fetch(path, JoinType.LEFT));
        }
        return this;
    }

    public BaseSpecification<T> addJoin(String... associationPaths) {
        for (String path : associationPaths) {
            includes.add(root -> root.join(path, JoinType.LEFT));
        }
        return this;
    }

    public BaseSpecification<T> applyOrderBy(Function<CriteriaBuilder, List<Order>> orderByFunction) {
        this.orderByFunction = orderByFunction;
        return this;
    }

    public BaseSpecification<T> applyPaging(int skip, int take) {
        this.skip = skip;
        this.take = take;
        return this;
    }

    public Integer getSkip() {
        return skip;
    }

    public Integer getTake() {
        return take;
    }
}
