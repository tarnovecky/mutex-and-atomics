package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core;

import ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.model.Stock;

import java.util.List;
import java.util.Random;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import java.util.concurrent.locks.Lock;

public class StockMarket {

    private final List<Stock> stocks;
    private final AtomicBoolean marketHalted = new AtomicBoolean(false);
    private final AtomicReference<Double> indexValue = new AtomicReference<>(0.0);

    private final double crashThreshold;
    private final Random random = new Random();
    private final ExecutorService executor;

    public StockMarket(List<Stock> stocks, double crashThreshold, ExecutorService executor) {
        this.stocks = stocks;
        this.crashThreshold = crashThreshold;
        this.executor = executor;
        this.indexValue.set(recalcIndex());
    }

    public ExecutorService getExecutor() {
        return executor;
    }

    public boolean isHalted() {
        return marketHalted.get();
    }

    public double getIndex() {
        return indexValue.get();
    }

    private double recalcIndex() {
        double sum = 0.0;
        for (Stock s : stocks) {
            sum += s.getPriceCents() / 100.0;
        }
        return sum / stocks.size();
    }

    private void updateIndexAndCheckCrash() {
        double newIndex = recalcIndex();
        indexValue.set(newIndex);
        if (newIndex < crashThreshold) {
            marketHalted.set(true);
        }
    }

    public TradeResult performRandomTrade(String brokerName) {
        if (isHalted()) {
            return new TradeResult(brokerName, "-", TradeResult.Type.HALTED, 0, 0, getIndex(), "Market already halted");
        }

        Stock stock = stocks.get(random.nextInt(stocks.size()));
        Lock stockLock = stock.getLock(); // Lock only the selected stock
        stockLock.lock();
        try {
            if (isHalted()) {
                return new TradeResult(brokerName, "-", TradeResult.Type.HALTED, 0, 0, getIndex(), "Market halted mid-lock");
            }

            boolean buy = random.nextBoolean();
            int amount = 1 + random.nextInt(10);
            TradeResult result;

            if (buy) {
                boolean ok = stock.removeSharesIfAvailable(amount);
                if (ok) {
                    stock.increasePricePercent(1.5 + random.nextDouble() * 2.0);
                    updateIndexAndCheckCrash();
                    result = new TradeResult(
                            brokerName, stock.getName(), TradeResult.Type.BUY, amount,
                            stock.getPriceCents() / 100.0, getIndex(), null);
                } else {
                    result = new TradeResult(
                            brokerName, stock.getName(), TradeResult.Type.SKIPPED, amount,
                            stock.getPriceCents() / 100.0, getIndex(), "Not enough shares to buy");
                }
            } else {
                stock.addShares(amount);
                stock.decreasePricePercent(1.0 + random.nextDouble() * 2.5);
                updateIndexAndCheckCrash();
                result = new TradeResult(
                        brokerName, stock.getName(), TradeResult.Type.SELL, amount,
                        stock.getPriceCents() / 100.0, getIndex(), null);
            }

            // Occasionally trigger market shock
            if (!isHalted() && random.nextDouble() < 0.01) {
                for (Stock s : stocks) {
                    s.getLock().lock();
                    try {
                        s.decreasePricePercent(10.0);
                    } finally {
                        s.getLock().unlock();
                    }
                }
                updateIndexAndCheckCrash();
            }

            return result;
        } finally {
            stockLock.unlock();
        }
    }

    public void printMarketSnapshot() {
        System.out.println("=== MARKET SNAPSHOT ===");
        System.out.println("Index: " + getIndex() + " (crashThreshold=" + crashThreshold + ")");
        for (Stock s : stocks) {
            System.out.println(s);
        }
        System.out.println("Halted: " + marketHalted.get());
        System.out.println("=======================");
    }
}