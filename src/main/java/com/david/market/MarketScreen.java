package com.david.market;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

import java.util.Locale;

public class MarketScreen extends Screen {
    private enum Tab { PORTFOLIO, TRADE, HISTORY, SETTINGS }
    private Tab tab = Tab.PORTFOLIO;
    private final MarketData data = DavidMarketClient.DATA;
    private int selectedSpawner = 1;
    private boolean selling = false;
    private EditBox amountBox;
    private EditBox priceBox;
    private float tabBlend = 1f;
    private Tab previousTab = Tab.PORTFOLIO;
    private long lastTabChange = System.currentTimeMillis();

    private static final int BG = 0xF20A0D0B;
    private static final int PANEL = 0xF5101510;
    private static final int PANEL2 = 0xF8171D17;
    private static final int GREEN = 0xFF75F52B;
    private static final int GREEN_DARK = 0xFF285D16;
    private static final int WHITE = 0xFFF3F5F0;
    private static final int MUTED = 0xFF9BA49A;
    private static final int RED = 0xFFFF6262;

    protected MarketScreen() {
        super(Component.literal("D4V1D's Market"));
    }

    @Override
    protected void init() {
        rebuildFields();
    }

    private void rebuildFields() {
        clearWidgets();
        if (tab == Tab.TRADE) {
            int right = this.width / 2 + 130;
            amountBox = new EditBox(this.font, right, this.height / 2 - 35, 145, 22, Component.literal("Amount"));
            amountBox.setValue("1");
            amountBox.setFilter(s -> s.matches("\\d{0,9}"));
            priceBox = new EditBox(this.font, right, this.height / 2 + 12, 145, 22, Component.literal("Price"));
            priceBox.setValue("15000000");
            priceBox.setFilter(s -> s.matches("\\d{0,15}"));
            addRenderableWidget(amountBox);
            addRenderableWidget(priceBox);
        }
    }

    private void setTab(Tab next) {
        if (tab == next) return;
        previousTab = tab;
        tab = next;
        tabBlend = 0f;
        lastTabChange = System.currentTimeMillis();
        rebuildFields();
    }

    @Override
    public void tick() {
        super.tick();
        tabBlend = Math.min(1f, (System.currentTimeMillis() - lastTabChange) / 190f);
    }

    private void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.fill(x, y, x + w, y + 2, GREEN);
        g.fill(x, y + h - 2, x + w, y + h, GREEN_DARK);
        g.fill(x, y, x + 2, y + h, GREEN_DARK);
        g.fill(x + w - 2, y, x + w, y + h, GREEN_DARK);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(this.font, Component.literal(s), x, y, color, false);
    }

    private String money(double value) {
        if (Math.abs(value) >= 1_000_000_000) return String.format(Locale.US, "%.2fB", value / 1_000_000_000);
        if (Math.abs(value) >= 1_000_000) return String.format(Locale.US, "%.1fM", value / 1_000_000);
        if (Math.abs(value) >= 1_000) return String.format(Locale.US, "%.1fK", value / 1_000);
        return String.format(Locale.US, "%.0f", value);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        // The custom dashboard draws its own backdrop below. Calling Screen.renderBackground
        // here triggers Minecraft's frame blur a second time on 1.21.11.
        int w = Math.min(900, this.width - 30);
        int h = Math.min(520, this.height - 30);
        int x = (this.width - w) / 2;
        int y = (this.height - h) / 2;
        g.fill(0, 0, this.width, this.height, 0x99000000);
        panel(g, x, y, w, h);

        // Header
        g.fill(x + 2, y + 2, x + w - 2, y + 58, 0xF9080B09);
        g.fill(x + 2, y + 57, x + w - 2, y + 59, GREEN);
        g.fill(x + 16, y + 12, x + 54, y + 48, 0xFF5865F2);
        text(g, "D", x + 29, y + 23, WHITE);
        text(g, "Join our Discord", x + 66, y + 13, WHITE);
        text(g, "Join D4V1D's Market", x + 66, y + 31, MUTED);
        text(g, "↗", x + 226, y + 21, WHITE);
        text(g, "D4V1D's Market", x + w - 220, y + 19, GREEN);

        int sideX = x + 16, sideY = y + 76, sideW = 176;
        String[] labels = {"Portfolio", "Buy / Sell", "Transaction History", "Settings"};
        Tab[] tabs = {Tab.PORTFOLIO, Tab.TRADE, Tab.HISTORY, Tab.SETTINGS};
        String[] icons = {"▥", "⇄", "◷", "⚙"};
        for (int i = 0; i < tabs.length; i++) {
            int by = sideY + i * 54;
            boolean active = tab == tabs[i];
            boolean hover = mouseX >= sideX && mouseX <= sideX + sideW && mouseY >= by && mouseY <= by + 46;
            g.fill(sideX, by, sideX + sideW, by + 46, active ? 0xFF244B12 : (hover ? 0xFF172317 : PANEL2));
            g.fill(sideX, by, sideX + (active ? 4 : 1), by + 46, active ? GREEN : GREEN_DARK);
            text(g, icons[i], sideX + 13, by + 15, GREEN);
            text(g, labels[i], sideX + 40, by + 16, WHITE);
        }

        int cx = sideX + sideW + 16;
        int cw = x + w - 18 - cx;
        int top = y + 76;
        int contentHeight = h - 130;
        g.pose().pushMatrix();
        float alpha = Mth.clamp(tabBlend, 0f, 1f);
        g.pose().translate((1f - alpha) * 18f, 0f);
        renderTab(g, cx, top, cw, contentHeight, mouseX, mouseY);
        g.pose().popMatrix();

        text(g, "Know your inventory. Own your market.", x + w / 2 - 112, y + h - 24, MUTED);
        super.render(g, mouseX, mouseY, delta);
    }

    private void renderTab(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        panel(g, x, y, w, h);
        if (tab == Tab.PORTFOLIO) renderPortfolio(g, x, y, w, h);
        else if (tab == Tab.TRADE) renderTrade(g, x, y, w, h);
        else if (tab == Tab.HISTORY) renderHistory(g, x, y, w, h);
        else renderSettings(g, x, y, w, h);
    }

    private void renderPortfolio(GuiGraphics g, int x, int y, int w, int h) {
        text(g, "Portfolio", x + 20, y + 16, WHITE);
        text(g, money(data.netWorth()), x + 20, y + 53, GREEN);
        text(g, "TOTAL NETWORTH", x + 20, y + 78, MUTED);
        g.fill(x + 18, y + 103, x + w - 18, y + 104, 0xFF384137);
        text(g, "Liquid balance", x + 24, y + 120, WHITE);
        text(g, money(data.balance), x + w - 100, y + 120, WHITE);
        text(g, "Spawner inventory", x + 24, y + 151, WHITE);
        text(g, money(data.inventoryValue()), x + w - 100, y + 151, WHITE);

        String top = data.topSpawner();
        MarketData.Holding holding = data.holdings.get(top);
        int cardY = y + 185;
        g.fill(x + 18, cardY, x + w - 18, cardY + 94, 0xFF101B0E);
        g.fill(x + 18, cardY, x + w - 18, cardY + 2, GREEN);
        text(g, top.equals("None yet") ? "No spawners tracked yet" : top + " Spawners", x + 34, cardY + 17, WHITE);
        if (holding != null && holding.amount > 0) {
            text(g, holding.amount + " owned  •  " + money(holding.value()) + " value", x + 34, cardY + 39, MUTED);
            double inventoryShare = data.inventoryValue() <= 0 ? 0 : holding.value() / data.inventoryValue() * 100;
            double netShare = data.netWorth() <= 0 ? 0 : holding.value() / data.netWorth() * 100;
            text(g, String.format(Locale.US, "%.1f%% of spawners", inventoryShare), x + 34, cardY + 65, GREEN);
            text(g, String.format(Locale.US, "%.1f%% of networth", netShare), x + w - 170, cardY + 65, GREEN);
        } else {
            text(g, "Add trades to see your largest holding.", x + 34, cardY + 42, MUTED);
        }
        text(g, "Total spawners", x + 24, cardY + 113, WHITE);
        text(g, String.valueOf(data.totalSpawnerCount()), x + w - 110, cardY + 113, WHITE);
        double profit = data.totalRealizedProfit();
        text(g, "Realized profit", x + 24, cardY + 139, WHITE);
        text(g, (profit >= 0 ? "+" : "") + money(profit), x + w - 110, cardY + 139, profit >= 0 ? GREEN : RED);
        text(g, "Values are estimates based on your tracked trades.", x + 24, y + h - 24, MUTED);
    }

    private void renderTrade(GuiGraphics g, int x, int y, int w, int h) {
        text(g, "Buy / Sell Spawners", x + 20, y + 16, WHITE);
        int left = x + 20;
        int gridY = y + 58;
        for (int i = 0; i < MarketData.TYPES.length; i++) {
            int col = i % 3, row = i / 3;
            int bx = left + col * 94, by = gridY + row * 62;
            boolean selected = i == selectedSpawner;
            g.fill(bx, by, bx + 86, by + 54, selected ? 0xFF234916 : PANEL2);
            g.fill(bx, by, bx + 86, by + 2, selected ? GREEN : GREEN_DARK);
            text(g, MarketData.TYPES[i], bx + 7, by + 20, WHITE);
        }
        int rx = x + 310;
        text(g, selling ? "SELL MODE" : "BUY MODE", rx, y + 58, GREEN);
        text(g, "Amount", rx, y + 91, MUTED);
        text(g, "Price per spawner", rx, y + 139, MUTED);
        text(g, "Total: " + money(parse(amountBox, 1) * parse(priceBox, 15_000_000)), rx, y + 193, GREEN);
        text(g, "Choose a spawner, enter amount and unit price.", x + 20, y + h - 48, MUTED);
        text(g, "Click BUY / SELL below to record the trade.", x + 20, y + h - 30, MUTED);
        int btnY = y + h - 68;
        g.fill(rx, btnY, x + w - 20, btnY + 34, GREEN_DARK);
        text(g, selling ? "SELL SPAWNERS" : "BUY SPAWNERS", rx + 18, btnY + 11, WHITE);
        g.fill(rx + 135, y + 70, rx + 250, y + 94, 0xFF202820);
        text(g, "Toggle: S", rx + 150, y + 78, MUTED);
    }

    private double parse(EditBox box, double fallback) {
        if (box == null) return fallback;
        try { return Double.parseDouble(box.getValue()); } catch (Exception ignored) { return fallback; }
    }

    private void renderHistory(GuiGraphics g, int x, int y, int w, int h) {
        text(g, "Transaction History", x + 20, y + 16, WHITE);
        int rowY = y + 50;
        int shown = 0;
        for (int i = 0; i < data.payments.size() && shown < 7; i++) {
            MarketData.Payment p = data.payments.get(i);
            int yy = rowY + shown * 42;
            g.fill(x + 14, yy, x + w - 14, yy + 36, PANEL2);
            boolean incoming = "RECEIVED".equals(p.direction);
            text(g, (incoming ? "PAYMENT IN  " : "PAYMENT OUT  ") + p.player, x + 24, yy + 8, WHITE);
            text(g, (incoming ? "+" : "-") + money(p.amount), x + w - 130, yy + 8, incoming ? GREEN : RED);
            shown++;
        }
        for (int i = 0; i < data.entries.size() && shown < 7; i++) {
            MarketData.Entry e = data.entries.get(i);
            int yy = rowY + shown * 42;
            g.fill(x + 14, yy, x + w - 14, yy + 36, PANEL2);
            text(g, e.action + "  " + e.amount + "x " + e.type, x + 24, yy + 8, WHITE);
            text(g, money(e.total()), x + w - 130, yy + 8, e.action.equals("BUY") ? RED : GREEN);
            text(g, "X", x + w - 38, yy + 8, RED);
            shown++;
        }
        if (shown == 0) text(g, "No transactions yet. Add a trade or receive a payment.", x + 20, rowY + 20, MUTED);
        text(g, "Payments are automatic. Select a trade row's X to undo it.", x + 20, y + h - 28, MUTED);
    }

    private void renderSettings(GuiGraphics g, int x, int y, int w, int h) {
        text(g, "Settings", x + 20, y + 16, WHITE);
        text(g, "Open dashboard: 6", x + 24, y + 58, WHITE);
        text(g, "Discord invite: discord.gg/davids-market", x + 24, y + 88, WHITE);
        text(g, "Data file: config/davidmarket-data.json", x + 24, y + 118, MUTED);
        text(g, "Your data is stored locally on this computer.", x + 24, y + 158, MUTED);
        text(g, "Automatic DonutSMP payment detection is enabled.", x + 24, y + 188, GREEN);
        text(g, "Recognises: username paid you $amount", x + 24, y + 218, MUTED);
        text(g, "and: you paid username $amount", x + 24, y + 238, MUTED);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubleClick) {
        double mouseX = click.x();
        double mouseY = click.y();
        int button = click.button();
        int w = Math.min(900, this.width - 30), h = Math.min(520, this.height - 30);
        int x = (this.width - w) / 2, y = (this.height - h) / 2;
        int sideX = x + 16, sideY = y + 76, sideW = 176;
        Tab[] tabs = {Tab.PORTFOLIO, Tab.TRADE, Tab.HISTORY, Tab.SETTINGS};
        for (int i = 0; i < tabs.length; i++) {
            int by = sideY + i * 54;
            if (mouseX >= sideX && mouseX <= sideX + sideW && mouseY >= by && mouseY <= by + 46) {
                setTab(tabs[i]);
                return true;
            }
        }

        int cx = sideX + sideW + 16, cw = x + w - 18 - cx, top = y + 76;
        if (tab == Tab.TRADE) {
            int left = cx + 20, gridY = top + 58;
            for (int i = 0; i < MarketData.TYPES.length; i++) {
                int bx = left + (i % 3) * 94, by = gridY + (i / 3) * 62;
                if (mouseX >= bx && mouseX <= bx + 86 && mouseY >= by && mouseY <= by + 54) {
                    selectedSpawner = i;
                    return true;
                }
            }
            int rx = cx + 310, btnY = top + (h - 130) - 68;
            if (mouseX >= rx + 135 && mouseX <= rx + 250 && mouseY >= top + 70 && mouseY <= top + 94) {
                selling = !selling;
                return true;
            }
            if (mouseX >= rx && mouseX <= x + w - 38 && mouseY >= btnY && mouseY <= btnY + 34) {
                int amount = (int) parse(amountBox, 1);
                double price = parse(priceBox, 15_000_000);
                if (amount > 0 && price >= 0) {
                    data.addEntry(MarketData.TYPES[selectedSpawner], selling ? "SELL" : "BUY", amount, price);
                }
                return true;
            }
        } else if (tab == Tab.HISTORY) {
            int rowY = top + 50;
            int paymentRows = Math.min(7, data.payments.size());
            int visibleTradeRows = Math.min(7 - paymentRows, data.entries.size());
            for (int i = 0; i < visibleTradeRows; i++) {
                int yy = rowY + (paymentRows + i) * 42;
                if (mouseX >= cx + cw - 52 && mouseX <= cx + cw - 14 && mouseY >= yy && mouseY <= yy + 36) {
                    data.undo(data.entries.get(i));
                    return true;
                }
            }
        }

        if (mouseY >= y + 10 && mouseY <= y + 52 && mouseX >= x + 12 && mouseX <= x + 270) {
            DavidMarketClient.openDiscord();
            return true;
        }
        return super.mouseClicked(click, doubleClick);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
