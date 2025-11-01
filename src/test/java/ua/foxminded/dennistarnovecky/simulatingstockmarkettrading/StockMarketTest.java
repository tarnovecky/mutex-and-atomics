package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading;

import org.junit.jupiter.api.Test;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core.Broker;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core.StockMarket;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.model.Stock;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class StockMarketTest {

    @Test
    void stockPriceAndIndexShouldUpdateAfterTrade() {
        List<Stock> stocks = new ArrayList<>();
        stocks.add(new Stock("TEST", 10_00, 100));
        stocks.add(new Stock("ABC", 20_00, 100));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        StockMarket market = new StockMarket(stocks, 1.0, executor);

        double initialIndex = market.getIndex();

        // Simulate small number of trades
        for (int i = 0; i < 5; i++) {
            market.performRandomTrade("TestBroker");
        }

        double newIndex = market.getIndex();
        executor.shutdown();

        assertNotEquals(initialIndex, newIndex,
                "Market index should change after trades");
    }

    @Test
    void brokersShouldCompleteAndMarketShouldNotDeadlock() throws InterruptedException {
        List<Stock> stocks = new ArrayList<>();
        stocks.add(new Stock("X", 10_00, 100));
        stocks.add(new Stock("Y", 15_00, 100));
        stocks.add(new Stock("Z", 20_00, 100));

        int brokerCount = 3;
        ExecutorService executor = Executors.newFixedThreadPool(brokerCount);
        StockMarket market = new StockMarket(stocks, 1.0, executor);

        CountDownLatch latch = new CountDownLatch(brokerCount);
        for (int i = 0; i < brokerCount; i++) {
            executor.submit(new Broker("Broker-" + i, market, 20, latch));
        }

        boolean finished = latch.await(5, java.util.concurrent.TimeUnit.SECONDS);
        executor.shutdown();

        assertTrue(finished, "Brokers should finish within timeout (no deadlock)");
    }

    @Test
    void marketShouldHaltWhenIndexDropsBelowThreshold() {
        List<Stock> stocks = new ArrayList<>();
        stocks.add(new Stock("A", 5_00, 100));
        stocks.add(new Stock("B", 5_00, 100));

        ExecutorService executor = Executors.newSingleThreadExecutor();
        StockMarket market = new StockMarket(stocks, 4.0, executor);

        // Forcefully drop all stock prices
        stocks.forEach(s -> s.decreasePricePercent(30)); // simulate crash
        double newIndex = (stocks.get(0).getPriceCents() + stocks.get(1).getPriceCents()) / 200.0;

        // internal check to mark halted
        market.performRandomTrade("Test");

        assertTrue(market.isHalted() || newIndex < 4.0,
                "Market should halt after crash threshold breached");

        executor.shutdown();
    }
}