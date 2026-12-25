package io.github.akayashuu.gewebe.fabric;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.feature.FeatureRenderDispatcher;

final class Sheets {
    private final List<List<Sheet>> levels = new ArrayList<>();
    private boolean shown;

    Sheet take(int level, ScreenRectangle area) {
        begin();
        while (levels.size() <= level) {
            levels.add(new ArrayList<>());
        }
        List<Sheet> sheets = levels.get(level);
        for (Sheet sheet : sheets) {
            if (sheet.take(area)) {
                return sheet;
            }
        }
        Sheet added = new Sheet();
        added.take(area);
        sheets.add(added);
        return added;
    }

    TextureSetup draw(Sheet sheet, FeatureRenderDispatcher features) {
        shown = true;
        return sheet.draw(features);
    }

    private void begin() {
        if (!shown) {
            return;
        }
        shown = false;
        for (List<Sheet> sheets : levels) {
            sheets.stream().filter(Sheet::unused).forEach(Sheet::close);
            sheets.removeIf(Sheet::unused);
            sheets.forEach(Sheet::clear);
        }
    }
}
