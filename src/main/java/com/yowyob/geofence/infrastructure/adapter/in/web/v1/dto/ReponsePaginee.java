package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * Paginated list response for {@code /v1} endpoints (page is 1-based).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ReponsePaginee<T>(
        List<T> elements,
        long total,
        int page,
        int limite,
        int totalPages,
        boolean aSuivant,
        boolean aPrecedent
) {
    public static <T> ReponsePaginee<T> of(List<T> all_elements, int page, int limite) {
        int safe_limite = Math.max(1, Math.min(limite, 100));
        int safe_page = Math.max(1, page);
        long total = all_elements.size();
        int total_pages = total == 0 ? 0 : (int) Math.ceil((double) total / safe_limite);
        int from_index = (safe_page - 1) * safe_limite;
        int to_index = Math.min(from_index + safe_limite, all_elements.size());
        List<T> slice = from_index >= all_elements.size()
                ? List.of()
                : all_elements.subList(from_index, to_index);
        return new ReponsePaginee<>(
                slice,
                total,
                safe_page,
                safe_limite,
                total_pages,
                safe_page < total_pages,
                safe_page > 1 && total_pages > 0
        );
    }
}
