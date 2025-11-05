package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core.Broker;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core.StockMarket;
import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.model.Stock;

public class Main {
    public static void main(String[] args) throws InterruptedException {

        List<Stock> stocks = new ArrayList<>();
        stocks.add(new Stock("HAGEN", 10_00, 500));
        stocks.add(new Stock("FOXCAP", 25_00, 300));
        stocks.add(new Stock("CATCO", 40_00, 200));
        stocks.add(new Stock("VACRENT", 15_00, 800));

        int brokerCount = 5;
        ExecutorService executor = Executors.newFixedThreadPool(brokerCount);

        double crashThreshold = 5.0;
        StockMarket market = new StockMarket(stocks, crashThreshold, executor);

        CountDownLatch latch = new CountDownLatch(brokerCount);

        for (int i = 1; i <= brokerCount; i++) {
            Broker broker = new Broker("Broker-" + i, market, 1000, latch);
            executor.submit(broker);
        }

        latch.await();

        executor.shutdown();

        System.out.println("\n=== TRADING SESSION ENDED ===");
        market.printMarketSnapshot();
    }
}