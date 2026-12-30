package com.codewalnut.search;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class SearchQueryTest {
    @Test
    void trimsAndNormalizesQueryAndCategory() {
        SearchQuery search = new SearchQuery("  ALPHA  ", "TOOLS", 0, 20);
        assertEquals("alpha", search.q());
        assertEquals("TOOLS", search.category());
    }

    @Test
    void rejectsInvalidCategory() {
        assertThrows(ResponseStatusException.class,
            () -> new SearchQuery("", "TO", 0, 20));
    }

    @Test
    void rejectsInvalidPaginationAndLongQuery() {
        assertThrows(ResponseStatusException.class,
            () -> new SearchQuery("", "", 1001, 20));
        assertThrows(ResponseStatusException.class,
            () -> new SearchQuery("x".repeat(81), "", 0, 20));
        assertThrows(ResponseStatusException.class,
            () -> new SearchQuery("", "", 0, 101));
    }

    @Test
    void prefixBoundsTreatRegexMetacharactersAsLiteralText() {
        SearchQuery search = new SearchQuery("A+B", "", 0, 20);

        assertEquals("a+b", search.q());
        assertEquals("a+c", search.prefixUpperBound());
    }
}
