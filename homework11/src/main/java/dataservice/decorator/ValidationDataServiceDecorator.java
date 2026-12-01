package dataservice.decorator;

import dataservice.api.DataService;
import java.util.Objects;
import java.util.Optional;

public final class ValidationDataServiceDecorator extends DataServiceDecorator {
    public ValidationDataServiceDecorator(DataService delegate) {
        super(delegate);
    }

    private void checkText(String value, String field) {
        if (Objects.requireNonNull(value, field).isBlank()) {
            throw new IllegalArgumentException(field + " must not be blank");
        }
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        checkText(key, "key");
        return delegate.findDataByKey(key);
    }

    @Override
    public void saveData(String key, String data) {
        checkText(key, "key");
        checkText(data, "data");
        if (data.length() > 1000) {
            throw new IllegalArgumentException("data exceeds 1000 characters");
        }
        delegate.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        checkText(key, "key");
        return delegate.deleteData(key);
    }
}
