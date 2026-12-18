package io.github.starterproject.actions;

import com.badlogic.gdx.math.MathUtils;
import com.badlogic.gdx.scenes.scene2d.Action;
import com.badlogic.gdx.scenes.scene2d.Actor;

/**
 * Constant, never-ending rumble: a sled at full speed that is barely under control.
 * Offsets are computed from the actor's starting position every frame (no drift) by layering
 * fast incommensurate sine waves with per-frame jitter, plus a small wobbling rotation.
 */
public class RumbleAction extends Action {
    private final float intensity;
    private float time;
    private float baseX;
    private float baseY;
    private boolean started;

    /** @param intensity 1 = gentle rumble; higher values shake harder and wobble more. */
    public RumbleAction(float intensity) {
        this.intensity = intensity;
    }

    @Override
    public boolean act(float delta) {
        Actor actor = getTarget();
        if (actor == null) return true;
        if (!started) {
            started = true;
            baseX = actor.getX();
            baseY = actor.getY();
        }
        time += delta;

        float amp = 1.5f * intensity;
        float x = amp * (0.55f * MathUtils.sin(time * 71f) + 0.30f * MathUtils.sin(time * 43f + 1.3f))
            + MathUtils.random(-0.35f, 0.35f) * amp;
        float y = amp * (0.60f * MathUtils.sin(time * 83f + 0.7f) + 0.25f * MathUtils.sin(time * 37f + 2.1f))
            + MathUtils.random(-0.35f, 0.35f) * amp;
        // Occasional heavier lurch as the sled slides around.
        float lurch = MathUtils.sin(time * 2.3f) * MathUtils.sin(time * 5.9f + 0.8f);
        x += lurch * 2.5f * intensity;

        float rotation = intensity * (0.9f * MathUtils.sin(time * 9f) + 0.5f * MathUtils.sin(time * 23f + 0.4f)
            + MathUtils.random(-0.25f, 0.25f)) + lurch * 1.5f * intensity;

        actor.setPosition(baseX + x, baseY + y);
        actor.setRotation(rotation);
        return false;
    }
}
