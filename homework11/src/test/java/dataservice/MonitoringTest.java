package dataservice;

import dataservice.decorator.*;
import java.util.*;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class MonitoringTest {
    @Test
    void logsOnlyCompletedOperations() {
        var probe = new Probe();
        List<String> logs = new ArrayList<>();
        var service = new LoggingDataServiceDecorator(probe, logs::add);
        service.findDataByKey("k");
        service.saveData("k", "v");
        service.findDataByKey("k");
        assertTrue(service.deleteData("k"));
        assertFalse(service.deleteData("k"));
        probe.failure = new IllegalStateException();
        assertSame(probe.failure, assertThrows(IllegalStateException.class, () -> service.saveData("k", "v")));
        assertEquals(List.of("find key=k found=false", "save key=k", "find key=k found=true",
                "delete key=k deleted=true", "delete key=k deleted=false"), logs);
    }

    @Test
    void recordsElapsedTimeEvenWhenDelegateFails() {
        var probe = new Probe();
        var clock = new AtomicLong(100);
        List<String> metrics = new ArrayList<>();
        var service = new MetricsDataServiceDecorator(probe, () -> clock.getAndAdd(7),
                (op, nanos) -> metrics.add(op + ":" + nanos));
        service.saveData("k", "v");
        assertEquals(Optional.of("v"), service.findDataByKey("k"));
        assertTrue(service.deleteData("k"));
        probe.failure = new IllegalStateException();
        assertSame(probe.failure, assertThrows(IllegalStateException.class, () -> service.findDataByKey("k")));
        assertEquals(List.of("save:7", "find:7", "delete:7", "find:7"), metrics);
        assertEquals(156, clock.get());
    }
}
