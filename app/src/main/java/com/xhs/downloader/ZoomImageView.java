package com.xhs.downloader;

import android.content.Context;
import android.graphics.Matrix;
import android.graphics.drawable.Drawable;
import android.util.AttributeSet;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;

import androidx.appcompat.widget.AppCompatImageView;

/** 支持双指缩放、双击放大和拖动查看的大图控件。 */
public class ZoomImageView extends AppCompatImageView {

    private final Matrix matrix = new Matrix();
    private final float[] values = new float[9];
    private final ScaleGestureDetector scaleDetector;
    private final GestureDetector gestureDetector;
    private float lastX;
    private float lastY;

    public ZoomImageView(Context context) {
        this(context, null);
    }

    public ZoomImageView(Context context, AttributeSet attrs) {
        super(context, attrs);
        super.setScaleType(ScaleType.MATRIX);
        scaleDetector = new ScaleGestureDetector(context,
                new ScaleGestureDetector.SimpleOnScaleGestureListener() {
                    @Override
                    public boolean onScale(ScaleGestureDetector detector) {
                        float factor = detector.getScaleFactor();
                        matrix.postScale(factor, factor, detector.getFocusX(), detector.getFocusY());
                        clampAndApply();
                        return true;
                    }
                });
        gestureDetector = new GestureDetector(context,
                new GestureDetector.SimpleOnGestureListener() {
                    @Override
                    public boolean onDoubleTap(MotionEvent e) {
                        matrix.getValues(values);
                        float current = values[Matrix.MSCALE_X];
                        float target = current < minScale() * 1.5f ? minScale() * 2.5f : minScale();
                        float factor = target / current;
                        matrix.postScale(factor, factor, e.getX(), e.getY());
                        clampAndApply();
                        return true;
                    }
                });
    }

    @Override
    public void setImageDrawable(Drawable drawable) {
        super.setImageDrawable(drawable);
        post(this::reset);
    }

    @Override
    protected void onSizeChanged(int w, int h, int oldw, int oldh) {
        super.onSizeChanged(w, h, oldw, oldh);
        reset();
    }

    public void reset() {
        Drawable drawable = getDrawable();
        if (drawable == null || getWidth() == 0 || getHeight() == 0) {
            matrix.reset();
            setImageMatrix(matrix);
            return;
        }
        float dw = drawable.getIntrinsicWidth();
        float dh = drawable.getIntrinsicHeight();
        if (dw <= 0 || dh <= 0) {
            return;
        }
        float cw = getWidth() - getPaddingLeft() - getPaddingRight();
        float ch = getHeight() - getPaddingTop() - getPaddingBottom();
        float scale = Math.min(cw / dw, ch / dh);
        matrix.reset();
        matrix.postScale(scale, scale);
        matrix.postTranslate(getPaddingLeft() + (cw - dw * scale) / 2f,
                getPaddingTop() + (ch - dh * scale) / 2f);
        setImageMatrix(matrix);
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        scaleDetector.onTouchEvent(event);
        gestureDetector.onTouchEvent(event);
        switch (event.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                lastX = event.getX();
                lastY = event.getY();
                break;
            case MotionEvent.ACTION_MOVE:
                if (!scaleDetector.isInProgress() && event.getPointerCount() == 1) {
                    float dx = event.getX() - lastX;
                    float dy = event.getY() - lastY;
                    lastX = event.getX();
                    lastY = event.getY();
                    matrix.postTranslate(dx, dy);
                    clampAndApply();
                }
                break;
            default:
                break;
        }
        return true;
    }

    private float minScale() {
        Drawable drawable = getDrawable();
        if (drawable == null || getWidth() == 0 || getHeight() == 0) {
            return 1f;
        }
        float dw = drawable.getIntrinsicWidth();
        float dh = drawable.getIntrinsicHeight();
        if (dw <= 0 || dh <= 0) {
            return 1f;
        }
        float cw = getWidth() - getPaddingLeft() - getPaddingRight();
        float ch = getHeight() - getPaddingTop() - getPaddingBottom();
        return Math.min(cw / dw, ch / dh);
    }

    private void clampAndApply() {
        Drawable drawable = getDrawable();
        if (drawable == null) {
            setImageMatrix(matrix);
            return;
        }
        float min = minScale();
        matrix.getValues(values);
        float scale = values[Matrix.MSCALE_X];
        float max = min * 4f;
        if (scale < min) {
            float factor = min / scale;
            matrix.postScale(factor, factor, getWidth() / 2f, getHeight() / 2f);
            matrix.getValues(values);
        } else if (scale > max) {
            float factor = max / scale;
            matrix.postScale(factor, factor, getWidth() / 2f, getHeight() / 2f);
            matrix.getValues(values);
        }

        float dw = drawable.getIntrinsicWidth() * values[Matrix.MSCALE_X];
        float dh = drawable.getIntrinsicHeight() * values[Matrix.MSCALE_Y];
        float cw = getWidth() - getPaddingLeft() - getPaddingRight();
        float ch = getHeight() - getPaddingTop() - getPaddingBottom();
        float tx = values[Matrix.MTRANS_X];
        float ty = values[Matrix.MTRANS_Y];

        if (dw <= cw) {
            tx = getPaddingLeft() + (cw - dw) / 2f;
        } else {
            tx = Math.min(getPaddingLeft(), Math.max(getWidth() - getPaddingRight() - dw, tx));
        }
        if (dh <= ch) {
            ty = getPaddingTop() + (ch - dh) / 2f;
        } else {
            ty = Math.min(getPaddingTop(), Math.max(getHeight() - getPaddingBottom() - dh, ty));
        }
        matrix.postTranslate(tx - values[Matrix.MTRANS_X], ty - values[Matrix.MTRANS_Y]);
        setImageMatrix(matrix);
    }
}
