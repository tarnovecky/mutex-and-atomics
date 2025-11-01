package ua.foxminded.dennistarnovecky.simulatingstockmarkettrading.core;

public class TradeResult {
    public enum Type { BUY, SELL, SKIPPED, HALTED }

    private final String brokerName;
    private final String stockName;
    private final Type type;
    private final int amount;
    private final double stockPriceAfter;
    private final double marketIndexAfter;
    private final String note;

    public TradeResult(String brokerName,
                        String stockName,
                        Type type,
                        int amount,
                        double stockPriceAfter,
                        double marketIndexAfter,
                        String note) {
        this.brokerName = brokerName;
        this.stockName = stockName;
        this.type = type;
        this.amount = amount;
        this.stockPriceAfter = stockPriceAfter;
        this.marketIndexAfter = marketIndexAfter;
        this.note = note;
    }

    @Override
    public String toString() {
        return "[" + type + "] " + brokerName +
                " stock=" + stockName +
                " amount=" + amount +
                " priceAfter=" + stockPriceAfter +
                " indexAfter=" + marketIndexAfter +
                (note == null ? "" : " (" + note + ")");
    }
}
