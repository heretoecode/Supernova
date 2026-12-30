package com.archos.mediacenter.video.player;

import android.graphics.Rect;
import android.view.View;
import android.view.ViewGroup;

import com.archos.mediacenter.video.R;

import java.util.function.BooleanSupplier;

/** #303: the player's line of controls, as the Skip button sees it: where it stands on it and the room it needs. */
final class SkipButtonLine implements PreviewUpNext.ControlsLine
{
    private final View controls;
    private final View line;
    private final View transport;
    private final View settings;
    private final View progress;
    private final BooleanSupplier showing;
    private final BooleanSupplier seeking;
    private final PlayerPartsStrip strip;
    private final Runnable used;

    private SkipButtonLine(View controls, View line, View transport, View settings, View progress,
                           BooleanSupplier showing, BooleanSupplier seeking, PlayerPartsStrip strip, Runnable used)
    {
        this.controls = controls;
        this.line = line;
        this.transport = transport;
        this.settings = settings;
        this.progress = progress;
        this.showing = showing;
        this.seeking = seeking;
        this.strip = strip;
        this.used = used;
    }

    /** Null for controls without this line. */
    static SkipButtonLine on(View controls, View line, View progress, BooleanSupplier showing, BooleanSupplier seeking,
                             PlayerPartsStrip strip, Runnable used)
    {
        View transport = controls == null ? null : controls.findViewById(R.id.preview_transport);
        View settings = controls == null ? null : controls.findViewById(R.id.preview_more_group);
        return line == null || transport == null || settings == null ? null
            : new SkipButtonLine(controls, line, transport, settings, progress, showing, seeking, strip, used);
    }

    @Override
    public Rect place()
    {
        int[] at = new int[2];
        if (showing.getAsBoolean() && line.getVisibility() == View.VISIBLE && transport.isLaidOut()
            && !transport.isLayoutRequested())
        {
            transport.getLocationOnScreen(at);
            int right = at[0] + transport.getWidth();
            settings.getLocationOnScreen(at);
            return new Rect(right - settings.getWidth(), at[1], right, at[1] + settings.getHeight());
        }
        return placeWhileHidden(at);
    }

    /** Laid out in thought, with the tabs that wait under the line, so nothing jumps when it comes up. */
    private Rect placeWhileHidden(int[] at)
    {
        if (strip != null)
        {
            strip.refresh();
        }
        ViewGroup.MarginLayoutParams margins = (ViewGroup.MarginLayoutParams) line.getLayoutParams();
        int width = controls.getWidth() - margins.leftMargin - margins.rightMargin;
        if (width <= 0)
        {
            return null;
        }
        line.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                     View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        controls.getLocationOnScreen(at);
        int foot = at[1] + controls.getHeight() - margins.bottomMargin;
        int middle = foot - line.getMeasuredHeight() + line.getPaddingTop() + transport.getMeasuredHeight() / 2;
        int right = at[0] + margins.leftMargin + width - line.getPaddingRight();
        int size = settings.getMeasuredHeight();
        return new Rect(right - size, middle - size / 2, right, middle - size / 2 + size);
    }

    @Override
    public void leaveRoom(int pixels)
    {
        if (transport.getPaddingRight() != pixels)
        {
            transport.setPadding(transport.getPaddingLeft(), transport.getPaddingTop(), pixels,
                                 transport.getPaddingBottom());
        }
    }

    @Override
    public boolean seeking()
    {
        return seeking.getAsBoolean();
    }

    @Override
    public View settings()
    {
        return controls.findViewById(R.id.preview_more);
    }

    @Override
    public View bar()
    {
        return progress;
    }

    @Override
    public void inUse()
    {
        used.run();
    }
}
