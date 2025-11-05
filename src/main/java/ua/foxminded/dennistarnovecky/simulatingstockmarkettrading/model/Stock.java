package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.model;

import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.ReentrantLock;

public class Stock {
    private final String name;
    private final AtomicInteger priceCents;
    private final AtomicInteger availableShares;
    private final ReentrantLock lock = new ReentrantLock();

    public Stock(String name, int initialPriceCents, int initialQuantity) {
        this.name = name;
        this.priceCents = new AtomicInteger(initialPriceCents);
        this.availableShares = new AtomicInteger(initialQuantity);
    }

    public String getName() {
        return name;
    }

    public int getPriceCents() {
        return priceCents.get();
    }

    public int getAvailableShares() {
        return availableShares.get();
    }

    public ReentrantLock getLock() {
        return lock;
    }

    public void increasePricePercent(double percent) {
        int oldPrice = priceCents.get();
        int newPrice = (int) Math.max(1, Math.round(oldPrice * (1.0 + percent / 100.0)));
        priceCents.set(newPrice);
    }

    public void decreasePricePercent(double percent) {
        int oldPrice = priceCents.get();
        int newPrice = (int) Math.max(1, Math.round(oldPrice * (1.0 - percent / 100.0)));
        priceCents.set(newPrice);
    }

    public void addShares(int amount) {
        availableShares.addAndGet(amount);
    }

    public boolean removeSharesIfAvailable(int amount) {
        while (true) {
            int current = availableShares.get();
            if (current < amount) {
                return false;
            }
            if (availableShares.compareAndSet(current, current - amount)) {
                return true;
            }
        }
    }

    @Override
    public String toString() {
        return "Stock{" +
                "name='" + name + '\'' +
                ", price=" + (getPriceCents() / 100.0) +
                ", availableShares=" + availableShares.get() +
                '}';
    }
}