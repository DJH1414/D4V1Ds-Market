package com.david.market;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;

import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class MarketData {
    public static final String[] TYPES = {
            "Skeleton", "Creeper", "Pig", "Iron Golem", "Zombified Piglin",
            "Blaze", "Spider", "Zombie", "Cow"
    };

    private static final Pattern RECEIVED_PAYMENT = Pattern.compile(
            "^\\s*([A-Za-z0-9_]{1,16})\\s+paid you\\s+\\$([\\d,]+(?:\\.\\d{1,2})?)\\s*$",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern SENT_PAYMENT = Pattern.compile(
            "^\\s*you paid\\s+([A-Za-z0-9_]{1,16})\\s+\\$([\\d,]+(?:\\.\\d{1,2})?)\\s*$",
            Pattern.CASE_INSENSITIVE
    );

    public static final class Holding {
        public int amount;
        public double averageBuy;
        public double averageSell;
        public double startingPrice = 15_000_000;
        public double realizedProfit;
        public int soldCount;
        public double totalSellRevenue;

        public double estimatedUnitValue() {
            if (averageBuy > 0 && averageSell > 0) return (averageBuy + averageSell) / 2.0;
            if (averageBuy > 0) return averageBuy;
            if (averageSell > 0) return averageSell;
            return startingPrice;
        }

        public double value() { return amount * estimatedUnitValue(); }
    }

    public static final class Entry {
        public String id = UUID.randomUUID().toString();
        public String type;
        public String action;
        public int amount;
        public double unitPrice;
        public long createdAt = System.currentTimeMillis();
        public String note = "Manual entry";
        public double total() { return amount * unitPrice; }
    }

    public static final class Payment {
        public String id = UUID.randomUUID().toString();
        // RECEIVED adds to balance; SENT subtracts from balance.
        public String direction;
        public String player;
        public double amount;
        public long createdAt = System.currentTimeMillis();
        public String rawMessage;
    }

    public final Map<String, Holding> holdings = new LinkedHashMap<>();
    public final List<Entry> entries = new ArrayList<>();
    public final List<Payment> payments = new ArrayList<>();
    public double balance = 0;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type TYPE = new TypeToken<MarketData>() {}.getType();
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("davidmarket-data.json");

    public MarketData() {
        for (String type : TYPES) holdings.put(type, new Holding());
    }

    public static MarketData load() {
        try {
            if (Files.exists(FILE)) {
                try (Reader reader = Files.newBufferedReader(FILE)) {
                    MarketData loaded = GSON.fromJson(reader, TYPE);
                    if (loaded != null) {
                        if (loaded.holdings == null) loaded.holdings = new LinkedHashMap<>();
                        if (loaded.entries == null) loaded.entries = new ArrayList<>();
                        if (loaded.payments == null) loaded.payments = new ArrayList<>();
                        for (String type : TYPES) loaded.holdings.putIfAbsent(type, new Holding());
                        loaded.rebuildFromLedgers();
                        return loaded;
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("[D4V1D's Market] Could not load data: " + e.getMessage());
        }
        return new MarketData();
    }

    public void save() {
        try {
            Files.createDirectories(FILE.getParent());
            try (Writer writer = Files.newBufferedWriter(FILE)) { GSON.toJson(this, writer); }
        } catch (Exception e) {
            System.err.println("[D4V1D's Market] Could not save data: " + e.getMessage());
        }
    }

    public double inventoryValue() {
        return holdings.values().stream().mapToDouble(Holding::value).sum();
    }

    public double netWorth() { return balance + inventoryValue(); }
    public int totalSpawnerCount() { return holdings.values().stream().mapToInt(h -> h.amount).sum(); }

    public double totalRealizedProfit() {
        return holdings.values().stream().mapToDouble(h -> h.realizedProfit).sum();
    }

    public String topSpawner() {
        return holdings.entrySet().stream()
                .max(Comparator.comparingDouble(e -> e.getValue().value()))
                .filter(e -> e.getValue().amount > 0)
                .map(Map.Entry::getKey).orElse("None yet");
    }

    public boolean addEntry(String type, String action, int amount, double unitPrice) {
        if (!holdings.containsKey(type) || amount <= 0 || !Double.isFinite(unitPrice) || unitPrice < 0) return false;
        if (!"BUY".equals(action) && !"SELL".equals(action)) return false;

        Holding h = holdings.get(type);
        if ("SELL".equals(action) && amount > h.amount) return false;

        Entry entry = new Entry();
        entry.type = type;
        entry.action = action;
        entry.amount = amount;
        entry.unitPrice = unitPrice;
        entries.add(0, entry);
        applyTrade(entry);
        save();
        return true;
    }

    private void applyTrade(Entry entry) {
        Holding h = holdings.get(entry.type);
        if (h == null) return;

        if ("BUY".equals(entry.action)) {
            double oldCost = h.averageBuy * h.amount;
            h.amount += entry.amount;
            h.averageBuy = h.amount == 0 ? 0 : (oldCost + entry.amount * entry.unitPrice) / h.amount;
            balance -= entry.total();
        } else {
            int sold = entry.amount;
            double costBasis = h.averageBuy;
            h.amount -= sold;
            h.soldCount += sold;
            h.totalSellRevenue += sold * entry.unitPrice;
            h.averageSell = h.soldCount == 0 ? 0 : h.totalSellRevenue / h.soldCount;
            h.realizedProfit += sold * (entry.unitPrice - costBasis);
            balance += entry.total();
        }
    }

    /**
     * Parses the two DonutSMP system-message formats agreed for this mod:
     * "username paid you $amount" and "you paid username $amount".
     * Returns true only when a new payment was recorded.
     */
    public boolean processPaymentMessage(String message) {
        if (message == null) return false;
        String clean = message.trim();
        Matcher received = RECEIVED_PAYMENT.matcher(clean);
        Matcher sent = SENT_PAYMENT.matcher(clean);

        String direction;
        String player;
        String amountText;
        if (received.matches()) {
            direction = "RECEIVED";
            player = received.group(1);
            amountText = received.group(2);
        } else if (sent.matches()) {
            direction = "SENT";
            player = sent.group(1);
            amountText = sent.group(2);
        } else {
            return false;
        }

        double amount;
        try {
            amount = Double.parseDouble(amountText.replace(",", ""));
        } catch (NumberFormatException ignored) {
            return false;
        }
        if (!Double.isFinite(amount) || amount <= 0) return false;

        long now = System.currentTimeMillis();
        // GAME and CHAT hooks can both see the same server line; suppress duplicates.
        for (Payment existing : payments) {
            if (clean.equals(existing.rawMessage) && now - existing.createdAt >= 0
                    && now - existing.createdAt < 5_000) return false;
        }

        Payment payment = new Payment();
        payment.direction = direction;
        payment.player = player;
        payment.amount = amount;
        payment.createdAt = now;
        payment.rawMessage = clean;
        payments.add(0, payment);
        balance += "RECEIVED".equals(direction) ? amount : -amount;
        save();
        return true;
    }

    public void undo(Entry entry) {
        if (entry == null) return;
        entries.removeIf(e -> Objects.equals(e.id, entry.id));
        rebuildFromLedgers();
        save();
    }

    private void rebuildFromLedgers() {
        holdings.clear();
        for (String type : TYPES) holdings.put(type, new Holding());
        balance = 0;

        List<Entry> chronological = new ArrayList<>(entries);
        chronological.sort(Comparator.comparingLong(e -> e.createdAt));
        for (Entry entry : chronological) {
            if (entry == null || entry.type == null || entry.amount <= 0
                    || !Double.isFinite(entry.unitPrice) || entry.unitPrice < 0) continue;
            Holding h = holdings.get(entry.type);
            if (h == null) continue;
            if ("BUY".equals(entry.action)) {
                applyTrade(entry);
            } else if ("SELL".equals(entry.action) && entry.amount <= h.amount) {
                applyTrade(entry);
            }
        }

        for (Payment payment : payments) {
            if (payment == null || !Double.isFinite(payment.amount) || payment.amount <= 0) continue;
            if ("RECEIVED".equals(payment.direction)) balance += payment.amount;
            else if ("SENT".equals(payment.direction)) balance -= payment.amount;
        }
    }
}
