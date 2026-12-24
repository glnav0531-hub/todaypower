package com.todaypower.widget;

import java.util.List;

/**
 * 日用电量线性回归模型：
 * 用电 = b0 + b1·周末 + b2·节假日 + b3·制冷度(日均>26℃部分) + b4·采暖度(日均<18℃部分) + b5·雨天
 */
public final class UsageModel {
    public double b0, bWeekend, bHoliday, bCdd, bHdd, bRain;
    public int n;
    public double r2;
    public boolean valid;
    private double meanY;

    public static double[] features(double tmean, boolean weekend, boolean holiday, boolean rain) {
        double cdd = Math.max(0, tmean - 26.0);
        double hdd = Math.max(0, 18.0 - tmean);
        return new double[]{1.0, weekend ? 1.0 : 0.0, holiday ? 1.0 : 0.0, cdd, hdd, rain ? 1.0 : 0.0};
    }

    /** rows 每个元素长度为 7：6 个特征 + 当日用电量 */
    public static UsageModel fit(List<double[]> rows) {
        UsageModel m = new UsageModel();
        if (rows == null || rows.size() < 8) {
            m.valid = false;
            return m;
        }
        int n = rows.size();
        int p = 6;
        double[][] a = new double[p][p];
        double[] b = new double[p];
        double sumY = 0;
        for (double[] r : rows) {
            for (int i = 0; i < p; i++) {
                b[i] += r[i] * r[p];
                for (int j = 0; j < p; j++) a[i][j] += r[i] * r[j];
            }
            sumY += r[p];
        }
        for (int i = 0; i < p; i++) a[i][i] += 1e-4; // 轻微正则，避免共线导致奇异
        double[] x = solve(a, b);
        if (x == null) {
            m.valid = false;
            return m;
        }
        m.b0 = x[0];
        m.bWeekend = x[1];
        m.bHoliday = x[2];
        m.bCdd = x[3];
        m.bHdd = x[4];
        m.bRain = x[5];
        m.n = n;
        m.meanY = sumY / n;
        double ssTot = 0, ssRes = 0;
        for (double[] r : rows) {
            double yhat = 0;
            for (int i = 0; i < p; i++) yhat += x[i] * r[i];
            ssTot += Math.pow(r[p] - m.meanY, 2);
            ssRes += Math.pow(r[p] - yhat, 2);
        }
        m.r2 = ssTot > 1e-9 ? Math.max(0, 1 - ssRes / ssTot) : 0;
        m.valid = true;
        return m;
    }

    public double predict(double tmean, boolean weekend, boolean holiday, boolean rain) {
        if (!valid) return Math.max(0, meanY);
        double[] f = features(tmean, weekend, holiday, rain);
        double y = 0;
        y += b0 * f[0];
        y += bWeekend * f[1];
        y += bHoliday * f[2];
        y += bCdd * f[3];
        y += bHdd * f[4];
        y += bRain * f[5];
        return Math.max(0.05, y);
    }

    /** 高斯消元求线性方程组。 */
    private static double[] solve(double[][] aIn, double[] bIn) {
        int n = bIn.length;
        double[][] a = new double[n][n];
        double[] b = new double[n];
        for (int i = 0; i < n; i++) {
            a[i] = aIn[i].clone();
            b[i] = bIn[i];
        }
        for (int col = 0; col < n; col++) {
            int piv = col;
            for (int r = col + 1; r < n; r++) {
                if (Math.abs(a[r][col]) > Math.abs(a[piv][col])) piv = r;
            }
            if (Math.abs(a[piv][col]) < 1e-12) return null;
            double[] tr = a[col];
            a[col] = a[piv];
            a[piv] = tr;
            double tb = b[col];
            b[col] = b[piv];
            b[piv] = tb;
            for (int r = 0; r < n; r++) {
                if (r == col) continue;
                double f = a[r][col] / a[col][col];
                for (int c = col; c < n; c++) a[r][c] -= f * a[col][c];
                b[r] -= f * b[col];
            }
        }
        double[] x = new double[n];
        for (int i = 0; i < n; i++) x[i] = b[i] / a[i][i];
        for (double v : x) {
            if (Double.isNaN(v) || Double.isInfinite(v)) return null;
        }
        return x;
    }
}
