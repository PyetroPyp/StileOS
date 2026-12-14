package tv.stile.home;

import android.content.Context;
import android.graphics.*;
import android.view.View;

/** Diffuse light behind the wordmark, fading to black behind the shelves. */
final class Aurora extends View {
    private final Paint light = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[][] palettes = {
        {0xff035962, 0xff3748a0, 0xffac452b},
        {0xff4235ab, 0xff852857, 0xffea7842},
        {0xff243243, 0xff454b59, 0xff36423e}
    };
    private int theme;

    Aurora(Context context) { super(context); }

    void select(int value) {
        theme = value;
        invalidate();
    }

    @Override protected void onDraw(Canvas canvas) {
        int w = getWidth(), h = getHeight();
        canvas.drawColor(0xff08090c);
        canvas.save();
        canvas.scale(w, h);
        for (int i = 0; i < 3; i++) {
            int rgb = palettes[theme][i];
            light.setShader(new RadialGradient(.13f + .36f*i, i == 1 ? .28f : .39f,
                .42f, rgb, rgb & 0xffffff, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, 1, 1, light);
        }
        light.setShader(new LinearGradient(0, 0, 0, .64f,
            new int[]{0xff08090c, 0x2208090c, 0x5508090c, 0xff08090c},
            new float[]{0,.45f,.63f,1}, Shader.TileMode.CLAMP));
        canvas.drawRect(0, 0, 1, 1, light);
        canvas.restore();
    }
}
