package dataservice;

import dataservice.core.InMemoryDataService;
import dataservice.decorator.ValidationDataServiceDecorator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;
import java.util.Optional;
import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
    @Test
    void storageIsIndependentAndSupportsReplacement() {
        var store = new InMemoryDataService();
        assertEquals(Optional.empty(), store.findDataByKey(""));
        store.saveData("", "");
        assertEquals(Optional.of(""), store.findDataByKey(""));
        store.saveData("", "new");
        assertEquals(Optional.of("new"), store.findDataByKey(""));
        assertTrue(new InMemoryDataService().findDataByKey("").isEmpty());
        assertTrue(store.deleteData(""));
        assertFalse(store.deleteData(""));
    }

    @Test
    void storageAndBaseDecoratorRejectNull() {
        var store = new InMemoryDataService();
        assertThrows(NullPointerException.class, () -> store.findDataByKey(null));
        assertThrows(NullPointerException.class, () -> store.deleteData(null));
        assertThrows(NullPointerException.class, () -> store.saveData(null, "value"));
        assertThrows(NullPointerException.class, () -> store.saveData("k", null));
        assertThrows(NullPointerException.class, () -> new ValidationDataServiceDecorator(null));
    }

    @ParameterizedTest
    @NullAndEmptySource
    @ValueSource(strings = {"   ", "\t"})
    void validationRejectsInvalidTextBeforeCallingDelegate(String invalid) {
        var probe = new Probe();
        var service = new ValidationDataServiceDecorator(probe);
        Class<? extends RuntimeException> error = invalid == null ? NullPointerException.class : IllegalArgumentException.class;
        assertThrows(error, () -> service.findDataByKey(invalid));
        assertThrows(error, () -> service.deleteData(invalid));
        assertThrows(error, () -> service.saveData(invalid, "valid"));
        assertThrows(error, () -> service.saveData("k", invalid));
        assertEquals(0, probe.finds + probe.deletes + probe.saves);
    }

    @Test
    void valueLengthLimitIsInclusive() {
        var probe = new Probe();
        var service = new ValidationDataServiceDecorator(probe);
        String value = "a".repeat(1000);
        service.saveData("k", value);
        assertThrows(IllegalArgumentException.class, () -> service.saveData("k", value + "a"));
        assertEquals(Optional.of(value), service.findDataByKey("k"));
        assertEquals(1, probe.saves);
    }
}
