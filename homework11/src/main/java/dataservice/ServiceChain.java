package dataservice;

import dataservice.api.DataService;
import dataservice.cache.*;
import dataservice.core.InMemoryDataService;
import dataservice.decorator.*;
import dataservice.event.ObservableDataServiceDecorator;
import dataservice.sink.*;
import java.util.function.LongSupplier;

public final class ServiceChain {
    private final ObservableDataServiceDecorator observable;
    private final DataService service;

    public ServiceChain(CachePolicy policy, LogSink log, LongSupplier nanoTime, MetricSink metrics) {
        var cached = new CachingDataServiceDecorator(new InMemoryDataService(), policy);
        observable = new ObservableDataServiceDecorator(cached);
        var measured = new MetricsDataServiceDecorator(observable, nanoTime, metrics);
        service = new ValidationDataServiceDecorator(new LoggingDataServiceDecorator(measured, log));
    }

    public DataService service() {
        return service;
    }

    public ObservableDataServiceDecorator observable() {
        return observable;
    }
}
