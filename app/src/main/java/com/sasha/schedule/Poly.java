package com.sasha.schedule;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Многочлен от одной буквы с точными дробными коэффициентами. */
public final class Poly {
    public final Frac[] c; // c[i] — коэффициент при x^i; у нулевого многочлена длина 0

    public Poly(Frac... coef) {
        int n = coef.length;
        while (n > 0 && coef[n - 1].isZero()) n--;
        c = Arrays.copyOf(coef, n);
    }

    public static Poly constant(Frac f) {
        return new Poly(f);
    }

    public static Poly x() {
        return new Poly(Frac.ZERO, Frac.ONE);
    }

    public int deg() {
        return c.length - 1;
    }

    public boolean isZero() {
        return c.length == 0;
    }

    public Frac lead() {
        return c.length == 0 ? Frac.ZERO : c[c.length - 1];
    }

    public Frac coef(int i) {
        return i < c.length ? c[i] : Frac.ZERO;
    }

    public Poly add(Poly o) {
        int n = Math.max(c.length, o.c.length);
        Frac[] r = new Frac[n];
        for (int i = 0; i < n; i++) r[i] = coef(i).add(o.coef(i));
        return new Poly(r);
    }

    public Poly sub(Poly o) {
        return add(o.scale(Frac.of(-1)));
    }

    public Poly scale(Frac k) {
        Frac[] r = new Frac[c.length];
        for (int i = 0; i < c.length; i++) r[i] = c[i].mul(k);
        return new Poly(r);
    }

    public Poly mul(Poly o) {
        if (isZero() || o.isZero()) return new Poly();
        Frac[] r = new Frac[c.length + o.c.length - 1];
        Arrays.fill(r, Frac.ZERO);
        for (int i = 0; i < c.length; i++) {
            for (int j = 0; j < o.c.length; j++) r[i + j] = r[i + j].add(c[i].mul(o.c[j]));
        }
        return new Poly(r);
    }

    public Poly pow(int e) {
        Poly r = constant(Frac.ONE);
        for (int i = 0; i < e; i++) r = r.mul(this);
        return r;
    }

    public Frac eval(Frac x) {
        Frac r = Frac.ZERO;
        for (int i = c.length - 1; i >= 0; i--) r = r.mul(x).add(c[i]);
        return r;
    }

    public double evalD(double x) {
        double r = 0;
        for (int i = c.length - 1; i >= 0; i--) r = r * x + c[i].toDouble();
        return r;
    }

    public Poly derivative() {
        if (c.length <= 1) return new Poly();
        Frac[] r = new Frac[c.length - 1];
        for (int i = 1; i < c.length; i++) r[i - 1] = c[i].mul(Frac.of(i));
        return new Poly(r);
    }

    public Poly integral() {
        Frac[] r = new Frac[c.length + 1];
        r[0] = Frac.ZERO;
        for (int i = 0; i < c.length; i++) r[i + 1] = c[i].div(Frac.of(i + 1));
        return new Poly(r);
    }

    /** Деление на (x − r) по схеме Горнера; остаток отбрасывается (для корня он нулевой). */
    public Poly divLinear(Frac r) {
        int n = c.length;
        if (n <= 1) return new Poly();
        Frac[] q = new Frac[n - 1];
        Frac carry = Frac.ZERO;
        for (int i = n - 1; i >= 1; i--) {
            carry = carry.mul(r).add(c[i]);
            q[i - 1] = carry;
        }
        return new Poly(q);
    }

    // ------------------------------------------------------------------ разбор

    /** Многочлен от x из дерева или null, если выражение не многочлен (или есть другие буквы). */
    public static Poly from(Node n, String x) {
        switch (n.t) {
            case Node.NUM:
                return constant(n.v);
            case Node.VAR:
                return n.s.equals(x) ? x() : null;
            case Node.NEG: {
                Poly a = from(n.a, x);
                return a == null ? null : a.scale(Frac.of(-1));
            }
            case Node.ADD: case Node.SUB: case Node.MUL: {
                Poly a = from(n.a, x), b = from(n.b, x);
                if (a == null || b == null) return null;
                if (n.t == Node.ADD) return a.add(b);
                if (n.t == Node.SUB) return a.sub(b);
                return a.mul(b);
            }
            case Node.DIV: {
                Poly a = from(n.a, x), b = from(n.b, x);
                if (a == null || b == null || b.deg() != 0) return null;
                return a.scale(Frac.ONE.div(b.c[0]));
            }
            case Node.POW: {
                Poly a = from(n.a, x);
                if (a == null || n.b.t != Node.NUM || !n.b.v.isInt()) {
                    return constantPoly(n);
                }
                Integer e = n.b.v.toIntOrNull();
                if (e == null || e < 0 || e > 60) return null;
                return a.pow(e);
            }
            default:
                return constantPoly(n);
        }
    }

    private static Poly constantPoly(Node n) {
        if (!Node.vars(n).isEmpty()) return null;
        try {
            Node.V v = Node.eval(n, null);
            return v.exact() ? constant(v.f) : null;
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ----------------------------------------------------------- рациональные корни

    public static final class Factored {
        public Frac lead = Frac.ONE;
        public List<Frac> roots = new ArrayList<>(); // с повторениями
        public Poly rest = constant(Frac.ONE);       // унитарный остаток без рациональных корней
    }

    private static List<BigInteger> divisors(BigInteger n) {
        List<BigInteger> r = new ArrayList<>();
        n = n.abs();
        if (n.signum() == 0 || n.bitLength() > 40) return r;
        long v = n.longValue();
        for (long i = 1; i * i <= v; i++) {
            if (v % i == 0) {
                r.add(BigInteger.valueOf(i));
                if (i * i != v) r.add(BigInteger.valueOf(v / i));
            }
        }
        return r;
    }

    private static BigInteger lcm(BigInteger a, BigInteger b) {
        return a.multiply(b).divide(a.gcd(b));
    }

    /** Один рациональный корень или null. */
    private Frac oneRationalRoot() {
        if (deg() < 1) return null;
        if (c[0].isZero()) return Frac.ZERO;
        if (deg() == 1) return c[0].neg().div(c[1]);
        BigInteger den = BigInteger.ONE;
        for (Frac f : c) den = lcm(den, f.d);
        BigInteger a0 = c[0].mul(Frac.of(den)).n;
        BigInteger an = lead().mul(Frac.of(den)).n;
        List<BigInteger> ps = divisors(a0), qs = divisors(an);
        for (BigInteger p : ps) {
            for (BigInteger q : qs) {
                if (!p.gcd(q).equals(BigInteger.ONE)) continue;
                for (int sg = 1; sg >= -1; sg -= 2) {
                    Frac cand = new Frac(p.multiply(BigInteger.valueOf(sg)), q);
                    if (eval(cand).isZero()) return cand;
                }
            }
        }
        return null;
    }

    public Factored factor() {
        Factored f = new Factored();
        f.lead = lead();
        Poly p = this.scale(Frac.ONE.div(lead()));
        while (p.deg() >= 1) {
            Frac r = p.oneRationalRoot();
            if (r == null) break;
            f.roots.add(r);
            p = p.divLinear(r);
        }
        f.rest = p;
        return f;
    }

    // ---------------------------------------------------------- численные корни

    /** Действительные корни приближённо (метод Дюрана — Кернера + уточнение). */
    public double[] realRoots() {
        int n = deg();
        if (n < 1) return new double[0];
        double[] a = new double[n + 1];
        double lead = lead().toDouble();
        for (int i = 0; i <= n; i++) a[i] = c[i].toDouble() / lead;
        double[] re = new double[n], im = new double[n];
        double bound = 1;
        for (int i = 0; i < n; i++) bound = Math.max(bound, 1 + Math.abs(a[i]));
        for (int k = 0; k < n; k++) {
            double ang = 2 * Math.PI * k / n + 0.4;
            double rad = Math.min(bound, 1 + Math.pow(Math.abs(a[0]), 1.0 / n));
            re[k] = rad * Math.cos(ang);
            im[k] = rad * Math.sin(ang);
        }
        for (int it = 0; it < 2000; it++) {
            double delta = 0;
            for (int k = 0; k < n; k++) {
                double pr = 1, pi = 0;
                for (int i = n - 1; i >= 0; i--) {
                    double nr = pr * re[k] - pi * im[k] + a[i];
                    double ni = pr * im[k] + pi * re[k];
                    pr = nr;
                    pi = ni;
                }
                double dr = 1, di = 0;
                for (int j = 0; j < n; j++) {
                    if (j == k) continue;
                    double xr = re[k] - re[j], xi = im[k] - im[j];
                    double nr = dr * xr - di * xi;
                    double ni = dr * xi + di * xr;
                    dr = nr;
                    di = ni;
                }
                double den = dr * dr + di * di;
                if (den == 0) continue;
                double qr = (pr * dr + pi * di) / den;
                double qi = (pi * dr - pr * di) / den;
                re[k] -= qr;
                im[k] -= qi;
                delta = Math.max(delta, Math.abs(qr) + Math.abs(qi));
            }
            if (delta < 1e-14) break;
        }
        List<Double> out = new ArrayList<>();
        Poly d = derivative();
        for (int k = 0; k < n; k++) {
            if (Math.abs(im[k]) > 1e-5 * (1 + Math.abs(re[k]))) continue;
            double x = re[k];
            for (int s = 0; s < 30; s++) {
                double dv = d.evalD(x);
                if (Math.abs(dv) < 1e-14) break;
                double nx = x - evalD(x) / dv;
                if (Double.isNaN(nx) || Math.abs(nx - x) > 1) break;
                x = nx;
            }
            out.add(x);
        }
        java.util.Collections.sort(out);
        List<Double> uniq = new ArrayList<>();
        for (double v : out) {
            if (uniq.isEmpty() || Math.abs(v - uniq.get(uniq.size() - 1)) > 1e-5 * (1 + Math.abs(v))) uniq.add(v);
        }
        double[] r = new double[uniq.size()];
        for (int i = 0; i < r.length; i++) r[i] = uniq.get(i);
        return r;
    }

    // ------------------------------------------------------------------- печать

    private static final String SUP = "⁰¹²³⁴⁵⁶⁷⁸⁹";

    public static String power(String x, int p) {
        if (p == 1) return x;
        if (p >= 2 && p <= 9) return x + SUP.charAt(p);
        return x + "^" + p;
    }

    public String str(String x) {
        if (isZero()) return "0";
        StringBuilder sb = new StringBuilder();
        for (int i = c.length - 1; i >= 0; i--) {
            Frac k = c[i];
            if (k.isZero()) continue;
            boolean first = sb.length() == 0;
            boolean neg = k.signum() < 0;
            Frac a = k.abs();
            if (first) {
                if (neg) sb.append("−");
            } else {
                sb.append(neg ? " − " : " + ");
            }
            if (i == 0) {
                sb.append(a.toString());
            } else {
                if (a.isInt() && a.isOne()) {
                    // коэффициент 1 не пишем
                } else if (a.isInt()) {
                    sb.append(a.toString());
                } else {
                    sb.append("(").append(a.toString()).append(")");
                }
                sb.append(power(x, i));
            }
        }
        return sb.toString();
    }

    // ------------------------------------------------------- линейные многобуквенные

    /** Линейная форма от нескольких букв: сумма коэффициент·буква + свободный член. */
    public static final class Lin {
        public final Map<String, Frac> co = new LinkedHashMap<>();
        public Frac k = Frac.ZERO;

        public boolean isConst() {
            for (Frac f : co.values()) if (!f.isZero()) return false;
            return true;
        }

        Lin scaled(Frac s) {
            Lin r = new Lin();
            for (Map.Entry<String, Frac> e : co.entrySet()) r.co.put(e.getKey(), e.getValue().mul(s));
            r.k = k.mul(s);
            return r;
        }

        Lin plus(Lin o) {
            Lin r = new Lin();
            r.co.putAll(co);
            for (Map.Entry<String, Frac> e : o.co.entrySet()) {
                Frac cur = r.co.get(e.getKey());
                r.co.put(e.getKey(), cur == null ? e.getValue() : cur.add(e.getValue()));
            }
            r.k = k.add(o.k);
            return r;
        }

        public Frac coef(String v) {
            Frac f = co.get(v);
            return f == null ? Frac.ZERO : f;
        }

        public static Lin from(Node n) {
            switch (n.t) {
                case Node.NUM: {
                    Lin l = new Lin();
                    l.k = n.v;
                    return l;
                }
                case Node.VAR: {
                    Lin l = new Lin();
                    l.co.put(n.s, Frac.ONE);
                    return l;
                }
                case Node.NEG: {
                    Lin a = from(n.a);
                    return a == null ? null : a.scaled(Frac.of(-1));
                }
                case Node.ADD: case Node.SUB: {
                    Lin a = from(n.a), b = from(n.b);
                    if (a == null || b == null) return null;
                    return n.t == Node.ADD ? a.plus(b) : a.plus(b.scaled(Frac.of(-1)));
                }
                case Node.MUL: {
                    Lin a = from(n.a), b = from(n.b);
                    if (a == null || b == null) return null;
                    if (a.isConst()) return b.scaled(a.k);
                    if (b.isConst()) return a.scaled(b.k);
                    return null;
                }
                case Node.DIV: {
                    Lin a = from(n.a), b = from(n.b);
                    if (a == null || b == null || !b.isConst() || b.k.isZero()) return null;
                    return a.scaled(Frac.ONE.div(b.k));
                }
                default: {
                    if (!Node.vars(n).isEmpty()) return null;
                    try {
                        Node.V v = Node.eval(n, null);
                        if (!v.exact()) return null;
                        Lin l = new Lin();
                        l.k = v.f;
                        return l;
                    } catch (RuntimeException e) {
                        return null;
                    }
                }
            }
        }
    }
}
