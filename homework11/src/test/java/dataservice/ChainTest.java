package dataservice;

import dataservice.cache.CachePolicies;
import dataservice.event.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ChainTest {
    @Test
    void validatesBeforeMonitoringAndPublishesAfterCacheUpdate() {
        List<String> logs = new ArrayList<>();
        List<String> metrics = new ArrayList<>();
        List<DataEvent> events = new ArrayList<>();
        var clock = new AtomicLong();
        var chain = new ServiceChain(CachePolicies.presentResultsOnly(), logs::add,
                clock::getAndIncrement, (op, nanos) -> metrics.add(op + ":" + nanos));
        chain.observable().addListener(events::add);
        var service = chain.service();
        assertThrows(IllegalArgumentException.class, () -> service.saveData(" ", "x"));
        assertTrue(logs.isEmpty() && metrics.isEmpty() && events.isEmpty());
        service.saveData("k", "v");
        assertEquals(List.of("save key=k"), logs);
        assertEquals(List.of("save:1"), metrics);
        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "k", Optional.of("v"))), events);
        assertTrue(service.deleteData("k"));
        assertTrue(service.findDataByKey("k").isEmpty());
        assertEquals(List.of("save:1", "delete:1", "find:1"), metrics);
        assertEquals(List.of("save key=k", "delete key=k deleted=true", "find key=k found=false"), logs);
        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "k", Optional.of("v")),
                new DataEvent(DataOperation.DELETED, "k", Optional.empty())), events);
    }
}
