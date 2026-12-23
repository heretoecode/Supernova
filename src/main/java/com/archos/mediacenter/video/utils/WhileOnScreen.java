package com.archos.mediacenter.video.utils;

import android.view.View;
import android.view.ViewTreeObserver;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * What a view asks of its window, for as long as it is in that window and no longer (R346). A window keeps whatever
 * asks it something. A view that has left the window can't reach it any more to say "no longer", so the window went on
 * telling views that were gone, before every picture it drew, and never let go of them.
 */
public final class WhileOnScreen
{
    private WhileOnScreen()
    {
    }

    /** Told before each picture. */
    public static void beforeEachPicture(View view, ViewTreeObserver.OnPreDrawListener told)
    {
        ask(view, window -> window.addOnPreDrawListener(told), window -> window.removeOnPreDrawListener(told));
    }

    /** Told after each time the window is laid out. */
    public static void afterEachLayout(View view, ViewTreeObserver.OnGlobalLayoutListener told)
    {
        ask(view, window -> window.addOnGlobalLayoutListener(told),
            window -> window.removeOnGlobalLayoutListener(told));
    }

    /** Told whenever the focus moves, anywhere in the window. */
    public static void focusMoves(View view, ViewTreeObserver.OnGlobalFocusChangeListener told)
    {
        ask(view, window -> window.addOnGlobalFocusChangeListener(told),
            window -> window.removeOnGlobalFocusChangeListener(told));
    }

    private static void ask(View view, Consumer<ViewTreeObserver> start, Consumer<ViewTreeObserver> stop)
    {
        if (view.isAttachedToWindow())
        {
            start.accept(view.getViewTreeObserver());
        }
        view.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener()
        {
            @Override
            public void onViewAttachedToWindow(View attached)
            {
                start.accept(attached.getViewTreeObserver());
            }

            @Override
            public void onViewDetachedFromWindow(View leaving)
            {
                stop.accept(leaving.getViewTreeObserver());
            }
        });
    }

    /** Once, before the next picture; never if the view leaves the window first. */
    public static void beforeNextPicture(View view, Runnable then)
    {
        beforePictures(view, () ->
        {
            then.run();
            return true;
        });
    }

    /** Before each picture until {@code done} says so, or until the view leaves the window. */
    public static void beforePictures(View view, BooleanSupplier done)
    {
        new UntilDone(view, done).start();
    }

    private static final class UntilDone implements ViewTreeObserver.OnPreDrawListener, View.OnAttachStateChangeListener
    {
        private final View view;
        private final BooleanSupplier done;

        UntilDone(View view, BooleanSupplier done)
        {
            this.view = view;
            this.done = done;
        }

        void start()
        {
            view.getViewTreeObserver().addOnPreDrawListener(this);
            view.addOnAttachStateChangeListener(this);
        }

        private void stop()
        {
            view.getViewTreeObserver().removeOnPreDrawListener(this);
            view.removeOnAttachStateChangeListener(this);
        }

        @Override
        public boolean onPreDraw()
        {
            if (done.getAsBoolean())
            {
                stop();
            }
            return true;
        }

        @Override
        public void onViewAttachedToWindow(View attached)
        {
            // What a view asks before it is in a window goes along with it.
        }

        @Override
        public void onViewDetachedFromWindow(View leaving)
        {
            stop();
        }
    }
}
