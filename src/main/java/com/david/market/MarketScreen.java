package com.david.market;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.Locale;

public class MarketScreen extends Screen {
    private enum Tab { PORTFOLIO, TRADE, HISTORY, SETTINGS }

    private Tab tab = Tab.PORTFOLIO;
    private final MarketData data = DavidMarketClient.DATA;
    private int selectedSpawner = 1;
    private boolean selling;
    private EditBox amountBox;
    private EditBox priceBox;
    private long lastTabChange = System.currentTimeMillis();

    private static final int ROOT = 0xF20B0F14;
    private static final int PANEL = 0xF2131922;
    private static final int PANEL_HOVER = 0xFF1B2530;
    private static final int PANEL_SOFT = 0xFF171E27;
    private static final int BORDER = 0xFF293440;
    private static final int GREEN = 0xFF00D68F;
    private static final int GREEN_SOFT = 0xFF123D32;
    private static final int RED = 0xFFFF5263;
    private static final int RED_SOFT = 0xFF3A2029;
    private static final int WHITE = 0xFFF1F5F8;
    private static final int MUTED = 0xFF8996A5;
    private static final int FAINT = 0xFF566270;

    protected MarketScreen() {
        super(Component.literal("D4V1D's Market"));
    }

    private int rootX() { return (this.width - Math.min(980, this.width - 24)) / 2; }
    private int rootY() { return (this.height - Math.min(570, this.height - 24)) / 2; }
    private int rootW() { return Math.min(980, this.width - 24); }
    private int rootH() { return Math.min(570, this.height - 24); }
    private int sidebarWidth() { return this.width < 820 ? 54 : 184; }
    private int contentX() { return rootX() + sidebarWidth(); }
    private int contentY() { return rootY() + 76; }
    private int contentW() { return rootW() - sidebarWidth() - 20; }
    private int contentH() { return rootH() - 98; }

    @Override
    protected void init() {
        rebuildFields();
    }

    private void rebuildFields() {
        clearWidgets();
        amountBox = null;
        priceBox = null;
        if (tab != Tab.TRADE) return;

        int w = contentW();
        int gap = 10;
        int leftW = Math.min(370, Math.max(250, (w - gap) * 48 / 100));
        leftW = Math.min(leftW, w - 190);
        int rx = contentX() + leftW + gap;
        int rw = w - leftW - gap;
        int fieldW = Math.max(1, rw - 36);
        amountBox = new EditBox(this.font, rx + 18, contentY() + 156, fieldW, 24, Component.literal("Amount"));
        amountBox.setValue("1");
        amountBox.setFilter(s -> s.matches("\\d{0,9}"));
        amountBox.setBordered(false);
        amountBox.setTextColor(WHITE);
        priceBox = new EditBox(this.font, rx + 18, contentY() + 217, fieldW, 24, Component.literal("Unit price"));
        priceBox.setValue("15000000");
        priceBox.setFilter(s -> s.matches("\\d{0,15}"));
        priceBox.setBordered(false);
        priceBox.setTextColor(WHITE);
        addRenderableWidget(amountBox);
        addRenderableWidget(priceBox);
    }

    private void setTab(Tab next) {
        if (tab == next) return;
        tab = next;
        lastTabChange = System.currentTimeMillis();
        rebuildFields();
    }

    private void panel(GuiGraphics g, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        rounded(g, x, y, w, h, BORDER);
        rounded(g, x + 1, y + 1, w - 2, h - 2, PANEL);
    }

    private void rounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.min(5, Math.min(w / 2, h / 2));
        for (int row = 0; row < h; row++) {
            int inset = row < r ? r - row : row >= h - r ? row - (h - r) + 1 : 0;
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    private void card(GuiGraphics g, int x, int y, int w, int h, boolean hover) {
        if (w <= 0 || h <= 0) return;
        rounded(g, x, y, w, h, BORDER);
        rounded(g, x + 1, y + 1, w - 2, h - 2, hover ? PANEL_HOVER : PANEL);
    }

    private void label(GuiGraphics g, String s, int x, int y) {
        g.drawString(this.font, Component.literal(s), x, y, MUTED, false);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(this.font, Component.literal(s), x, y, color, true);
    }

    private void rightText(GuiGraphics g, String s, int right, int y, int color) {
        text(g, s, right - this.font.width(s), y, color);
    }

    private String money(double value) {
        if (!Double.isFinite(value)) return "—";
        if (Math.abs(value) >= 1_000_000_000) return String.format(Locale.US, "%.2fB", value / 1_000_000_000);
        if (Math.abs(value) >= 1_000_000) return String.format(Locale.US, "%.1fM", value / 1_000_000);
        if (Math.abs(value) >= 1_000) return String.format(Locale.US, "%.1fK", value / 1_000);
        return String.format(Locale.US, "%.0f", value);
    }

    private boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx <= x + w && my >= y && my <= y + h;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        int x = rootX(), y = rootY(), w = rootW(), h = rootH();
        g.fill(0, 0, this.width, this.height, 0xB9000000);
        // Subtle ambient corner accents, rather than Minecraft's default menu backdrop.
        g.fill(0, 0, this.width, 2, 0xFF101820);
        g.fill(x, y, x + w, y + h, ROOT);
        g.fill(x, y, x + w, y + 1, BORDER);
        g.fill(x, y + h - 1, x + w, y + h, BORDER);
        g.fill(x, y, x + 1, y + h, BORDER);
        g.fill(x + w - 1, y, x + w, y + h, BORDER);

        // Top application bar.
        g.fill(x + 1, y + 1, x + w - 1, y + 58, 0xFF10161E);
        g.fill(x + 1, y + 57, x + w - 1, y + 58, 0xFF26323E);
        g.fill(x + 18, y + 14, x + 48, y + 44, GREEN_SOFT);
        text(g, "D", x + 29, y + 24, GREEN);
        text(g, "D4V1D's MARKET", x + 60, y + 15, WHITE);
        label(g, "DONUTSMP PORTFOLIO TERMINAL", x + 60, y + 32);
        int statusX = x + w - 174;
        g.fill(statusX, y + 22, statusX + 7, y + 29, GREEN);
        label(g, "LOCAL DATA  •  ONLINE", statusX + 15, y + 22);
        label(g, "v1.0", x + w - 50, y + 22);

        // Sidebar.
        boolean compactNav = this.width < 820;
        int sx = x + 10, sy = y + 76, sw = compactNav ? 40 : 154;
        if (!compactNav) label(g, "WORKSPACE", sx + 10, sy - 10);
        String[] names = {"Portfolio", "Buy / Sell", "History", "Settings"};
        String[] glyphs = {"▦", "↔", "≡", "⚙"};
        Tab[] tabs = {Tab.PORTFOLIO, Tab.TRADE, Tab.HISTORY, Tab.SETTINGS};
        for (int i = 0; i < tabs.length; i++) {
            int by = sy + 10 + i * 48;
            boolean active = tab == tabs[i];
            boolean hover = inside(mouseX, mouseY, sx, by, sw, 40);
            if (active || hover) rounded(g, sx, by, sw, 40, active ? GREEN_SOFT : PANEL_HOVER);
            if (active) g.fill(sx, by + 7, sx + 2, by + 33, GREEN);
            text(g, glyphs[i], compactNav ? sx + 14 : sx + 12, by + 13, active ? GREEN : MUTED);
            if (!compactNav) text(g, names[i], sx + 38, by + 14, active ? WHITE : MUTED);
        }

        // Sidebar account summary.
        if (!compactNav) {
            int footY = y + h - 94;
            panel(g, sx, footY, sw, 76);
            label(g, "TRACKED ASSETS", sx + 10, footY + 11);
            text(g, String.valueOf(data.totalSpawnerCount()), sx + 10, footY + 29, WHITE);
            label(g, "SPAWNERS", sx + 10, footY + 49);
            g.fill(sx + sw - 24, footY + 30, sx + sw - 14, footY + 40, GREEN);
        }

        int cx = contentX(), cy = contentY(), cw = contentW(), ch = contentH();
        float slide = Math.min(1f, (System.currentTimeMillis() - lastTabChange) / 180f);
        g.pose().pushMatrix();
        g.pose().translate((1f - slide) * 8f, 0f);
        if (tab == Tab.PORTFOLIO) renderPortfolio(g, cx, cy, cw, ch, mouseX, mouseY);
        else if (tab == Tab.TRADE) renderTrade(g, cx, cy, cw, ch, mouseX, mouseY);
        else if (tab == Tab.HISTORY) renderHistory(g, cx, cy, cw, ch, mouseX, mouseY);
        else renderSettings(g, cx, cy, cw, ch, mouseX, mouseY);
        g.pose().popMatrix();

        label(g, "KNOW YOUR INVENTORY. OWN YOUR MARKET.", x + w / 2 - 116, y + h - 17);
        super.render(g, mouseX, mouseY, delta);
    }

    private void renderPortfolio(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        text(g, "Portfolio overview", x + 2, y + 2, WHITE);
        label(g, "Your DonutSMP assets at a glance", x + 2, y + 18);

        int heroY = y + 42;
        card(g, x, heroY, w, 112, inside(mx, my, x, heroY, w, 112));
        label(g, "TOTAL NET WORTH", x + 18, heroY + 17);
        text(g, money(data.netWorth()), x + 18, heroY + 42, WHITE);
        label(g, "BALANCE + ESTIMATED SPAWNER VALUE", x + 20, heroY + 79);
        g.fill(x + w - 176, heroY + 19, x + w - 175, heroY + 91, BORDER);
        label(g, "PORTFOLIO STATUS", x + w - 158, heroY + 24);
        g.fill(x + w - 158, heroY + 48, x + w - 151, heroY + 55, GREEN);
        text(g, "Tracking active", x + w - 142, heroY + 47, GREEN);
        label(g, "Updated locally from trades and payments", x + w - 158, heroY + 68);

        int gap = 10;
        int statW = (w - gap * 2) / 3;
        int statY = heroY + 122;
        drawStat(g, x, statY, statW, 66, "LIQUID BALANCE", money(data.balance), data.balance >= 0 ? GREEN : RED, mx, my);
        drawStat(g, x + statW + gap, statY, statW, 66, "SPAWNER VALUE", money(data.inventoryValue()), WHITE, mx, my);
        double profit = data.totalRealizedProfit();
        drawStat(g, x + (statW + gap) * 2, statY, statW, 66, "REALIZED PROFIT", (profit >= 0 ? "+" : "") + money(profit), profit >= 0 ? GREEN : RED, mx, my);

        int lowerY = statY + 77;
        int leftW = (w - gap) * 2 / 3;
        card(g, x, lowerY, leftW, h - (lowerY - y), inside(mx, my, x, lowerY, leftW, h - (lowerY - y)));
        text(g, "SPAWNER ALLOCATION", x + 15, lowerY + 13, WHITE);
        label(g, "Estimated value by tracked type", x + 15, lowerY + 29);
        double total = Math.max(1, data.inventoryValue());
        int rowY = lowerY + 51;
        for (int i = 0; i < MarketData.TYPES.length; i++) {
            String type = MarketData.TYPES[i];
            MarketData.Holding holding = data.holdings.get(type);
            if (holding == null) continue;
            int yy = rowY + i * 25;
            if (yy + 18 > y + h - 8) break;
            text(g, type, x + 15, yy + 3, WHITE);
            label(g, holding.amount + "x", x + 120, yy + 3);
            int barX = x + 174, barW = Math.max(28, leftW - 270);
            g.fill(barX, yy + 5, barX + barW, yy + 12, 0xFF27313C);
            int fill = (int) (barW * Math.max(0, Math.min(1, holding.value() / total)));
            if (fill > 0) g.fill(barX, yy + 5, barX + fill, yy + 12, GREEN);
            rightText(g, money(holding.value()), x + leftW - 15, yy + 3, WHITE);
        }

        int rx = x + leftW + gap;
        int rw = w - leftW - gap;
        card(g, rx, lowerY, rw, h - (lowerY - y), inside(mx, my, rx, lowerY, rw, h - (lowerY - y)));
        text(g, "TOP HOLDING", rx + 14, lowerY + 13, WHITE);
        String top = data.topSpawner();
        MarketData.Holding topHolding = data.holdings.get(top);
        if (topHolding != null && topHolding.amount > 0) {
            text(g, top, rx + 14, lowerY + 47, GREEN);
            text(g, money(topHolding.value()), rx + 14, lowerY + 73, WHITE);
            label(g, topHolding.amount + " spawners owned", rx + 14, lowerY + 91);
            double share = data.inventoryValue() <= 0 ? 0 : topHolding.value() / data.inventoryValue() * 100;
            int holdingPanelH = h - (lowerY - y);
            if (holdingPanelH >= 145) {
                g.fill(rx + 14, lowerY + 116, rx + rw - 14, lowerY + 123, 0xFF27313C);
                int sw = (int) ((rw - 28) * Math.max(0, Math.min(1, share / 100)));
                if (sw > 0) g.fill(rx + 14, lowerY + 116, rx + 14 + sw, lowerY + 123, GREEN);
                label(g, String.format(Locale.US, "%.1f%% of inventory", share), rx + 14, lowerY + 135);
            } else {
                label(g, String.format(Locale.US, "%.1f%% of inventory", share), rx + 14, lowerY + 111);
            }
        } else {
            label(g, "No holdings yet.", rx + 14, lowerY + 52);
            label(g, "Record a buy to begin", rx + 14, lowerY + 68);
            label(g, "tracking your portfolio.", rx + 14, lowerY + 81);
        }
        label(g, data.totalSpawnerCount() + " total spawners tracked", rx + 14, y + h - 18);
    }

    private void drawStat(GuiGraphics g, int x, int y, int w, int h, String title, String value, int color, int mx, int my) {
        card(g, x, y, w, h, inside(mx, my, x, y, w, h));
        label(g, title, x + 12, y + 12);
        text(g, value, x + 12, y + 34, color);
    }

    private void renderTrade(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        text(g, "Buy / Sell", x + 2, y + 2, WHITE);
        label(g, "Record a spawner trade in your local portfolio", x + 2, y + 18);
        int py = y + 42;
        int panelH = h - 42;
        int gap = 10;
        int leftW = Math.min(370, Math.max(250, (w - gap) * 48 / 100));
        leftW = Math.min(leftW, w - 190);
        card(g, x, py, leftW, panelH, inside(mx, my, x, py, leftW, panelH));
        text(g, "SELECT SPAWNER", x + 15, py + 15, WHITE);
        label(g, "Choose which asset to trade", x + 15, py + 31);
        int gx = x + 15, gy = py + 54, gapX = 8, gapY = 8;
        int cellW = Math.max(32, (leftW - 38) / 3), cellH = 68;
        for (int i = 0; i < MarketData.TYPES.length; i++) {
            int bx = gx + (i % 3) * (cellW + gapX);
            int by = gy + (i / 3) * (cellH + gapY);
            boolean selected = selectedSpawner == i;
            boolean hover = inside(mx, my, bx, by, cellW, cellH);
            g.fill(bx, by, bx + cellW, by + cellH, selected ? GREEN_SOFT : (hover ? PANEL_HOVER : PANEL_SOFT));
            g.fill(bx, by, bx + cellW, by + 1, selected ? GREEN : BORDER);
            text(g, MarketData.TYPES[i], bx + 9, by + 12, selected ? GREEN : WHITE);
            MarketData.Holding holding = data.holdings.get(MarketData.TYPES[i]);
            label(g, (holding == null ? 0 : holding.amount) + " owned", bx + 9, by + 37);
            label(g, money(holding == null ? 0 : holding.value()), bx + 9, by + 51);
        }

        int rx = x + leftW + gap;
        int rw = w - leftW - gap;
        card(g, rx, py, rw, panelH, inside(mx, my, rx, py, rw, panelH));
        text(g, "TRADE DETAILS", rx + 16, py + 15, WHITE);
        label(g, "Set the amount and unit price", rx + 16, py + 31);
        int toggleY = py + 54;
        int half = (rw - 42) / 2;
        button(g, rx + 16, toggleY, half, 29, "BUY", !selling, mx, my, GREEN);
        button(g, rx + 26 + half, toggleY, half, 29, "SELL", selling, mx, my, RED);
        label(g, "AMOUNT", rx + 18, py + 97);
        inputBackground(g, rx + 16, py + 109, rw - 32, 34);
        label(g, "UNIT PRICE ($)", rx + 18, py + 158);
        inputBackground(g, rx + 16, py + 170, rw - 32, 34);
        double amount = parse(amountBox, 1);
        double unitPrice = parse(priceBox, 15_000_000);
        double total = amount * unitPrice;
        label(g, "ESTIMATED TOTAL", rx + 18, py + 222);
        text(g, money(total), rx + 18, py + 241, WHITE);
        int btnY = py + panelH - 52;
        button(g, rx + 16, btnY, Math.max(1, rw - 32), 36, selling ? "CONFIRM SELL" : "CONFIRM BUY", true, mx, my, selling ? RED : GREEN);
    }

    private void inputBackground(GuiGraphics g, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        rounded(g, x, y, w, h, BORDER);
        rounded(g, x + 1, y + 1, w - 2, h - 2, 0xFF0D131A);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String name, boolean active, int mx, int my, int accent) {
        boolean hover = inside(mx, my, x, y, w, h);
        if (w <= 0 || h <= 0) return;
        int bg = active ? (accent == RED ? RED_SOFT : GREEN_SOFT) : (hover ? PANEL_HOVER : PANEL_SOFT);
        rounded(g, x, y, w, h, active ? accent : BORDER);
        rounded(g, x + 1, y + 1, w - 2, h - 2, bg);
        int tx = x + (w - this.font.width(name)) / 2;
        text(g, name, tx, y + (h - 8) / 2, active ? accent : WHITE);
    }

    private double parse(EditBox box, double fallback) {
        if (box == null) return fallback;
        try { return Double.parseDouble(box.getValue()); }
        catch (Exception ignored) { return fallback; }
    }

    private void renderHistory(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        text(g, "Transaction history", x + 2, y + 2, WHITE);
        label(g, "Payments detected from chat and manually recorded trades", x + 2, y + 18);
        int top = y + 43;
        card(g, x, top, w, h - 43, false);
        label(g, "TYPE / PLAYER", x + 16, top + 13);
        label(g, "DETAILS", x + w / 2, top + 13);
        rightText(g, "AMOUNT", x + w - 18, top + 13, MUTED);
        int count = 0;
        for (int i = 0; i < data.payments.size() && count < 8; i++) {
            MarketData.Payment p = data.payments.get(i);
            int yy = top + 34 + count * 38;
            if (yy + 32 > y + h - 8) break;
            g.fill(x + 10, yy, x + w - 10, yy + 32, (count % 2 == 0) ? PANEL_SOFT : 0xFF151C25);
            boolean incoming = "RECEIVED".equals(p.direction);
            text(g, incoming ? "PAYMENT IN" : "PAYMENT OUT", x + 18, yy + 5, incoming ? GREEN : RED);
            label(g, p.player, x + 18, yy + 18);
            label(g, "Automatic chat detection", x + w / 2, yy + 10);
            rightText(g, (incoming ? "+" : "-") + money(p.amount), x + w - 18, yy + 10, incoming ? GREEN : RED);
            count++;
        }
        for (int i = 0; i < data.entries.size() && count < 8; i++) {
            MarketData.Entry e = data.entries.get(i);
            int yy = top + 34 + count * 38;
            if (yy + 32 > y + h - 8) break;
            g.fill(x + 10, yy, x + w - 10, yy + 32, (count % 2 == 0) ? PANEL_SOFT : 0xFF151C25);
            boolean buy = "BUY".equals(e.action);
            text(g, e.action + " " + e.type, x + 18, yy + 5, WHITE);
            label(g, e.amount + " units  •  " + money(e.unitPrice) + " each", x + 18, yy + 18);
            label(g, "Manual portfolio entry", x + w / 2, yy + 10);
            rightText(g, (buy ? "-" : "+") + money(e.total()), x + w - 48, yy + 10, buy ? RED : GREEN);
            text(g, "×", x + w - 30, yy + 10, RED);
            count++;
        }
        if (count == 0) {
            text(g, "No transactions recorded", x + 18, top + 60, WHITE);
            label(g, "Payments will appear here automatically when detected in DonutSMP chat.", x + 18, top + 79);
        }
        label(g, "Trade entries can be undone with the × on the right.", x + 16, y + h - 18);
    }

    private void renderSettings(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        text(g, "Settings", x + 2, y + 2, WHITE);
        label(g, "Local preferences and connection status", x + 2, y + 18);
        int py = y + 43;
        int available = Math.max(0, h - 43);
        int gap = 9;
        int firstH = Math.min(94, Math.max(72, available / 4));
        int secondH = Math.min(112, Math.max(90, (available - firstH - gap * 2) / 2));
        int firstY = py;
        int secondY = firstY + firstH + gap;
        int thirdY = secondY + secondH + gap;
        int thirdH = Math.max(0, y + h - thirdY);

        card(g, x, firstY, w, firstH, inside(mx, my, x, firstY, w, firstH));
        text(g, "INTERFACE", x + 16, firstY + 15, WHITE);
        label(g, "Open dashboard", x + 16, firstY + 42);
        text(g, "6", x + w - 44, firstY + 40, GREEN);
        if (firstH >= 78) label(g, "Press 6 while no other screen is open.", x + 16, firstY + 63);

        card(g, x, secondY, w, secondH, inside(mx, my, x, secondY, w, secondH));
        text(g, "AUTOMATIC PAYMENTS", x + 16, secondY + 15, WHITE);
        g.fill(x + w - 102, secondY + 16, x + w - 95, secondY + 23, GREEN);
        text(g, "ENABLED", x + w - 87, secondY + 14, GREEN);
        label(g, "Incoming: username paid you $amount", x + 16, secondY + 43);
        label(g, "Outgoing: you paid username $amount", x + 16, secondY + 62);
        if (secondH >= 96) label(g, "Detected payments update your local balance and history.", x + 16, secondY + 81);

        if (thirdH >= 42) {
            card(g, x, thirdY, w, thirdH, inside(mx, my, x, thirdY, w, thirdH));
            text(g, "LOCAL STORAGE", x + 16, thirdY + 13, WHITE);
            label(g, "config/davidmarket-data.json", x + 16, thirdY + 31);
            if (thirdH >= 68) {
                label(g, "Your portfolio is saved on this computer.", x + 16, thirdY + 50);
                button(g, x + w - 150, thirdY + 12, 132, 28, "OPEN DISCORD", false, mx, my, GREEN);
            }
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubleClick) {
        double mx = click.x(), my = click.y();
        if (click.button() != 0) return super.mouseClicked(click, doubleClick);

        boolean compactNav = this.width < 820;
        int sx = rootX() + 10, sy = rootY() + 76, sw = compactNav ? 40 : 154;
        Tab[] tabs = {Tab.PORTFOLIO, Tab.TRADE, Tab.HISTORY, Tab.SETTINGS};
        for (int i = 0; i < tabs.length; i++) {
            int by = sy + 10 + i * 48;
            if (inside(mx, my, sx, by, sw, 40)) {
                setTab(tabs[i]);
                return true;
            }
        }

        int x = contentX(), y = contentY(), w = contentW(), h = contentH();
        if (tab == Tab.TRADE) {
            int py = y + 42, gap = 10;
            int leftW = Math.min(370, Math.max(250, (w - gap) * 48 / 100));
            leftW = Math.min(leftW, w - 190);
            int gx = x + 15, gy = py + 54, cellW = Math.max(32, (leftW - 38) / 3), cellH = 68, gapX = 8, gapY = 8;
            for (int i = 0; i < MarketData.TYPES.length; i++) {
                int bx = gx + (i % 3) * (cellW + gapX);
                int by = gy + (i / 3) * (cellH + gapY);
                if (inside(mx, my, bx, by, cellW, cellH)) {
                    selectedSpawner = i;
                    return true;
                }
            }
            int rx = x + leftW + gap, rw = w - leftW - gap;
            int half = (rw - 42) / 2, toggleY = py + 54;
            if (inside(mx, my, rx + 16, toggleY, half, 29)) { selling = false; return true; }
            if (inside(mx, my, rx + 26 + half, toggleY, half, 29)) { selling = true; return true; }
            int btnY = py + (h - 42) - 52;
            if (inside(mx, my, rx + 16, btnY, Math.max(1, rw - 32), 36)) {
                int amount = (int) parse(amountBox, 1);
                double price = parse(priceBox, 15_000_000);
                if (amount > 0 && price >= 0) data.addEntry(MarketData.TYPES[selectedSpawner], selling ? "SELL" : "BUY", amount, price);
                return true;
            }
        } else if (tab == Tab.HISTORY) {
            int top = y + 43;
            int paymentRows = Math.min(8, data.payments.size());
            int maxRows = Math.max(0, Math.min(8 - paymentRows, data.entries.size()));
            for (int i = 0; i < maxRows; i++) {
                int yy = top + 34 + (paymentRows + i) * 38;
                if (inside(mx, my, x + w - 42, yy, 30, 32)) {
                    data.undo(data.entries.get(i));
                    return true;
                }
            }
        } else if (tab == Tab.SETTINGS) {
            int py = y + 43;
            int available = Math.max(0, h - 43);
            int gap = 9;
            int firstH = Math.min(94, Math.max(72, available / 4));
            int secondH = Math.min(112, Math.max(90, (available - firstH - gap * 2) / 2));
            int thirdY = py + firstH + gap + secondH + gap;
            int thirdH = Math.max(0, y + h - thirdY);
            if (thirdH >= 68 && inside(mx, my, x + w - 150, thirdY + 12, 132, 28)) {
                DavidMarketClient.openDiscord();
                return true;
            }
        }

        return super.mouseClicked(click, doubleClick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
