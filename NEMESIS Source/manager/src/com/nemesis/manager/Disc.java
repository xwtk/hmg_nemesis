package com.nemesis.manager;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.RadialGradient;
import android.graphics.Shader;
import android.util.AttributeSet;
import android.view.View;

/** NEMESIS's logo beside its name: the dark disc with the pill across it, the same by day and by night. Sizes are in
 *  hundredths of its width, as in the website's drawing. */
public class Disc extends View {
    private final Paint disc = new Paint(Paint.ANTI_ALIAS_FLAG), shade = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint ring = new Paint(Paint.ANTI_ALIAS_FLAG), pill = new Paint(Paint.ANTI_ALIAS_FLAG);

    public Disc(Context c, AttributeSet a) {
        super(c, a);
        ring.setStyle(Paint.Style.STROKE);
        ring.setColor(0xFF4A4A4A);
        pill.setStrokeCap(Paint.Cap.ROUND);
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        float k = w / 100f;
        disc.setShader(new LinearGradient(0, 0, 0, w, new int[] {0xFF595959, 0xFF2B2B2B, 0xFF141414}, new float[] {0, 0.55f, 1},
                Shader.TileMode.CLAMP));
        shade.setShader(new RadialGradient(50 * k, 42 * k, 60 * k, new int[] {0, 0, 0x8C000000}, new float[] {0, 0.62f, 1},
                Shader.TileMode.CLAMP));
        ring.setStrokeWidth(Math.max(1, k));
        pill.setShader(new LinearGradient(27 * k, 73 * k, 73 * k, 27 * k, 0xFF5A5A5A, 0xFF8B8B8B, Shader.TileMode.CLAMP));
    }

    @Override
    protected void onDraw(Canvas c) {
        float k = getWidth() / 100f, mid = 50 * k;
        c.drawCircle(mid, mid, 49 * k, disc);
        c.drawCircle(mid, mid, 49 * k, shade);
        c.drawCircle(mid, mid, 48.5f * k, ring);
        Shader light = pill.getShader();
        pill.setShader(null);
        pill.setColor(0x52000000);
        pill.setStrokeWidth(18 * k);
        c.drawLine(34 * k, 69.6f * k, 68.3f * k, 33.9f * k, pill);
        pill.setColor(0xFF000000);
        pill.setShader(light);
        pill.setStrokeWidth(16.6f * k);
        c.drawLine(32.7f * k, 67.8f * k, 67 * k, 32.1f * k, pill);
    }
}
