package com.david.market;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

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

    private static final int ROOT = 0xF7080B08;
    private static final int PANEL = 0xF90A100A;
    private static final int PANEL_HOVER = 0xFF142019;
    private static final int PANEL_SOFT = 0xFF090E0A;
    private static final int BORDER = 0xFF263629;
    private static final int GREEN = 0xFF58F52B;
    private static final int GREEN_SOFT = 0xFF14291A;
    private static final int RED = 0xFFFF5263;
    private static final int RED_SOFT = 0xFF3A2029;
    private static final int WHITE = 0xFFF1F5F8;
    private static final int MUTED = 0xFFB0B9AE;
    private static final int FAINT = 0xFF657061;

    protected MarketScreen() {
        super(Component.literal("D4V1D's Market"));
    }

    private int rootX() { return (this.width - Math.min(980, this.width - 24)) / 2; }
    private int rootY() { return (this.height - Math.min(570, this.height - 24)) / 2; }
    private int rootW() { return Math.min(980, this.width - 24); }
    private int rootH() { return Math.min(570, this.height - 24); }
    private int sidebarWidth() { return this.width < 820 ? 54 : 220; }
    private int contentX() { return rootX() + sidebarWidth(); }
    private int contentY() { return rootY() + 76; }
    private int contentW() { return Math.max(240, rootW() - sidebarWidth() - 20); }
    private int tradeLeftWidth(int w) { return Math.min(390, Math.max(220, (w - 10) * 52 / 100)); }
    private int contentH() { return Math.max(160, rootH() - 126); }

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
        int leftW = tradeLeftWidth(w);
        leftW = Math.min(leftW, w - 190);
        int rx = contentX() + leftW + gap;
        int rw = w - leftW - gap;
        int fieldW = Math.max(1, rw - 36);
        amountBox = new EditBox(this.font, rx + 18, contentY() + 121, fieldW, 24, Component.literal("Amount"));
        amountBox.setValue("1");
        amountBox.setFilter(s -> s.matches("\\d{0,9}"));
        amountBox.setBordered(false);
        amountBox.setTextColor(WHITE);
        priceBox = new EditBox(this.font, rx + 18, contentY() + 175, fieldW, 24, Component.literal("Unit price"));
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
        rounded(g, x + 2, y + 2, w - 4, h - 4, PANEL);
    }

    private void rounded(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        int r = Math.min(12, Math.min(w / 2, h / 2));
        for (int row = 0; row < h; row++) {
            int inset = 0;
            if (row < r) {
                double dy = r - row - 0.5;
                inset = (int) Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            } else if (row >= h - r) {
                double dy = row - (h - r) + 0.5;
                inset = (int) Math.ceil(r - Math.sqrt(Math.max(0.0, r * r - dy * dy)));
            }
            g.fill(x + inset, y + row, x + w - inset, y + row + 1, color);
        }
    }

    private void card(GuiGraphics g, int x, int y, int w, int h, boolean hover) {
        if (w <= 0 || h <= 0) return;
        rounded(g, x, y, w, h, BORDER);
        rounded(g, x + 2, y + 2, w - 4, h - 4, hover ? PANEL_HOVER : PANEL);
    }

    private Component uiText(String value) {
        return Component.literal(value).withStyle(style -> style.withFont(
                new FontDescription.Resource(Identifier.fromNamespaceAndPath(DavidMarketClient.MOD_ID, "ui"))));
    }

    private void glowText(GuiGraphics g, Component value, int x, int y, int color) {
        int halo = 0x3858F52B;
        g.drawString(this.font, value, x - 1, y, halo, false);
        g.drawString(this.font, value, x + 1, y, halo, false);
        g.drawString(this.font, value, x, y - 1, halo, false);
        g.drawString(this.font, value, x, y + 1, halo, false);
        g.drawString(this.font, value, x - 1, y - 1, 0x2458F52B, false);
        g.drawString(this.font, value, x + 1, y - 1, 0x2458F52B, false);
        g.drawString(this.font, value, x - 1, y + 1, 0x2458F52B, false);
        g.drawString(this.font, value, x + 1, y + 1, 0x2458F52B, false);
        g.drawString(this.font, value, x, y, color, false);
    }

    private void label(GuiGraphics g, String s, int x, int y) {
        g.drawString(this.font, uiText(s), x, y, MUTED, false);
    }

    private void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(this.font, uiText(s), x, y, color, true);
    }

    private void rightText(GuiGraphics g, String s, int right, int y, int color) {
        Component value = uiText(s);
        text(g, s, right - this.font.width(value), y, color);
    }

    private void drawCenteredFit(GuiGraphics g, String value, int centerX, int y, int maxWidth, int color) {
        Component styled = uiText(value);
        float scale = Math.min(1.0f, maxWidth / (float) Math.max(1, this.font.width(styled)));
        g.pose().pushMatrix();
        g.pose().translate(centerX, y);
        g.pose().scale(scale, scale);
        g.drawString(this.font, styled, -this.font.width(styled) / 2, 0, color, true);
        g.pose().popMatrix();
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
        rounded(g, x, y, w, h, BORDER);
        rounded(g, x + 2, y + 2, w - 4, h - 4, ROOT);

        // Application header: compact Discord card + strong product wordmark.
        g.fill(x + 2, y + 2, x + w - 2, y + 65, 0xF9080D08);
        g.fill(x + 2, y + 64, x + w - 2, y + 66, BORDER);
        rounded(g, x + 16, y + 11, 306, 43, 0xFF253A20);
        rounded(g, x + 18, y + 13, 302, 39, 0xFF0B120A);
        rounded(g, x + 25, y + 18, 29, 29, 0xFF5865F2);
        text(g, "D", x + 35, y + 27, WHITE);
        text(g, "Join our Discord", x + 66, y + 17, WHITE);
        label(g, "Join D4V1D's Market", x + 66, y + 34);
        text(g, "↗", x + 291, y + 25, WHITE);
        int brandX = x + w - 300;
        text(g, "D4V1D's", brandX, y + 20, GREEN);
        text(g, "Market", brandX + 89, y + 20, WHITE);
        text(g, "↗", x + w - 34, y + 19, GREEN);

        // Sidebar.
        boolean compactNav = this.width < 820;
        int sx = x + 10, sy = y + 78, sw = compactNav ? 40 : 200;
        rounded(g, sx - 3, sy - 17, sw + 6, h - 88, 0xFF17221A);
        rounded(g, sx - 2, sy - 16, sw + 4, h - 90, 0xF90A100A);
        if (!compactNav) label(g, "WORKSPACE", sx + 10, sy - 10);
        String[] names = {"Portfolio", "Buy / Sell", "History", "Settings"};
        String[] glyphs = {"◫", "↔", "◷", "⚙"};
        Tab[] tabs = {Tab.PORTFOLIO, Tab.TRADE, Tab.HISTORY, Tab.SETTINGS};
        for (int i = 0; i < tabs.length; i++) {
            int by = sy + 8 + i * 48;
            boolean active = tab == tabs[i];
            boolean hover = inside(mouseX, mouseY, sx, by, sw, 40);
            if (active || hover) {
                rounded(g, sx + 3, by + 2, sw - 6, 38, active ? 0xFF203B27 : 0xFF121B15);
                rounded(g, sx + 4, by + 3, sw - 8, 36, active ? GREEN_SOFT : PANEL_HOVER);
            }
            if (active) rounded(g, sx + 5, by + 11, 3, 20, GREEN);
            text(g, glyphs[i], compactNav ? sx + 14 : sx + 13, by + 14, active ? GREEN : MUTED);
            if (!compactNav) text(g, names[i], sx + 43, by + 15, active ? WHITE : MUTED);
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
        text(g, "Portfolio", x + 2, y + 2, WHITE);
        label(g, "Your DonutSMP assets at a glance", x + 2, y + 19);
        int liveX = x + w - 83;
        rounded(g, liveX, y - 2, 76, 27, GREEN_SOFT);
        g.fill(liveX + 12, y + 8, liveX + 19, y + 15, GREEN);
        text(g, "Live", liveX + 26, y + 7, GREEN);

        int top = y + 40;
        // Net-worth hero, matching the visual hierarchy of the reference.
        g.pose().pushMatrix();
        g.pose().translate(x + 2, top + 13);
        g.pose().scale(3.0f, 3.0f);
        glowText(g, uiText(money(data.netWorth())), 0, 0, GREEN);
        g.pose().popMatrix();
        label(g, "TOTAL NET WORTH", x + 4, top + 57);
        g.fill(x, top + 79, x + w, top + 80, 0xFF263323);

        int row1 = top + 94;
        text(g, "▰", x + 4, row1 + 1, GREEN);
        text(g, "Liquid balance", x + 38, row1, WHITE);
        rightText(g, money(data.balance), x + w - 8, row1 - 1, WHITE);
        g.fill(x, row1 + 29, x + w, row1 + 30, 0xFF20291F);

        int row2 = row1 + 40;
        text(g, "▣", x + 4, row2 + 1, GREEN);
        text(g, "Spawner inventory", x + 38, row2, WHITE);
        rightText(g, money(data.inventoryValue()), x + w - 8, row2 - 1, WHITE);
        g.fill(x, row2 + 29, x + w, row2 + 30, 0xFF20291F);

        int featureY = row2 + 41;
        int featureH = Math.min(82, Math.max(66, h - (featureY - y) - 64));
        card(g, x - 4, featureY, w + 8, featureH, inside(mx, my, x - 4, featureY, w + 8, featureH));
        String topType = data.topSpawner();
        MarketData.Holding holding = data.holdings.get(topType);
        if (holding != null && holding.amount > 0) {
            itemIcon(g, topType, x + 13, featureY + 14);
            text(g, topType + " Spawners", x + 54, featureY + 17, WHITE);
            label(g, holding.amount + " owned  •  " + money(holding.value()) + " value", x + 54, featureY + 43);
            double invShare = data.inventoryValue() <= 0 ? 0 : holding.value() / data.inventoryValue() * 100;
            double netShare = data.netWorth() <= 0 ? 0 : holding.value() / data.netWorth() * 100;
            int sep1 = x + w * 2 / 3;
            int sep2 = x + w * 5 / 6;
            g.fill(sep1, featureY + 12, sep1 + 1, featureY + featureH - 12, GREEN);
            g.fill(sep2, featureY + 12, sep2 + 1, featureY + featureH - 12, GREEN);
            text(g, String.format(Locale.US, "%.0f%%", invShare), sep1 + 15, featureY + 16, GREEN);
            label(g, "of spawners", sep1 + 15, featureY + 43);
            text(g, String.format(Locale.US, "%.0f%%", netShare), sep2 + 12, featureY + 16, GREEN);
            label(g, "of net worth", sep2 + 12, featureY + 43);
        } else {
            text(g, "No spawner holdings yet", x + 18, featureY + 18, WHITE);
            label(g, "Record a buy to start tracking your inventory.", x + 18, featureY + 42);
        }

        int profitY = featureY + featureH + 22;
        text(g, "↗", x + 3, profitY, GREEN);
        text(g, "Realized profit", x + 38, profitY, WHITE);
        double profit = data.totalRealizedProfit();
        rightText(g, (profit >= 0 ? "+" : "") + money(profit), x + w - 8, profitY - 1, profit >= 0 ? GREEN : RED);
        if (profitY + 28 < y + h) g.fill(x, profitY + 25, x + w, profitY + 26, 0xFF20291F);
    }

    private void itemIcon(GuiGraphics g, String type, int x, int y) {
        Item item = switch (type) {
            case "Skeleton" -> Items.SKELETON_SKULL;
            case "Creeper" -> Items.CREEPER_HEAD;
            case "Pig" -> Items.PIG_SPAWN_EGG;
            case "Iron Golem" -> Items.IRON_INGOT;
            case "Zombified Piglin" -> Items.PIGLIN_HEAD;
            case "Blaze" -> Items.BLAZE_ROD;
            case "Spider" -> Items.SPIDER_EYE;
            case "Zombie" -> Items.ZOMBIE_HEAD;
            case "Cow" -> Items.BEEF;
            default -> Items.SPAWNER;
        };
        g.renderItem(new ItemStack(item), x, y);
    }

    private void drawStat(GuiGraphics g, int x, int y, int w, int h, String title, String value, int color, int mx, int my) {
        card(g, x, y, w, h, inside(mx, my, x, y, w, h));
        label(g, title, x + 12, y + 12);
        text(g, value, x + 12, y + 34, color);
    }

    private void renderTrade(GuiGraphics g, int x, int y, int w, int h, int mx, int my) {
        text(g, "Buy / Sell Spawners", x + 2, y + 2, WHITE);
        label(g, "Manage your DonutSMP spawner trades", x + 2, y + 19);
        int py = y + 43;
        int panelH = h - 43;
        int gap = 10;
        int leftW = tradeLeftWidth(w);
        leftW = Math.min(leftW, w - 190);
        card(g, x, py, leftW, panelH, inside(mx, my, x, py, leftW, panelH));
        int tabW = Math.min(164, (leftW - 36) / 2);
        button(g, x + 12, py + 10, tabW, 32, "BUY SPAWNERS", !selling, mx, my, GREEN);
        button(g, x + 20 + tabW, py + 10, tabW, 32, "SELL SPAWNERS", selling, mx, my, RED);
        label(g, "SELECT SPAWNER TYPE", x + 15, py + 54);
        int gx = x + 15, gy = py + 72, gapX = 8, gapY = 7;
        int cellW = Math.max(42, (leftW - 38) / 3);
        int cellH = Math.max(34, Math.min(58, (panelH - 112) / 3 - gapY));
        for (int i = 0; i < MarketData.TYPES.length; i++) {
            int bx = gx + (i % 3) * (cellW + gapX);
            int by = gy + (i / 3) * (cellH + gapY);
            boolean selected = selectedSpawner == i;
            boolean hover = inside(mx, my, bx, by, cellW, cellH);
            card(g, bx, by, cellW, cellH, selected || hover);
            if (selected) g.fill(bx + 2, by + 2, bx + cellW - 2, by + 4, GREEN);
            itemIcon(g, MarketData.TYPES[i], bx + (cellW - 16) / 2, by + 6);
            String name = MarketData.TYPES[i].equals("Zombified Piglin") ? "Z. Piglin" : MarketData.TYPES[i];
            drawCenteredFit(g, name, bx + cellW / 2, by + cellH - 16, cellW - 8, selected ? GREEN : WHITE);
        }

        int rx = x + leftW + gap;
        int rw = w - leftW - gap;
        card(g, rx, py, rw, panelH, inside(mx, my, rx, py, rw, panelH));
        text(g, "TRADE DETAILS", rx + 16, py + 15, WHITE);
        label(g, "Amount and price per spawner", rx + 16, py + 33);
        label(g, "AMOUNT", rx + 18, py + 65);
        inputBackground(g, rx + 16, py + 78, rw - 32, 34);
        label(g, "PRICE PER SPAWNER", rx + 18, py + 119);
        inputBackground(g, rx + 16, py + 132, rw - 32, 34);
        double amount = parse(amountBox, 1);
        double unitPrice = parse(priceBox, 15_000_000);
        double total = amount * unitPrice;
        g.fill(rx + 16, py + 178, rx + rw - 16, py + 179, BORDER);
        label(g, "ESTIMATED TOTAL", rx + 18, py + 190);
        text(g, money(total), rx + 18, py + 211, GREEN);
        int btnY = py + panelH - 45;
        button(g, rx + 16, btnY, Math.max(1, rw - 32), 36, selling ? "SELL SPAWNERS" : "BUY SPAWNERS", true, mx, my, selling ? RED : GREEN);
    }

    private void inputBackground(GuiGraphics g, int x, int y, int w, int h) {
        if (w <= 0 || h <= 0) return;
        rounded(g, x, y, w, h, 0xFF344239);
        rounded(g, x + 1, y + 1, w - 2, h - 2, 0xFF0D131A);
    }

    private void button(GuiGraphics g, int x, int y, int w, int h, String name, boolean active, int mx, int my, int accent) {
        boolean hover = inside(mx, my, x, y, w, h);
        if (w <= 0 || h <= 0) return;
        int bg = active ? (accent == RED ? 0xFF302027 : 0xFF1B3020) : (hover ? 0xFF18221B : 0xFF101711);
        int outline = active ? (accent == RED ? 0xFF76505A : 0xFF426B49) : (hover ? 0xFF455449 : 0xFF29372D);
        rounded(g, x, y, w, h, outline);
        rounded(g, x + 1, y + 1, w - 2, h - 2, bg);
        Component styledName = uiText(name);
        int tx = x + (w - this.font.width(styledName)) / 2;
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
        if (inside(mx, my, rootX() + 16, rootY() + 11, 306, 43)) {
            DavidMarketClient.openDiscord();
            return true;
        }

        boolean compactNav = this.width < 820;
        int sx = rootX() + 10, sy = rootY() + 78, sw = compactNav ? 40 : 200;
        Tab[] tabs = {Tab.PORTFOLIO, Tab.TRADE, Tab.HISTORY, Tab.SETTINGS};
        for (int i = 0; i < tabs.length; i++) {
            int by = sy + 8 + i * 48;
            if (inside(mx, my, sx, by, sw, 40)) {
                setTab(tabs[i]);
                return true;
            }
        }

        int x = contentX(), y = contentY(), w = contentW(), h = contentH();
        if (tab == Tab.TRADE) {
            int py = y + 42, gap = 10;
            int leftW = tradeLeftWidth(w);
            leftW = Math.min(leftW, w - 190);
            int gx = x + 15, gy = py + 72, gapX = 8, gapY = 7, cellW = Math.max(42, (leftW - 38) / 3), cellH = Math.max(34, Math.min(58, (h - 43 - 112) / 3 - gapY));
            for (int i = 0; i < MarketData.TYPES.length; i++) {
                int bx = gx + (i % 3) * (cellW + gapX);
                int by = gy + (i / 3) * (cellH + gapY);
                if (inside(mx, my, bx, by, cellW, cellH)) {
                    selectedSpawner = i;
                    return true;
                }
            }
            int rx = x + leftW + gap, rw = w - leftW - gap;
            int tabW = Math.min(164, (leftW - 36) / 2), toggleY = py + 10;
            if (inside(mx, my, x + 12, toggleY, tabW, 32)) { selling = false; return true; }
            if (inside(mx, my, x + 20 + tabW, toggleY, tabW, 32)) { selling = true; return true; }
            int btnY = py + (h - 43) - 45;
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
