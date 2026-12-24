package cc.pfa87.ods9;

import android.content.Context;
import android.util.AttributeSet;
import android.view.View;
import android.view.ViewGroup;

import java.util.function.IntUnaryOperator;

/** Children of one width, on one row or on two even ones when a finger needs the room:
 *  nothing is ever cut at the edge of the screen. The first child may keep its own width. */
public final class EvenRows extends ViewGroup {
    private int gap;
    private int narrowest = 1;
    private int widest = Integer.MAX_VALUE;
    private boolean lead;
    private IntUnaryOperator height = width -> width;
    private int perRow = 1;

    public EvenRows(Context context, AttributeSet attrs) {
        super(context, attrs);
    }

    void shape(int gap, int narrowest, int widest, boolean lead, IntUnaryOperator height) {
        this.gap = gap;
        this.narrowest = narrowest;
        this.widest = widest;
        this.lead = lead;
        this.height = height;
        requestLayout();
    }

    private int each(int width, int first, int count) {
        int shared = Math.max(1, lead ? count - 1 : count);
        return (width - first - (count - 1) * gap) / shared;
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec);
        int inside = width - getPaddingLeft() - getPaddingRight();
        int count = getChildCount();
        if (count == 0) {
            setMeasuredDimension(width, 0);
            return;
        }
        int first = 0;
        if (lead) {
            getChildAt(0).measure(MeasureSpec.UNSPECIFIED, MeasureSpec.UNSPECIFIED);
            first = getChildAt(0).getMeasuredWidth();
        }
        int rows = count > 1 && each(inside, first, count) < narrowest ? 2 : 1;
        perRow = (count + rows - 1) / rows;
        int cell = Math.max(1, Math.min(widest, each(inside, first, perRow)));
        int tall = height.applyAsInt(cell);
        for (int i = 0; i < count; i++) {
            getChildAt(i).measure(MeasureSpec.makeMeasureSpec(lead && i == 0 ? first : cell, MeasureSpec.EXACTLY),
                    MeasureSpec.makeMeasureSpec(tall, MeasureSpec.EXACTLY));
        }
        setMeasuredDimension(width, rows * tall + (rows - 1) * gap + getPaddingTop() + getPaddingBottom());
    }

    @Override
    protected void onLayout(boolean changed, int left, int top, int right, int bottom) {
        int x = getPaddingLeft();
        int y = getPaddingTop();
        for (int i = 0; i < getChildCount(); i++) {
            View child = getChildAt(i);
            if (i > 0 && i % perRow == 0) {
                x = getPaddingLeft();
                y += child.getMeasuredHeight() + gap;
            }
            child.layout(x, y, x + child.getMeasuredWidth(), y + child.getMeasuredHeight());
            x += child.getMeasuredWidth() + gap;
        }
    }
}
