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

public final class MarketData {
    public static final String[] TYPES = {
            "Skeleton", "Creeper", "Pig", "Iron Golem", "Zombified Piglin",
            "Blaze", "Spider", "Zombie", "Cow"
    };

    public static final class Holding {
        public int amount;
        public double averageBuy;
        public double averageSell;
        public double startingPrice = 15_000_000;
        public double realizedProfit;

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

    public final Map<String, Holding> holdings = new LinkedHashMap<>();
    public final List<Entry> entries = new ArrayList<>();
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
                        for (String type : TYPES) loaded.holdings.putIfAbsent(type, new Holding());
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

    public String topSpawner() {
        return holdings.entrySet().stream()
                .max(Comparator.comparingDouble(e -> e.getValue().value()))
                .filter(e -> e.getValue().amount > 0)
                .map(Map.Entry::getKey).orElse("None yet");
    }

    public void addEntry(String type, String action, int amount, double unitPrice) {
        if (!holdings.containsKey(type) || amount <= 0 || unitPrice < 0) return;
        Holding h = holdings.get(type);
        Entry entry = new Entry();
        entry.type = type;
        entry.action = action;
        entry.amount = amount;
        entry.unitPrice = unitPrice;
        entries.add(0, entry);

        if (action.equals("BUY")) {
            double oldCost = h.averageBuy * h.amount;
            h.amount += amount;
            h.averageBuy = h.amount == 0 ? 0 : (oldCost + amount * unitPrice) / h.amount;
            balance -= amount * unitPrice;
        } else {
            int sold = Math.min(amount, h.amount);
            if (sold <= 0) return;
            entry.amount = sold;
            double costBasis = h.averageBuy;
            h.amount -= sold;
            h.soldCount += sold;
            h.totalSellRevenue += sold * unitPrice;
            h.averageSell = h.totalSellRevenue / h.soldCount;
            h.realizedProfit += sold * (unitPrice - costBasis);
            balance += sold * unitPrice;
        }
        save();
    }

    public void undo(Entry entry) {
        // Rebuild all holdings and balance from the remaining transaction ledger.
        entries.removeIf(e -> e.id.equals(entry.id));
        for (String type : TYPES) holdings.put(type, new Holding());
        balance = 0;
        List<Entry> chronological = new ArrayList<>(entries);
        chronological.sort(Comparator.comparingLong(e -> e.createdAt));
        for (Entry e : chronological) applyWithoutLedger(e);
        save();
    }

    private void applyWithoutLedger(Entry e) {
        Holding h = holdings.get(e.type);
        if (h == null) return;
        if (e.action.equals("BUY")) {
            double oldCost = h.averageBuy * h.amount;
            h.amount += e.amount;
            h.averageBuy = (oldCost + e.amount * e.unitPrice) / h.amount;
            balance -= e.total();
        } else {
            int sold = Math.min(e.amount, h.amount);
            h.soldCount += sold;
            h.totalSellRevenue += sold * e.unitPrice;
            h.averageSell = h.soldCount == 0 ? 0 : h.totalSellRevenue / h.soldCount;
            h.realizedProfit += sold * (e.unitPrice - h.averageBuy);
            h.amount -= sold;
            balance += sold * e.unitPrice;
        }
    }
}
