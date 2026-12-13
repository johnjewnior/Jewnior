package com.johnjewnior.jewnior.gui;

import java.util.Locale;
import meteordevelopment.meteorclient.gui.GuiTheme;
import meteordevelopment.meteorclient.gui.screens.ModulesScreen;
import meteordevelopment.meteorclient.gui.widgets.input.WTextBox;

/**
 * CrazyHacks ModulesScreen with Yumi-style top search bar that highlights matching
 * modules in-place without rebuilding widgets or interfering with module clicks.
 */
public final class CrazyHacksModulesScreen extends ModulesScreen {
    public CrazyHacksModulesScreen(GuiTheme theme) {
        super(theme);
        CrazyHacksGuiSounds.open();
    }

    @Override
    public void initWidgets() {
        CrazyHacksGuiTheme ch = (CrazyHacksGuiTheme) this.theme;
        WTextBox search = this.add(this.theme.textBox(ch.searchQuery, "Search...")).minWidth(200).centerX().padTop(6).widget();
        search.setFocused(false);
        search.action = () -> {
            ch.searchQuery = search.get().trim().toLowerCase(Locale.ROOT);
            CrazyHacksGuiSounds.type();
        };

        super.initWidgets();
    }
}
