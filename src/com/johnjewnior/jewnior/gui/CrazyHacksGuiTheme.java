package com.johnjewnior.jewnior.gui;

import com.johnjewnior.jewnior.mixin.accessor.GuiThemeNameAccessor;
import java.util.Locale;
import meteordevelopment.meteorclient.gui.renderer.GuiRenderer;
import meteordevelopment.meteorclient.gui.renderer.packer.GuiTexture;
import meteordevelopment.meteorclient.gui.tabs.TabScreen;
import meteordevelopment.meteorclient.gui.themes.meteor.MeteorGuiTheme;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.WMeteorModule;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.WMeteorSection;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.WMeteorTooltip;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.WMeteorTopBar;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.WMeteorWindow;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.input.WMeteorSlider;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.pressable.WMeteorButton;
import meteordevelopment.meteorclient.gui.themes.meteor.widgets.pressable.WMeteorCheckbox;
import meteordevelopment.meteorclient.gui.widgets.WTooltip;
import meteordevelopment.meteorclient.gui.widgets.WTopBar;
import meteordevelopment.meteorclient.gui.widgets.WWidget;
import meteordevelopment.meteorclient.gui.widgets.containers.WSection;
import meteordevelopment.meteorclient.gui.widgets.containers.WWindow;
import meteordevelopment.meteorclient.gui.widgets.input.WSlider;
import meteordevelopment.meteorclient.gui.widgets.pressable.WButton;
import meteordevelopment.meteorclient.gui.widgets.pressable.WCheckbox;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

/**
 * CrazyHacks Meteor ClickGUI theme styled closely after yumi-vibecoded's UiTheme & ClickGuiScreen.
 */
public final class CrazyHacksGuiTheme extends MeteorGuiTheme {
    static final Color BUTTON_FILL = new Color(11, 13, 16, 238);      // 0xEE0B0D10
    static final Color BUTTON_LINE = new Color(92, 104, 119, 64);     // 0x405C6877
    static final Color BODY_FILL = new Color(16, 20, 24, 209);        // 0xD1101418
    static final Color SUB_BG = new Color(10, 13, 17, 232);           // 0xE80A0D11
    static final Color BTN_TOP_CAP = new Color(36, 43, 51, 224);      // 0xE0242B33
    static final Color BTN_GRAD_TOP = new Color(27, 33, 40, 224);     // 0xE01B2128
    static final Color BTN_GRAD_BOT = new Color(14, 18, 22, 224);     // 0xE00E1216
    static final Color INNER_TOP_SHINE = new Color(255, 255, 255, 24);// 0x18FFFFFF
    static final Color INNER_BOT_EDGE = new Color(255, 255, 255, 48); // 0x30FFFFFF
    static final Color ROW_TEXT_OFF = new Color(208, 214, 222, 255);  // 0xFFD0D6DE
    static final Color ARROW_CLOSED = new Color(154, 165, 180, 255);  // 0xFF9AA5B4
    static final Color HEADER_TEXT_DARK = new Color(22, 26, 31, 255); // 0xFF161A1F
    static final Color SLIDER_TRACK = new Color(255, 255, 255, 48);   // 0x30FFFFFF
    static final Color HEADER_SHADOW = new Color(0, 0, 0, 80);

    String searchQuery = "";

    public CrazyHacksGuiTheme() {
        super();
        ((GuiThemeNameAccessor) (Object) this).jewnior$setName("CrazyHacks");

        // Clean Yumi-style headers without category item icons by default
        categoryIcons.set(false);

        // yumi-vibecoded UiTheme palette (DEFAULT_ACCENT = 0xFF3394DB, BUTTON_FILL = 0xEE0B0D10)
        accentColor.set(new SettingColor(51, 148, 219, 255));
        checkboxColor.set(new SettingColor(51, 148, 219, 255));
        plusColor.set(new SettingColor(85, 220, 140, 255));
        minusColor.set(new SettingColor(235, 85, 95, 255));
        favoriteColor.set(new SettingColor(255, 210, 75, 255));

        textColor.set(new SettingColor(255, 255, 255, 255));
        textSecondaryColor.set(new SettingColor(208, 214, 222, 255));
        textHighlightColor.set(new SettingColor(51, 148, 219, 96));
        titleTextColor.set(new SettingColor(255, 255, 255, 255));
        placeholderColor.set(new SettingColor(154, 165, 180, 255));

        backgroundColor.get().set(new SettingColor(11, 13, 16, 238));
        backgroundColor.get(false, true).set(new SettingColor(27, 33, 40, 224));
        backgroundColor.get(true, false).set(new SettingColor(14, 18, 22, 240));

        moduleBackground.set(new SettingColor(51, 148, 219, 54));

        outlineColor.get().set(new SettingColor(92, 104, 119, 64));
        outlineColor.get(false, true).set(new SettingColor(51, 148, 219, 180));
        outlineColor.get(true, false).set(new SettingColor(51, 148, 219, 255));

        separatorText.set(new SettingColor(154, 165, 180, 255));
        separatorCenter.set(new SettingColor(51, 148, 219, 190));
        separatorEdges.set(new SettingColor(11, 13, 16, 0));

        scrollbarColor.get().set(new SettingColor(51, 148, 219, 176));
        scrollbarColor.get(false, true).set(new SettingColor(51, 148, 219, 220));
        scrollbarColor.get(true, false).set(new SettingColor(82, 172, 238, 255));

        sliderHandle.get().set(new SettingColor(255, 255, 255, 255));
        sliderHandle.get(false, true).set(new SettingColor(255, 255, 255, 255));
        sliderHandle.get(true, false).set(new SettingColor(51, 148, 219, 255));
        sliderLeft.set(new SettingColor(51, 148, 219, 255));
        sliderRight.set(new SettingColor(255, 255, 255, 48));
    }

    public static void playScrollSound() {
        CrazyHacksGuiSounds.scroll();
    }

    static Color darken(Color c) {
        return new Color(c.r * 3 / 4, c.g * 3 / 4, c.b * 3 / 4, c.a);
    }

    static Color headerTextFor(Color accent) {
        Color dark = darken(accent);
        int lum = (299 * dark.r + 587 * dark.g + 114 * dark.b) / 1000;
        return lum >= 145 ? HEADER_TEXT_DARK : Color.WHITE;
    }

    static void drawHeaderBox(GuiRenderer renderer, double x, double y, double w, double h, Color accent) {
        Color dark = darken(accent);
        if (w > 2) {
            renderer.quad(x + 1, y, w - 2, 1, accent);
        }
        if (h > 1) {
            renderer.quad(x, y + 1, w, h - 1, accent, accent, dark, dark);
        }
    }

    static void drawButtonBox(GuiRenderer renderer, double x, double y, double w, double h, Color accent, boolean hover, boolean pressed) {
        if (w > 2) {
            renderer.quad(x + 1, y, w - 2, 1, BTN_TOP_CAP);
        }
        if (h > 2) {
            renderer.quad(x, y + 1, w, h - 2, BTN_GRAD_TOP, BTN_GRAD_TOP, BTN_GRAD_BOT, BTN_GRAD_BOT);
        }
        if (w > 2) {
            renderer.quad(x + 1, y + h - 1, w - 2, 1, BTN_GRAD_BOT);
        }
        if (w > 4) {
            renderer.quad(x + 2, y + 1, w - 4, 1, INNER_TOP_SHINE);
            renderer.quad(x + 2, y + h - 1, w - 4, 1, INNER_BOT_EDGE);
        }
        if (hover || pressed) {
            Color tint = new Color(accent.r, accent.g, accent.b, pressed ? 110 : 80);
            if (w > 2) {
                renderer.quad(x + 1, y, w - 2, 1, tint);
                renderer.quad(x + 1, y + h - 1, w - 2, 1, tint);
            }
            if (h > 2) {
                renderer.quad(x, y + 1, w, h - 2, tint);
            }
            if (w > 4) {
                renderer.quad(x + 2, y + h - 1, w - 4, 1, accent);
            }
        }
    }

    @Override
    public TabScreen modulesScreen() {
        return new CrazyHacksModulesScreen(this);
    }

    @Override
    public WWindow window(WWidget icon, String title) {
        return w(new WCrazyWindow(icon, title));
    }

    @Override
    public WWidget module(Module module, String title) {
        return w(new WCrazyModule(module, title));
    }

    @Override
    protected WButton button(String text, GuiTexture texture) {
        return w(new WCrazyButton(text, texture));
    }

    @Override
    public WCheckbox checkbox(boolean checked) {
        return w(new WCrazyCheckbox(checked));
    }

    @Override
    public WSlider slider(double value, double min, double max) {
        return w(new WCrazySlider(value, min, max));
    }

    @Override
    public WSection section(String title, boolean expanded, WWidget headerWidget) {
        return w(new WCrazySection(title, expanded, headerWidget));
    }

    @Override
    public WTooltip tooltip(String text) {
        return w(new WCrazyTooltip(text));
    }

    @Override
    public WTopBar topBar() {
        return w(new WCrazyTopBar());
    }

    private final class WCrazyWindow extends WMeteorWindow {
        WCrazyWindow(WWidget icon, String title) {
            super(icon, title);
        }

        @Override
        protected WHeader header(WWidget icon) {
            return new WCrazyHeader(icon);
        }

        @Override
        public void setExpanded(boolean expanded) {
            if (expanded != this.expanded && header != null && header.mouseOver) {
                CrazyHacksGuiSounds.expand(expanded);
            }
            super.setExpanded(expanded);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (expanded || animProgress > 0.0) {
                double bodyY = y + header.height;
                double bodyH = height - header.height;
                renderer.quad(x, bodyY, width, bodyH, BUTTON_FILL);
                renderer.quad(x, bodyY, width, 1, HEADER_SHADOW);
                // Crisp subtle frame matching UiTheme.BUTTON_LINE
                renderer.quad(x, bodyY, 1, bodyH, BUTTON_LINE);
                renderer.quad(x + width - 1, bodyY, 1, bodyH, BUTTON_LINE);
                renderer.quad(x, y + height - 1, width, 1, BUTTON_LINE);
            }
        }

        private final class WCrazyHeader extends WHeader {
            private boolean wasHovered;

            WCrazyHeader(WWidget icon) {
                super(icon);
            }

            @Override
            protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
                if (mouseOver && !wasHovered) {
                    CrazyHacksGuiSounds.hover();
                }
                wasHovered = mouseOver;

                Color accent = accentColor.get();
                titleTextColor.get().set(headerTextFor(accent));
                drawHeaderBox(renderer, x, y, width, height, accent);
            }
        }
    }

    private final class WCrazySection extends WMeteorSection {
        private WHeader crazyHeader;
        private boolean wasHeaderHovered;

        WCrazySection(String title, boolean expanded, WWidget headerWidget) {
            super(title, expanded, headerWidget);
        }

        @Override
        protected WHeader createHeader() {
            this.crazyHeader = super.createHeader();
            return this.crazyHeader;
        }

        @Override
        public void setExpanded(boolean expanded) {
            if (expanded != this.expanded && crazyHeader != null && crazyHeader.mouseOver) {
                CrazyHacksGuiSounds.expand(expanded);
            }
            super.setExpanded(expanded);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (crazyHeader != null) {
                boolean hovered = crazyHeader.mouseOver;
                if (hovered && !wasHeaderHovered) {
                    CrazyHacksGuiSounds.hover();
                }
                wasHeaderHovered = hovered;
            }
            super.onRender(renderer, mouseX, mouseY, delta);
            if ((expanded || animProgress > 0.0) && crazyHeader != null) {
                double bodyY = y + crazyHeader.height;
                double bodyH = height - crazyHeader.height;
                if (bodyH > 1) {
                    renderer.quad(x, bodyY, width, bodyH, SUB_BG);
                    Color accent = accentColor.get();
                    Color bar = new Color(accent.r, accent.g, accent.b, (int) Math.round(accent.a * 0.75));
                    renderer.quad(x, bodyY, 2, bodyH, bar);
                }
            }
        }
    }

    private final class WCrazyTooltip extends WMeteorTooltip {
        WCrazyTooltip(String text) {
            super(text);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            renderer.quad(x, y, width, height, BODY_FILL);
            if (width > 2) {
                renderer.quad(x + 1, y + height - 1, width - 2, 1, accentColor.get());
            }
        }
    }

    private final class WCrazyButton extends WMeteorButton {
        private boolean wasHovered;

        WCrazyButton(String text, GuiTexture texture) {
            super(text, texture);
        }

        @Override
        protected void onPressed(int button) {
            super.onPressed(button);
            CrazyHacksGuiSounds.click();
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (mouseOver && !wasHovered) {
                CrazyHacksGuiSounds.hover();
            }
            wasHovered = mouseOver;

            double pad = pad();
            drawButtonBox(renderer, x, y, width, height, accentColor.get(), mouseOver, pressed);
            if (text != null) {
                renderer.text(text, x + width / 2.0 - textWidth / 2.0, y + pad, textColor.get(), false);
            } else if (texture != null) {
                double ts = theme.textHeight();
                renderer.quad(x + width / 2.0 - ts / 2.0, y + pad, ts, ts, texture, textColor.get());
            }
        }
    }

    private final class WCrazyCheckbox extends WMeteorCheckbox {
        private double checkAnim;
        private boolean wasHovered;

        WCrazyCheckbox(boolean checked) {
            super(checked);
            this.checkAnim = checked ? 1.0 : 0.0;
        }

        @Override
        protected void onPressed(int button) {
            super.onPressed(button);
            CrazyHacksGuiSounds.toggle(checked);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (mouseOver && !wasHovered) {
                CrazyHacksGuiSounds.hover();
            }
            wasHovered = mouseOver;

            checkAnim += ((checked ? 1.0 : 0.0) - checkAnim) * Math.min(1.0, delta * 14.0);
            Color accent = accentColor.get();
            drawButtonBox(renderer, x, y, width, height, accent, mouseOver, pressed);
            if (checkAnim > 0.01) {
                double cs = (width - theme.scale(4.0)) * checkAnim;
                Color fill = new Color(accent.r, accent.g, accent.b, (int) Math.round(accent.a * checkAnim));
                renderer.quad(x + (width - cs) / 2.0, y + (height - cs) / 2.0, cs, cs, fill);
            }
        }
    }

    private final class WCrazySlider extends WMeteorSlider {
        private boolean wasHovered;
        private double lastValue;

        WCrazySlider(double value, double min, double max) {
            super(value, min, max);
            this.lastValue = value;
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (mouseOver && !wasHovered) {
                CrazyHacksGuiSounds.hover();
            }
            wasHovered = mouseOver;

            if (dragging && value != lastValue) {
                CrazyHacksGuiSounds.scroll();
            }
            lastValue = value;

            double valueW = valueWidth();
            double trackH = Math.max(1.0, theme.scale(2.0));
            double trackY = y + (height - trackH) / 2.0;
            double left = x + handleSize() / 2.0;
            double trackW = Math.max(1.0, width - handleSize());
            Color accent = accentColor.get();

            renderer.quad(left, trackY, trackW, trackH, SLIDER_TRACK);
            renderer.quad(left, trackY, valueW, trackH, accent);

            double handleW = Math.max(2.0, theme.scale(3.0));
            double handleH = Math.max(6.0, theme.scale(8.0));
            double hx = left + valueW - handleW / 2.0;
            double hy = y + (height - handleH) / 2.0;
            renderer.quad(hx, hy, handleW, handleH, dragging ? accent : Color.WHITE);
        }
    }

    private final class WCrazyTopBar extends WMeteorTopBar {
        private WWidget lastHoveredTab;

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            super.onRender(renderer, mouseX, mouseY, delta);
            WWidget hovered = null;
            for (var cell : cells) {
                WWidget w = cell.widget();
                if (w != null && w.mouseOver) {
                    hovered = w;
                    break;
                }
            }
            if (hovered != null && hovered != lastHoveredTab) {
                CrazyHacksGuiSounds.hover();
            }
            lastHoveredTab = hovered;
        }

        @Override
        protected Color getButtonColor(boolean pressed, boolean hovered) {
            if (pressed) return accentColor.get();
            if (hovered) return BTN_GRAD_TOP;
            return BUTTON_FILL;
        }

        @Override
        protected Color getNameColor() {
            return Color.WHITE;
        }
    }

    private final class WCrazyModule extends WMeteorModule {
        private final Module mod;
        private final String baseTitle;
        private double activeAnim;
        private double hoverAnim;
        private boolean wasHovered;

        WCrazyModule(Module module, String title) {
            super(module, title);
            this.mod = module;
            this.baseTitle = title;
            this.activeAnim = module.isActive() ? 1.0 : 0.0;
        }

        @Override
        protected void onPressed(int button) {
            super.onPressed(button);
            if (button == 0) {
                CrazyHacksGuiSounds.toggle(mod.isActive());
            } else if (button == 1) {
                CrazyHacksGuiSounds.expand(true);
            }
        }

        private String displayLabel() {
            if (mod.keybind != null && mod.keybind.isSet()) {
                return baseTitle + " [" + mod.keybind + "]";
            }
            return baseTitle;
        }

        @Override
        protected void onCalculateSize() {
            double pad = pad();
            width = pad + theme.textWidth(displayLabel()) + pad + theme.scale(10.0);
            height = theme.textHeight() + Math.max(4.0, pad * 1.15);
        }

        @Override
        protected void onRender(GuiRenderer renderer, double mouseX, double mouseY, double delta) {
            if (mouseOver && !wasHovered) {
                CrazyHacksGuiSounds.hover();
            }
            wasHovered = mouseOver;

            activeAnim += ((mod.isActive() ? 1.0 : 0.0) - activeAnim) * Math.min(1.0, delta * 12.0);
            hoverAnim += ((mouseOver ? 1.0 : 0.0) - hoverAnim) * Math.min(1.0, delta * 16.0);

            Color accent = accentColor.get();
            renderer.quad(x, y, width, height, BUTTON_FILL);

            if (activeAnim > 0.01) {
                Color tint = new Color(accent.r, accent.g, accent.b, (int) Math.round(0x36 * activeAnim));
                renderer.quad(x, y, width, height, tint);
                Color bar = new Color(accent.r, accent.g, accent.b, (int) Math.round(accent.a * activeAnim));
                renderer.quad(x, y, 2, height, bar);
            }

            if (hoverAnim > 0.01) {
                renderer.quad(x, y, width, height, new Color(255, 255, 255, (int) Math.round(0x22 * hoverAnim)));
            }

            String q = searchQuery;
            boolean matches = q != null && !q.isEmpty()
                && (baseTitle.toLowerCase(Locale.ROOT).contains(q) || mod.name.toLowerCase(Locale.ROOT).contains(q));
            if (matches) {
                renderer.quad(x, y, width, height, new Color(accent.r, accent.g, accent.b, 36));
            }
            if (hoverAnim > 0.05 || matches) {
                double lineAlpha = matches ? 1.0 : hoverAnim;
                if (width > 4) {
                    Color line = new Color(accent.r, accent.g, accent.b, (int) Math.round(accent.a * lineAlpha));
                    renderer.quad(x + 2, y + height - 1, width - 4, 1, line);
                }
            }

            double pad = pad();
            double textY = y + (height - theme.textHeight()) / 2.0;
            Color textCol = (mod.isActive() || matches) ? Color.WHITE : ROW_TEXT_OFF;
            renderer.text(displayLabel(), x + pad, textY, textCol, false);

            String arrow = "\u25b8";
            Color arrowCol = (mouseOver || matches) ? accent : ARROW_CLOSED;
            renderer.text(arrow, x + width - pad - theme.textWidth(arrow), textY, arrowCol, false);
        }
    }
}
