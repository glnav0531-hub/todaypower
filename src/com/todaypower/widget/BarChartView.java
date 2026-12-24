package com.todaypower.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;

/** 近 7 天用电柱状图（自绘）：顶部数值、底部日期、圆角柱、最后一天高亮。 */
public class BarChartView extends View {
    private String[] labels = new String[0];
    private double[] values = new double[0];
    private boolean money = false;
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint lastPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint valuePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint labelPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint unitPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public BarChartView(Context c) {
        super(c);
        init();
    }

    public BarChartView(Context c, AttributeSet a) {
        super(c, a);
        init();
    }

    private float dp(float v) {
        return v * getResources().getDisplayMetrics().density;
    }

    private void init() {
        barPaint.setColor(Color.parseColor("#3B82F6"));
        lastPaint.setColor(Color.parseColor("#0EA5E9"));
        trackPaint.setColor(Color.parseColor("#EEF2FF"));
        valuePaint.setColor(Color.parseColor("#475569"));
        valuePaint.setTextSize(dp(10));
        valuePaint.setTextAlign(Paint.Align.CENTER);
        valuePaint.setFakeBoldText(true);
        labelPaint.setColor(Color.parseColor("#94A3B8"));
        labelPaint.setTextSize(dp(10));
        labelPaint.setTextAlign(Paint.Align.CENTER);
        unitPaint.setColor(Color.parseColor("#94A3B8"));
        unitPaint.setTextSize(dp(9));
        unitPaint.setTextAlign(Paint.Align.CENTER);
    }

    public void setData(String[] labels, double[] values, boolean money) {
        this.labels = labels == null ? new String[0] : labels;
        this.values = values == null ? new double[0] : values;
        this.money = money;
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int n = Math.min(labels.length, values.length);
        if (n == 0) {
            labelPaint.setTextAlign(Paint.Align.CENTER);
            canvas.drawText("获取数据后显示近 7 天趋势", getWidth() / 2f, getHeight() / 2f, labelPaint);
            return;
        }
        float padTop = dp(26), padBottom = dp(24), padSide = dp(4);
        float w = getWidth() - padSide * 2;
        float h = getHeight() - padTop - padBottom;
        if (h <= 0 || w <= 0) return;
        double max = 0.01;
        for (int i = 0; i < n; i++) max = Math.max(max, values[i]);
        float slot = w / n;
        float barW = Math.min(slot * 0.46f, dp(26));
        float baseY = padTop + h;
        for (int i = 0; i < n; i++) {
            float cx = padSide + slot * i + slot / 2f;
            // 轨道
            RectF track = new RectF(cx - barW / 2f, padTop, cx + barW / 2f, baseY);
            canvas.drawRoundRect(track, dp(8), dp(8), trackPaint);
            float bh = (float) (Math.max(0.0, values[i]) / max * h);
            if (bh < dp(4)) bh = dp(4);
            RectF bar = new RectF(cx - barW / 2f, baseY - bh, cx + barW / 2f, baseY);
            canvas.drawRoundRect(bar, dp(8), dp(8), i == n - 1 ? lastPaint : barPaint);
            String v = String.format(java.util.Locale.CHINA, "%.1f", values[i]);
            canvas.drawText(v, cx, baseY - bh - dp(6), valuePaint);
            canvas.drawText(labels[i], cx, baseY + dp(15), labelPaint);
        }
    }
}
