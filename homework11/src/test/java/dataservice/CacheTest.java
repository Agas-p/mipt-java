package dataservice;

import dataservice.cache.*;
import org.junit.jupiter.api.Test;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class CacheTest {
    private final Probe probe = new Probe();

    @Test
    void lookupFillsCacheAndPassesOriginalResultToPolicy() {
        probe.saveData("k", "one");
        var cache = new CachingDataServiceDecorator(probe, (key, result) -> {
            assertEquals("k", key);
            assertEquals(Optional.of("one"), result);
            return true;
        });
        var first = cache.findDataByKey("k");
        probe.saveData("k", "two");
        assertSame(first, cache.findDataByKey("k"));
        assertEquals(1, probe.finds);
    }

    @Test
    void policiesTreatMissingKeysDifferently() {
        var cache = new CachingDataServiceDecorator(probe, CachePolicies.allResults());
        assertTrue(cache.findDataByKey("k").isEmpty());
        assertTrue(cache.findDataByKey("k").isEmpty());
        assertEquals(1, probe.finds);
        var present = new CachingDataServiceDecorator(probe, CachePolicies.presentResultsOnly());
        assertTrue(present.findDataByKey("k").isEmpty());
        probe.saveData("k", "new");
        assertEquals(Optional.of("new"), present.findDataByKey("k"));
        assertEquals(3, probe.finds);
    }

    @Test
    void writesRefreshCacheAndEvenUnsuccessfulDeleteInvalidatesIt() {
        var cache = new CachingDataServiceDecorator(probe, CachePolicies.allResults());
        cache.findDataByKey("k");
        cache.saveData("k", "new");
        assertEquals(Optional.of("new"), cache.findDataByKey("k"));
        assertEquals(1, probe.finds);
        probe.deleteData("k");
        assertFalse(cache.deleteData("k"));
        assertTrue(cache.findDataByKey("k").isEmpty());
        assertEquals(2, probe.finds);
    }

    @Test
    void failedMutationsKeepCachedValue() {
        var cache = new CachingDataServiceDecorator(probe, CachePolicies.allResults());
        cache.saveData("k", "old");
        probe.failure = new IllegalStateException();
        assertSame(probe.failure, assertThrows(IllegalStateException.class, () -> cache.saveData("k", "new")));
        assertSame(probe.failure, assertThrows(IllegalStateException.class, () -> cache.deleteData("k")));
        assertEquals(Optional.of("old"), cache.findDataByKey("k"));
        assertEquals(0, probe.finds);
    }

    @Test
    void nullOptionalIsRejected() {
        var broken = new Probe() {
            @Override
            public Optional<String> findDataByKey(String key) { return null; }
        };
        var cache = new CachingDataServiceDecorator(broken, CachePolicies.allResults());
        assertThrows(NullPointerException.class, () -> cache.findDataByKey("k"));
    }
}
