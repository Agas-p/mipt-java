package dataservice;

import dataservice.core.InMemoryDataService;
import dataservice.decorator.DataServiceDecorator;
import java.util.Optional;

class Probe extends DataServiceDecorator {
    int finds;
    int saves;
    int deletes;
    RuntimeException failure;

    Probe() {
        super(new InMemoryDataService());
    }

    private void checkFailure() {
        if (failure != null) throw failure;
    }

    @Override
    public Optional<String> findDataByKey(String key) {
        finds++;
        checkFailure();
        return super.findDataByKey(key);
    }

    @Override
    public void saveData(String key, String data) {
        saves++;
        checkFailure();
        super.saveData(key, data);
    }

    @Override
    public boolean deleteData(String key) {
        deletes++;
        checkFailure();
        return super.deleteData(key);
    }
}
