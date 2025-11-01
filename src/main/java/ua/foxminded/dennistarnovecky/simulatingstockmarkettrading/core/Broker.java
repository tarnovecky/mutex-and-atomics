package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core;

import java.util.Random;
import java.util.concurrent.CountDownLatch;

public class Broker implements Runnable {
    private final String name;
    private final StockMarket market;
    private final int maxTransactions;
    private final CountDownLatch doneSignal;
    private final Random random = new Random();

    public Broker(String name,
            StockMarket market,
            int maxTransactions,
            CountDownLatch doneSignal) {
        this.name = name;
        this.market = market;
        this.maxTransactions = maxTransactions;
        this.doneSignal = doneSignal;
    }

    @Override
    public void run() {
        try {
            for (int i = 0; i < maxTransactions; i++) {

                if (market.isHalted()) {
                    log("[STOPPING] Market halted, broker exits.");
                    break;
                }

                TradeResult result = market.performRandomTrade(name);
                log(result.toString());

                if (result.toString().contains("HALTED")) {
                    break;
                }

                try {
                    Thread.sleep(50 + random.nextInt(200));
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    break;
                }
            }

            log("[FINISHED] Transactions completed or interrupted.");
        } finally {
            doneSignal.countDown();
        }
    }

    private void log(String msg) {
        System.out.println("[" + Thread.currentThread().getName() + "][" + name + "] " + msg);
    }
}
