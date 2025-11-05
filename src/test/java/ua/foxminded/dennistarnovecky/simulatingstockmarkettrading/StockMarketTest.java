package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading;

import org.junit.jupiter.api.Test;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core.Broker;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core.StockMarket;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.model.Stock;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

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

        for (int i = 0; i < 5; i++) {
            market.performRandomTrade("TestBroker");
        }

        double newIndex = market.getIndex();
        executor.shutdown();

        assertNotEquals(initialIndex, newIndex,
                "Market index should change after trades");
    }

    @Test
    void brokersShouldCompleteWithoutDeadlock() throws InterruptedException {
        List<Stock> stocks = new ArrayList<>();
        stocks.add(new Stock("X", 10_00, 100));
        stocks.add(new Stock("Y", 15_00, 100));
        stocks.add(new Stock("Z", 20_00, 100));

        int brokerCount = 4;
        ExecutorService executor = Executors.newFixedThreadPool(brokerCount);
        StockMarket market = new StockMarket(stocks, 1.0, executor);

        CountDownLatch latch = new CountDownLatch(brokerCount);
        for (int i = 0; i < brokerCount; i++) {
            executor.submit(new Broker("Broker-" + i, market, 20, latch));
        }

        boolean finished = latch.await(10, TimeUnit.SECONDS);
        executor.shutdown();
        executor.awaitTermination(2, TimeUnit.SECONDS);

        assertTrue(finished, "All brokers should finish within timeout (no deadlock or infinite loop)");
        assertEquals(0, latch.getCount(), "Latch count should reach zero when all brokers finish");
    }

    @Test
    void marketShouldHaltWhenIndexDropsBelowThreshold() {
        List<Stock> stocks = new ArrayList<>();
        stocks.add(new Stock("A", 5_00, 100));
        stocks.add(new Stock("B", 5_00, 100));

        ExecutorService executor = Executors.newSingleThreadExecutor();
        StockMarket market = new StockMarket(stocks, 4.0, executor);

        // forcefully simulate a crash
        stocks.forEach(s -> s.decreasePricePercent(30));
        market.performRandomTrade("TestBroker"); // trigger internal check

        executor.shutdown();
        assertTrue(market.isHalted(), "Market should halt after index drops below threshold");
    }

    @Test
    void multipleBrokersShouldTradeConcurrentlyOnDifferentStocks() throws Exception {
        // This verifies that with per-stock locking, trades happen in parallel.
        List<Stock> stocks = new ArrayList<>();
        stocks.add(new Stock("AAA", 10_00, 200));
        stocks.add(new Stock("BBB", 20_00, 200));

        ExecutorService executor = Executors.newFixedThreadPool(2);
        StockMarket market = new StockMarket(stocks, 1.0, executor);

        CountDownLatch latch = new CountDownLatch(2);

        Callable<Long> task = () -> {
            long start = System.nanoTime();
            for (int i = 0; i < 200; i++) {
                market.performRandomTrade(Thread.currentThread().getName());
            }
            latch.countDown();
            return System.nanoTime() - start;
        };

        Future<Long> f1 = executor.submit(task);
        Future<Long> f2 = executor.submit(task);

        latch.await(5, TimeUnit.SECONDS);
        executor.shutdown();

        long t1 = f1.get();
        long t2 = f2.get();

        long parallelTime = Math.max(t1, t2);
        long sequentialTime = t1 + t2;

        // We can't know exact timing, but parallel execution should be clearly faster
        assertTrue(parallelTime < sequentialTime * 0.8,
                "Per-stock locking should allow brokers to trade concurrently (less total time)");
    }
}