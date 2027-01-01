package com.archos.mediacenter.video.leanback.search;

import android.content.Context;
import android.graphics.Paint;
import android.text.TextUtils;
import android.util.TypedValue;
import androidx.appcompat.widget.AppCompatTextView;

/**
 * A name on one line that gets smaller until it fits (owner, 1 Jan 2027: "Science Fiction" lost its end on Search's
 * genre card). A name that fits keeps its full size; only one too long at the smallest size still ends in "…".
 */
final class FittingName extends AppCompatTextView
{
    private static final float STEP_SP = 0.5f;
    private final float full;
    private final float smallest;
    private final float step;

    FittingName(Context context, float fullSp, float smallestSp)
    {
        super(context);
        full = pixels(context, fullSp);
        smallest = pixels(context, smallestSp);
        step = pixels(context, STEP_SP);
        setSingleLine(true);
        setEllipsize(TextUtils.TruncateAt.END);
        setTextSize(TypedValue.COMPLEX_UNIT_PX, full);
    }

    private static float pixels(Context context, float sp)
    {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_SP, sp, context.getResources().getDisplayMetrics());
    }

    @Override
    protected void onMeasure(int widthSpec, int heightSpec)
    {
        if (MeasureSpec.getMode(widthSpec) != MeasureSpec.UNSPECIFIED)
        {
            float size = sizeFor(MeasureSpec.getSize(widthSpec) - getCompoundPaddingLeft()
                                 - getCompoundPaddingRight());
            if (size != getTextSize())
                setTextSize(TypedValue.COMPLEX_UNIT_PX, size);
        }
        super.onMeasure(widthSpec, heightSpec);
    }

    private float sizeFor(int room)
    {
        Paint letters = new Paint(getPaint());
        String words = getText().toString();
        float size = full;
        letters.setTextSize(size);
        while (size > smallest && Math.ceil(letters.measureText(words)) > room)
        {
            size = Math.max(smallest, size - step);
            letters.setTextSize(size);
        }
        return size;
    }
}
