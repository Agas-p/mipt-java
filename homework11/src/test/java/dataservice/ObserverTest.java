package dataservice;

import dataservice.event.*;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ObserverTest {
    private final Probe probe = new Probe();
    private final ObservableDataServiceDecorator service = new ObservableDataServiceDecorator(probe);

    @Test
    void onlySuccessfulMutationsNotifyRegisteredListeners() {
        List<DataEvent> events = new ArrayList<>();
        DataServiceListener listener = events::add;
        assertThrows(NullPointerException.class, () -> service.addListener(null));
        assertThrows(NullPointerException.class, () -> service.removeListener(null));
        assertTrue(service.addListener(listener));
        assertFalse(service.addListener(listener));
        service.saveData("k", "v");
        assertEquals(Optional.of("v"), service.findDataByKey("k"));
        assertTrue(service.deleteData("k"));
        assertFalse(service.deleteData("k"));
        probe.failure = new IllegalStateException();
        assertThrows(IllegalStateException.class, () -> service.saveData("k", "bad"));
        probe.failure = null;
        assertTrue(service.removeListener(listener));
        assertFalse(service.removeListener(listener));
        service.saveData("k", "later");
        assertEquals(List.of(new DataEvent(DataOperation.SAVED, "k", Optional.of("v")),
                new DataEvent(DataOperation.DELETED, "k", Optional.empty())), events);
    }

    @Test
    void subscriptionsChangeOnlyForTheNextEvent() {
        List<String> order = new ArrayList<>();
        DataServiceListener second = event -> order.add("second");
        DataServiceListener third = event -> order.add("third");
        service.addListener(event -> {
            order.add("first");
            service.removeListener(second);
            service.addListener(third);
        });
        service.addListener(second);
        service.saveData("k", "v");
        service.deleteData("k");
        assertEquals(List.of("first", "second", "first", "third"), order);
    }

    @Test
    void listenerFailureReachesCallerAfterWrite() {
        var failure = new IllegalStateException();
        service.addListener(event -> { throw failure; });
        assertSame(failure, assertThrows(IllegalStateException.class, () -> service.saveData("k", "v")));
        assertEquals(Optional.of("v"), probe.findDataByKey("k"));
    }
}
