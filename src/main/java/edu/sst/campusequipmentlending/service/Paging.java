package edu.sst.campusequipmentlending.service;

import edu.sst.campusequipmentlending.exception.InvalidRequestException;
import java.util.List;
import java.util.function.Function;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Builds consistent pageable queries: ID ascending, validated page/size, overflow-safe offsets. */
final class Paging {

    static final int MAX_SIZE = 100;
    private static final Sort BY_ID_ASC = Sort.by(Sort.Direction.ASC, "id");

    private Paging() {
    }

    /**
     * Runs {@code query} for the requested page. An offset beyond what the database driver can
     * address is answered with an empty page that still carries the correct totals, matching the
     * behaviour of any other out-of-range page.
     */
    static <T> Page<T> fetch(int page, int size, Function<Pageable, Page<T>> query) {
        if (page < 0) {
            throw new InvalidRequestException("page", "must be greater than or equal to 0");
        }
        if (size < 1 || size > MAX_SIZE) {
            throw new InvalidRequestException("size", "must be between 1 and " + MAX_SIZE);
        }
        Pageable requested = PageRequest.of(page, size, BY_ID_ASC);
        if (requested.getOffset() > Integer.MAX_VALUE) {
            long total = query.apply(PageRequest.of(0, 1, BY_ID_ASC)).getTotalElements();
            return new PageImpl<>(List.of(), requested, total);
        }
        return query.apply(requested);
    }
}
