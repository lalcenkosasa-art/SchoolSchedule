package com.sasha.schedule;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.math.RoundingMode;

/** Точная дробь на больших целых числах: решатель считает без потери точности. */
public final class Frac implements Comparable<Frac> {
    public static final Frac ZERO = new Frac(BigInteger.ZERO, BigInteger.ONE);
    public static final Frac ONE = new Frac(BigInteger.ONE, BigInteger.ONE);

    public final BigInteger n;
    public final BigInteger d;

    public Frac(BigInteger num, BigInteger den) {
        if (den.signum() == 0) throw new ArithmeticException("деление на ноль");
        if (den.signum() < 0) {
            num = num.negate();
            den = den.negate();
        }
        BigInteger g = num.gcd(den);
        if (g.signum() != 0 && !g.equals(BigInteger.ONE)) {
            num = num.divide(g);
            den = den.divide(g);
        }
        this.n = num;
        this.d = den;
    }

    public static Frac of(long v) {
        return new Frac(BigInteger.valueOf(v), BigInteger.ONE);
    }

    public static Frac of(long a, long b) {
        return new Frac(BigInteger.valueOf(a), BigInteger.valueOf(b));
    }

    public static Frac of(BigInteger v) {
        return new Frac(v, BigInteger.ONE);
    }

    /** Разбирает «12», «12.5», «12,5». */
    public static Frac parse(String s) {
        s = s.trim().replace(',', '.');
        int dot = s.indexOf('.');
        if (dot < 0) return new Frac(new BigInteger(s), BigInteger.ONE);
        String frac = s.substring(dot + 1);
        String all = s.substring(0, dot) + frac;
        if (all.isEmpty() || all.equals("-")) all = "0";
        return new Frac(new BigInteger(all), BigInteger.TEN.pow(frac.length()));
    }

    public Frac add(Frac o) {
        return new Frac(n.multiply(o.d).add(o.n.multiply(d)), d.multiply(o.d));
    }

    public Frac sub(Frac o) {
        return new Frac(n.multiply(o.d).subtract(o.n.multiply(d)), d.multiply(o.d));
    }

    public Frac mul(Frac o) {
        return new Frac(n.multiply(o.n), d.multiply(o.d));
    }

    public Frac div(Frac o) {
        if (o.n.signum() == 0) throw new ArithmeticException("деление на ноль");
        return new Frac(n.multiply(o.d), d.multiply(o.n));
    }

    public Frac neg() {
        return new Frac(n.negate(), d);
    }

    public Frac abs() {
        return n.signum() < 0 ? neg() : this;
    }

    public Frac pow(int e) {
        if (e == 0) return ONE;
        if (e < 0) return ONE.div(pow(-e));
        return new Frac(n.pow(e), d.pow(e));
    }

    public int signum() {
        return n.signum();
    }

    public boolean isZero() {
        return n.signum() == 0;
    }

    public boolean isInt() {
        return d.equals(BigInteger.ONE);
    }

    public boolean isOne() {
        return n.equals(BigInteger.ONE) && d.equals(BigInteger.ONE);
    }

    public boolean isMinusOne() {
        return n.equals(BigInteger.ONE.negate()) && d.equals(BigInteger.ONE);
    }

    @Override
    public int compareTo(Frac o) {
        return n.multiply(o.d).compareTo(o.n.multiply(d));
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Frac && compareTo((Frac) o) == 0;
    }

    @Override
    public int hashCode() {
        return n.hashCode() * 31 + d.hashCode();
    }

    public double toDouble() {
        return new BigDecimal(n).divide(new BigDecimal(d), MathContext.DECIMAL64).doubleValue();
    }

    /** Целое значение, если оно помещается в int, иначе null. */
    public Integer toIntOrNull() {
        if (!isInt() || n.bitLength() > 30) return null;
        return n.intValue();
    }

    /** Конечная ли десятичная запись (в знаменателе только 2 и 5). */
    public boolean terminates() {
        BigInteger x = d;
        BigInteger two = BigInteger.valueOf(2);
        BigInteger five = BigInteger.valueOf(5);
        while (x.mod(two).signum() == 0) x = x.divide(two);
        while (x.mod(five).signum() == 0) x = x.divide(five);
        return x.equals(BigInteger.ONE);
    }

    /** Десятичная запись до 8 знаков без хвоста нулей. */
    public String decimal() {
        BigDecimal v = new BigDecimal(n).divide(new BigDecimal(d), 8, RoundingMode.HALF_UP);
        String s = v.stripTrailingZeros().toPlainString();
        return s.equals("-0") ? "0" : s;
    }

    /** «7/3» или «-2». */
    @Override
    public String toString() {
        return isInt() ? n.toString() : n + "/" + d;
    }

    /** Смешанное число: «2 1/3» (для неправильных дробей). */
    public String mixed() {
        if (isInt()) return n.toString();
        BigInteger an = n.abs();
        if (an.compareTo(d) < 0) return toString();
        BigInteger[] qr = an.divideAndRemainder(d);
        return (n.signum() < 0 ? "-" : "") + qr[0] + " " + qr[1] + "/" + d;
    }

    /** Точное значение и десятичная запись: «7/3 ≈ 2.33333333», «1/4 = 0.25». */
    public String full() {
        if (isInt()) return n.toString();
        String m = mixed();
        String base = toString();
        if (!m.equals(base)) base = base + " = " + m;
        return base + (terminates() ? " = " : " ≈ ") + decimal();
    }
}
