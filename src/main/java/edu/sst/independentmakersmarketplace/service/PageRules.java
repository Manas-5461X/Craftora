package edu.sst.independentmakersmarketplace.service;

import edu.sst.independentmakersmarketplace.exception.InvalidRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

final class PageRules {

    private PageRules() {}

    static PageRequest page(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new InvalidRequestException("Page must be nonnegative and size must be 1 to 100");
        }
        return PageRequest.of(page, size, Sort.by("id").ascending());
    }

    static String tag(String value) {
        if (value == null || value.isBlank() || value.strip().length() > 40) {
            throw new InvalidRequestException("Tag must contain 1 to 40 characters");
        }
        return value.strip();
    }
}
