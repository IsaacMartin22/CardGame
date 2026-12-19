package io.github.starterproject.ui;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.TextureRegion;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.List;
import com.badlogic.gdx.scenes.scene2d.ui.ProgressBar;
import com.badlogic.gdx.scenes.scene2d.ui.SelectBox;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import com.badlogic.gdx.scenes.scene2d.ui.ScrollPane;
import com.badlogic.gdx.scenes.scene2d.ui.Slider;
import com.badlogic.gdx.scenes.scene2d.ui.TextButton;
import com.badlogic.gdx.scenes.scene2d.utils.Drawable;
import com.badlogic.gdx.scenes.scene2d.utils.NinePatchDrawable;
import com.badlogic.gdx.scenes.scene2d.utils.TextureRegionDrawable;
import com.badlogic.gdx.utils.Disposable;

import java.util.ArrayList;

/**
 * An icy-night look for menus: rounded gradient panels and buttons with glowing borders.
 * All art is generated at startup, so no image files are needed.
 */
public class UiTheme implements Disposable {
    public static final Color ICE = new Color(0.55f, 0.85f, 1f, 1f);
    public static final Color ICE_DIM = new Color(0.62f, 0.76f, 0.88f, 1f);
    public static final Color GOLD = new Color(1f, 0.82f, 0.45f, 1f);
    public static final Color TEXT = new Color(0.92f, 0.97f, 1f, 1f);
    public static final Color NIGHT = new Color(0.04f, 0.06f, 0.12f, 1f);

    private final java.util.List<Texture> textures = new ArrayList<>();

    public final Drawable panel;
    public final Drawable divider;
    public final TextButton.TextButtonStyle button;
    public final TextButton.TextButtonStyle accentButton;
    public final TextButton.TextButtonStyle toggle;
    public final Slider.SliderStyle slider;
    public final ScrollPane.ScrollPaneStyle scroll;
    public final SelectBox.SelectBoxStyle selectBox;
    public final TextField.TextFieldStyle textField;
    public final ProgressBar.ProgressBarStyle progressBar;
    public final Label.LabelStyle title;
    public final Label.LabelStyle body;

    public UiTheme(BitmapFont font) {
        panel = roundRect(64, 18, 3, c(0.15f, 0.21f, 0.33f), c(0.06f, 0.09f, 0.17f), c(0.45f, 0.70f, 0.90f));
        divider = new TextureRegionDrawable(solid(ICE_DIM));

        button = buttonStyle(font,
            c(0.26f, 0.43f, 0.64f), c(0.13f, 0.25f, 0.42f), c(0.62f, 0.86f, 1f), TEXT);
        accentButton = buttonStyle(font,
            c(0.78f, 0.42f, 0.22f), c(0.48f, 0.21f, 0.11f), c(1f, 0.78f, 0.50f), new Color(1f, 0.96f, 0.88f, 1f));

        toggle = buttonStyle(font,
            c(0.20f, 0.30f, 0.46f), c(0.10f, 0.17f, 0.30f), c(0.38f, 0.56f, 0.78f), TEXT);
        toggle.checked = roundRect(64, 14, 3, c(0.42f, 0.34f, 0.14f), c(0.22f, 0.17f, 0.07f), GOLD);
        toggle.checkedOver = roundRect(64, 14, 3, c(0.50f, 0.41f, 0.18f), c(0.27f, 0.21f, 0.09f), GOLD);
        toggle.checkedFontColor = Color.WHITE;

        Drawable track = roundRect(16, 7, 2, c(0.05f, 0.08f, 0.15f), c(0.10f, 0.15f, 0.26f), c(0.30f, 0.45f, 0.62f));
        Drawable filled = roundRect(16, 7, 2, c(0.62f, 0.88f, 1f), c(0.36f, 0.64f, 0.88f), c(0.62f, 0.88f, 1f));
        Drawable knob = new TextureRegionDrawable(new TextureRegion(circle(30, c(0.95f, 0.98f, 1f), c(0.45f, 0.75f, 0.95f))));
        slider = new Slider.SliderStyle(track, knob);
        slider.knobBefore = filled;

        scroll = new ScrollPane.ScrollPaneStyle();
        scroll.vScroll = roundRect(14, 6, 1, c(0.05f, 0.08f, 0.15f), c(0.08f, 0.12f, 0.22f), c(0.20f, 0.30f, 0.45f));
        scroll.vScrollKnob = roundRect(14, 6, 1, c(0.62f, 0.88f, 1f), c(0.32f, 0.58f, 0.82f), c(0.62f, 0.88f, 1f));
        scroll.hScroll = scroll.vScroll;
        scroll.hScrollKnob = scroll.vScrollKnob;

        Drawable field = roundRect(64, 10, 2, c(0.05f, 0.08f, 0.15f), c(0.09f, 0.13f, 0.23f), c(0.40f, 0.60f, 0.80f));
        textField = new TextField.TextFieldStyle();
        textField.font = font;
        textField.fontColor = TEXT;
        textField.messageFont = font;
        textField.messageFontColor = new Color(0.5f, 0.6f, 0.7f, 1f);
        textField.background = field;
        textField.cursor = new TextureRegionDrawable(solid(ICE));
        textField.selection = new TextureRegionDrawable(solid(new Color(0.35f, 0.6f, 0.9f, 0.6f)));

        List.ListStyle list = new List.ListStyle();
        list.font = font;
        list.fontColorSelected = Color.WHITE;
        list.fontColorUnselected = TEXT;
        list.selection = new TextureRegionDrawable(solid(new Color(0.30f, 0.50f, 0.78f, 0.9f)));
        ScrollPane.ScrollPaneStyle dropdownScroll = new ScrollPane.ScrollPaneStyle();
        dropdownScroll.background = panel;
        dropdownScroll.vScroll = scroll.vScroll;
        dropdownScroll.vScrollKnob = scroll.vScrollKnob;
        selectBox = new SelectBox.SelectBoxStyle();
        selectBox.font = font;
        selectBox.fontColor = TEXT;
        selectBox.background = roundRect(64, 10, 2, c(0.22f, 0.36f, 0.56f), c(0.11f, 0.20f, 0.35f), c(0.55f, 0.80f, 0.98f));
        selectBox.backgroundOver = roundRect(64, 10, 2, c(0.30f, 0.46f, 0.68f), c(0.16f, 0.27f, 0.44f), c(0.70f, 0.90f, 1f));
        selectBox.scrollStyle = dropdownScroll;
        selectBox.listStyle = list;

        progressBar = new ProgressBar.ProgressBarStyle(track, null);
        progressBar.knobBefore = filled;

        title = new Label.LabelStyle(font, ICE);
        body = new Label.LabelStyle(font, TEXT);
    }

    private TextButton.TextButtonStyle buttonStyle(BitmapFont font, Color top, Color bottom, Color border, Color text) {
        TextButton.TextButtonStyle style = new TextButton.TextButtonStyle();
        style.font = font;
        style.up = roundRect(64, 14, 3, top, bottom, border);
        style.over = roundRect(64, 14, 3, lighter(top, 0.14f), lighter(bottom, 0.12f), lighter(border, 0.25f));
        style.down = roundRect(64, 14, 3, darker(bottom, 0.1f), darker(top, 0.25f), border);
        style.disabled = roundRect(64, 14, 3, c(0.22f, 0.25f, 0.30f), c(0.14f, 0.16f, 0.20f), c(0.32f, 0.36f, 0.42f));
        style.fontColor = text;
        style.overFontColor = Color.WHITE;
        style.downFontColor = new Color(0.78f, 0.88f, 0.96f, 1f);
        style.disabledFontColor = new Color(0.5f, 0.55f, 0.6f, 1f);
        return style;
    }

    // ---------------------------------------------------------------- generated art

    private static Color c(float r, float g, float b) {
        return new Color(r, g, b, 1f);
    }

    private static Color lighter(Color color, float amount) {
        return new Color(Math.min(1f, color.r + amount), Math.min(1f, color.g + amount), Math.min(1f, color.b + amount), 1f);
    }

    private static Color darker(Color color, float amount) {
        return new Color(Math.max(0f, color.r - amount), Math.max(0f, color.g - amount), Math.max(0f, color.b - amount), 1f);
    }

    private Texture register(Pixmap pixmap) {
        Texture texture = new Texture(pixmap);
        texture.setFilter(Texture.TextureFilter.Linear, Texture.TextureFilter.Linear);
        pixmap.dispose();
        textures.add(texture);
        return texture;
    }

    private TextureRegion solid(Color color) {
        Pixmap pixmap = new Pixmap(2, 2, Pixmap.Format.RGBA8888);
        pixmap.setColor(color);
        pixmap.fill();
        return new TextureRegion(register(pixmap));
    }

    /** A rounded rectangle with a vertical gradient, an anti-aliased edge and a border, as a stretchable nine-patch. */
    private Drawable roundRect(int ignoredSize, int radius, int border, Color top, Color bottom, Color borderColor) {
        // Large enough that the nine-patch always has a stretchable middle.
        int size = 2 * (radius + border) + 4;
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        float half = size / 2f;
        float inner = half - radius;
        for (int y = 0; y < size; y++) {
            float t = y / (float) (size - 1);
            for (int x = 0; x < size; x++) {
                float qx = Math.abs(x + 0.5f - half) - inner;
                float qy = Math.abs(y + 0.5f - half) - inner;
                float outside = (float) Math.sqrt(Math.max(qx, 0f) * Math.max(qx, 0f) + Math.max(qy, 0f) * Math.max(qy, 0f));
                float dist = outside + Math.min(Math.max(qx, qy), 0f) - radius;
                float alpha = Math.max(0f, Math.min(1f, 0.5f - dist));
                if (alpha <= 0f) {
                    pixmap.setColor(0f, 0f, 0f, 0f);
                } else {
                    Color base = dist > -border ? borderColor
                        : new Color(top.r + (bottom.r - top.r) * t, top.g + (bottom.g - top.g) * t, top.b + (bottom.b - top.b) * t, 1f);
                    pixmap.setColor(base.r, base.g, base.b, alpha);
                }
                pixmap.drawPixel(x, y);
            }
        }
        int split = radius + border;
        return new NinePatchDrawable(new NinePatch(register(pixmap), split, split, split, split));
    }

    private Texture circle(int size, Color center, Color edge) {
        Pixmap pixmap = new Pixmap(size, size, Pixmap.Format.RGBA8888);
        pixmap.setBlending(Pixmap.Blending.None);
        float half = size / 2f;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                float dx = x + 0.5f - half;
                float dy = y + 0.5f - half;
                float dist = (float) Math.sqrt(dx * dx + dy * dy);
                float alpha = Math.max(0f, Math.min(1f, half - dist));
                float t = Math.min(1f, dist / half);
                pixmap.setColor(center.r + (edge.r - center.r) * t, center.g + (edge.g - center.g) * t,
                    center.b + (edge.b - center.b) * t, alpha);
                pixmap.drawPixel(x, y);
            }
        }
        return register(pixmap);
    }

    @Override
    public void dispose() {
        for (Texture texture : textures) {
            texture.dispose();
        }
        textures.clear();
    }
}
