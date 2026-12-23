package cc.pfa87.ods9;

import android.animation.ValueAnimator;
import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.widget.TextView;

/** The value stays readable while the arc fills. A skipped rack has no score. */
public final class ScoreRing extends TextView {
    private final Paint pen = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF circle = new RectF();
    private final int track;
    private ValueAnimator animator;
    private float sweep;

    public ScoreRing(Context context, AttributeSet attrs) {
        super(context, attrs);
        pen.setStrokeWidth(4 * getResources().getDisplayMetrics().density);
        pen.setStyle(Paint.Style.STROKE);
        pen.setStrokeCap(Paint.Cap.ROUND);
        track = context.getColor(R.color.rack_track);
    }

    void setScore(int percent) {
        if (animator != null) animator.cancel();
        setText(percent < 0 ? "—" : getResources().getString(R.string.round_percent, percent));
        setTextColor(getContext().getColor(percent < 0 ? R.color.muted
                : percent == 100 ? R.color.ok : R.color.gold));
        sweep = 360f * Math.max(0, percent) / 100f;
        if (sweep > 0 && ValueAnimator.areAnimatorsEnabled()) {
            animator = ValueAnimator.ofFloat(0, sweep);
            animator.setDuration(360);
            animator.addUpdateListener(a -> {
                sweep = (float) a.getAnimatedValue();
                invalidate();
            });
            animator.start();
        }
        invalidate();
    }

    @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
        super.onSizeChanged(w, h, oldW, oldH);
        float inset = pen.getStrokeWidth() / 2f + 1;
        circle.set(inset, inset, w - inset, h - inset);
    }

    @Override protected void onDraw(Canvas canvas) {
        pen.setColor(track);
        canvas.drawOval(circle, pen);
        if (sweep > 0) {
            pen.setColor(getCurrentTextColor());
            canvas.drawArc(circle, -90, sweep, false, pen);
        }
        super.onDraw(canvas);
    }

    @Override protected void onDetachedFromWindow() {
        if (animator != null) animator.end();
        super.onDetachedFromWindow();
    }
}
