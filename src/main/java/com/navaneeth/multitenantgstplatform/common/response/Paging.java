package com.navaneeth.multitenantgstplatform.common.response;

import com.navaneeth.multitenantgstplatform.common.exception.AppException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.util.StringUtils;

import java.util.Locale;

public final class Paging {

    public static final int MAX_PAGE_SIZE = 100;

    private Paging() {
    }

    public static Pageable pageable(int page, int size, Sort sort) {
        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw new AppException("Page must be 0 or more and size between 1 and " + MAX_PAGE_SIZE, HttpStatus.BAD_REQUEST);
        }
        return PageRequest.of(page, size, sort);
    }

    // Lowercase LIKE pattern; an empty search matches everything.
    public static String searchPattern(String search) {
        return StringUtils.hasText(search) ? "%" + search.trim().toLowerCase(Locale.ROOT) + "%" : "%";
    }
}
