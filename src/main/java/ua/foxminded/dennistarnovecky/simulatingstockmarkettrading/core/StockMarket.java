package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;

import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.model.Stock;

public class StockMarket {
    private final List<Stock> stocks;
    private final Lock marketLock = new ReentrantLock();
    private final AtomicBoolean marketHalted = new AtomicBoolean(false);

    private volatile double indexValue;
    private final double crashThreshold;

    private final Random random = new Random();

    private final ExecutorService executor;

    public StockMarket(List<Stock> stocks,
            double crashThreshold,
            ExecutorService executor) {
        this.stocks = stocks;
        this.crashThreshold = crashThreshold;
        this.executor = executor;
        this.indexValue = recalcIndexUnsafe(); // initial
    }

    public ExecutorService getExecutor() {
        return executor;
    }

    public boolean isHalted() {
        return marketHalted.get();
    }

    public double getIndex() {
        return indexValue;
    }

    // Called ONLY under lock
    private double recalcIndexUnsafe() {
        // simple average of all stock prices
        double sum = 0.0;
        for (Stock s : stocks) {
            sum += s.getPriceCents() / 100.0;
        }
        return sum / stocks.size();
    }

    private void checkCrashAndMaybeHalt() {
        if (indexValue < crashThreshold) {
            marketHalted.set(true);
        }
    }

    /**
     * Perform one trade attempt from a broker.
     * Returns TradeResult with full info for logging.
     */
    public TradeResult performRandomTrade(String brokerName) {

        if (isHalted()) {
            return new TradeResult(
                    brokerName,
                    "-",
                    TradeResult.Type.HALTED,
                    0,
                    0,
                    getIndex(),
                    "Market already halted");
        }

        marketLock.lock();
        try {
            if (isHalted()) { // double-check after locking
                return new TradeResult(brokerName, "-", TradeResult.Type.HALTED, 0, 0, getIndex(),
                        "Market halted mid-lock");
            }

            // 1. pick random stock
            Stock stock = stocks.get(random.nextInt(stocks.size()));

            // 2. decide buy or sell
            boolean buy = random.nextBoolean();
            int amount = 1 + random.nextInt(10); // 1..10 shares in this trade

            TradeResult result;
            if (buy) {
                // try buy: remove shares from market supply
                boolean ok = stock.removeSharesIfAvailable(amount);
                if (ok) {
                    // buying pressure -> price goes UP a bit
                    stock.increasePricePercent(1.5 + random.nextDouble() * 2.0); // ~1.5% - 3.5%
                    indexValue = recalcIndexUnsafe();
                    checkCrashAndMaybeHalt();

                    result = new TradeResult(
                            brokerName,
                            stock.getName(),
                            TradeResult.Type.BUY,
                            amount,
                            stock.getPriceCents() / 100.0,
                            indexValue,
                            null);
                } else {
                    // couldn't buy
                    indexValue = recalcIndexUnsafe();
                    result = new TradeResult(
                            brokerName,
                            stock.getName(),
                            TradeResult.Type.SKIPPED,
                            amount,
                            stock.getPriceCents() / 100.0,
                            indexValue,
                            "Not enough shares available to buy");
                }
            } else {
                // sell: broker "brings" shares to market
                stock.addShares(amount);
                // selling pressure -> price DOWN a bit
                stock.decreasePricePercent(1.0 + random.nextDouble() * 2.5); // ~1% - 3.5%
                indexValue = recalcIndexUnsafe();
                checkCrashAndMaybeHalt();

                result = new TradeResult(
                        brokerName,
                        stock.getName(),
                        TradeResult.Type.SELL,
                        amount,
                        stock.getPriceCents() / 100.0,
                        indexValue,
                        null);
            }

            return result;
        } finally {
            marketLock.unlock();
        }
    }

    public void printMarketSnapshot() {
        marketLock.lock();
        try {
            System.out.println("=== MARKET SNAPSHOT ===");
            System.out.println("Index: " + indexValue + " (crashThreshold=" + crashThreshold + ")");
            for (Stock s : stocks) {
                System.out.println(s);
            }
            System.out.println("Halted: " + marketHalted.get());
            System.out.println("=======================");
        } finally {
            marketLock.unlock();
        }
    }
}
