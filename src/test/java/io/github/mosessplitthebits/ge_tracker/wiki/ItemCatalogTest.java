package io.github.mosessplitthebits.ge_tracker.wiki;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ItemCatalogTest {

    private WikiClient wikiClient;
    private ItemCatalog catalog;

    @BeforeEach
    void setUp() {
        // fake client, so the tests never call the real Wiki API
        wikiClient = mock(WikiClient.class);
        catalog = new ItemCatalog(wikiClient);
    }

    @Test
    void returnsItemNameAfterRefresh() {
        // ARRANGE
        when(wikiClient.fetchMapping()).thenReturn(List.of(
                new WikiItem(4151, "Abyssal whip", 70),
                new WikiItem(11802, "Armadyl godsword", 8)));

        // ACT
        catalog.refresh();

        // ASSERT
        assertEquals("Abyssal whip", catalog.nameOf(4151));
        assertEquals("Armadyl godsword", catalog.nameOf(11802));
    }

    @Test
    void returnsFallbackNameForUnknownItem() {
        // no refresh() here: this is also the state right after the app starts
        assertEquals("Unknown item 4151", catalog.nameOf(4151));
    }

    @Test
    void refreshReplacesOldNames() {
        // ARRANGE: first call returns two items, second call a renamed one only
        when(wikiClient.fetchMapping())
                .thenReturn(List.of(new WikiItem(1, "Old name", 10), new WikiItem(2, "Removed item", 10)))
                .thenReturn(List.of(new WikiItem(1, "New name", 10)));

        // ACT
        catalog.refresh();
        catalog.refresh();

        // ASSERT
        assertEquals("New name", catalog.nameOf(1));
        assertEquals("Unknown item 2", catalog.nameOf(2));
    }

    @Test
    void keepsOldNamesWhenRefreshFails() {
        // ARRANGE: first call works, second call fails like a Wiki outage
        when(wikiClient.fetchMapping())
                .thenReturn(List.of(new WikiItem(4151, "Abyssal whip", 70)))
                .thenThrow(new RuntimeException("Wiki is down"));
        catalog.refresh();

        // ACT: the error still comes out of refresh()
        assertThrows(RuntimeException.class, () -> catalog.refresh());

        // ASSERT: but the names we already had are still there
        assertEquals("Abyssal whip", catalog.nameOf(4151));
    }
}
