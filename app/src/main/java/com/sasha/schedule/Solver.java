package com.sasha.schedule;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/**
* Встроенный решатель без интернета: арифметика, уравнения и неравенства, системы, производные и интегралы,
* проценты, единицы, системы счисления, НОД/НОК, геометрия, физика и химия. Выдаёт решение по шагам.
*/
public final class Solver {
private Solver() {
}
public static Result solve(String raw) {
if (raw == null) return null;
String t = raw.replace('\r', '\n').trim();
if (t.isEmpty()) return null;
try {
return dispatch(t);
} catch (Node.EvalEx | ArithmeticException e) {
return Result.err(e.getMessage() == null ? "не получилось посчитать" : e.getMessage());
} catch (RuntimeException | StackOverflowError e) {
return null;
}
}
private static Result dispatch(String t) {
String low = t.toLowerCase(Locale.ROOT);
Result r;
if ((r = chem(t, low)) != null) return r;
if ((r = Misc.bases(low)) != null) return r;
if ((r = Misc.roman(t, low)) != null) return r;
if ((r = Misc.units(low)) != null) return r;
if ((r = Misc.percent(low)) != null) return r;
if ((r = Misc.gcdLcm(low)) != null) return r;
if ((r = Misc.primes(low)) != null) return r;
if ((r = Misc.stats(low)) != null) return r;
if ((r = Misc.geometry(low)) != null) return r;
if ((r = physics(t, low)) != null) return r;
if ((r = calculus(t, low)) != null) return r;
return algebra(t, low);
}
private static final Pattern WORDS = Misc.re(
"(?<!\\p{L})(реши(?:ть|те)?|найди(?:те)?|найти|вычисли(?:ть|те)?|посчитай(?:те)?|сколько\\s+будет|чему\\s+равн\\S*|" +
"упрости(?:ть|те)?|раскрой(?:те)?\\s+скобки|раскрыть\\s+скобки|уравнени\\S*|неравенств\\S*|пример\\S*|" +
"выражени\\S*|значени\\S*|систем\\S*|ответ|задач\\S*|раскрой(?:те)?|вычислени\\S*|разложи(?:ть|те)?|" +
"на\\s+множител\\S*|множител\\S*)(?!\\p{L})");
static String strip(String s) {
String r = WORDS.matcher(s).replaceAll(" ");
r = r.replaceAll("[\\s:;,]*[?]+\\s*$", "").trim();
r = r.replaceAll("[=\\s]+$", "").trim();
r = r.replaceAll("^[:;,\\s]+", "").trim();
return r;
}
static String sub(int i) {
String d = "₀₁₂₃₄₅₆₇₈₉";
StringBuilder sb = new StringBuilder();
for (char c : String.valueOf(i).toCharArray()) sb.append(d.charAt(c - '0'));
return sb.toString();
}
static String show(Frac f) {
return Misc.show(f);
}
static String shortV(Node.V v) {
if (v.exact()) return v.f.toString();
return "≈ " + Misc.fmt(v.d);
}
static String showV(Node.V v) {
if (v.exact()) return v.f.isInt() ? v.f.toString() : v.f.full();
return "≈ " + Misc.fmt(v.d);
}
private static Result chem(String t, String low) {
Matcher m = Misc.re("^\\s*(?:M|М)(?:r|р)?\\s*\\((.+)\\)\\s*=?\\s*\\??\\s*$").matcher(t);
String formula = null;
if (m.find()) formula = m.group(1).trim();
if (formula == null) {
m = Misc.re("(?:молярн\\S*\\s+масс\\S*|масс\\S*\\s+молекул\\S*|относительн\\S*\\s+молекулярн\\S*\\s+масс\\S*|массов\\S*\\s+дол\\S*)\\s+(?:вещества\\s+|в\\s+)?([A-Z][A-Za-z0-9()·.\\[\\]]*)").matcher(t);
if (m.find()) formula = m.group(1).replaceAll("[?.,]+$", "");
}
if (formula != null) {
try {
Map<String, Integer> comp = Chem.parse(formula);
Result r = new Result("chem");
double total = Chem.schoolMass(comp);
StringBuilder sum = new StringBuilder();
for (Map.Entry<String, Integer> e : comp.entrySet()) {
double a = Chem.schoolMass(e.getKey());
r.step(e.getKey() + ": " + e.getValue() + " × " + Misc.fmt(a) + " = " + Misc.fmt(a * e.getValue()));
sum.append(sum.length() > 0 ? " + " : "").append(Misc.fmt(a * e.getValue()));
}
r.step("M = " + sum + " = " + Misc.fmt(total) + " г/моль");
if (low.contains("дол")) {
for (Map.Entry<String, Integer> e : comp.entrySet()) {
double w = Chem.schoolMass(e.getKey()) * e.getValue() / total * 100;
r.step("ω(" + e.getKey() + ") = " + Misc.fmt(Chem.schoolMass(e.getKey()) * e.getValue()) + " ÷ " +
Misc.fmt(total) + " × 100% ≈ " + Misc.fmt(Math.rint(w * 100) / 100) + " %");
}
}
return r.ans("M(" + Chem.pretty(formula) + ") = " + Misc.fmt(total) + " г/моль" +
" (точнее " + Misc.fmt(Math.rint(Chem.mass(comp) * 100) / 100) + ")");
} catch (IllegalArgumentException e) {
return null;
}
}
Result ionRes = Ions.solve(t, low);
if (ionRes != null) return ionRes;
if (t.contains("=") || t.contains("→") || t.contains("->")) {
String eq = t.replaceAll("(?iu)(?<!\\p{L})(уравняй\\S*|уравнять|расставь\\S*\\s+коэффициент\\S*|реакци\\S*)(?!\\p{L})", " ").trim();
eq = eq.replaceAll("^[:\\s]+", "");
if (low.contains("уравня") || Chem.looksLikeReaction(eq)) {
try {
String res = Chem.balance(eq);
Result r = new Result("chem");
r.step("Подбираем коэффициенты так, чтобы число атомов каждого элемента слева и справа совпадало");
return r.ans(res);
} catch (IllegalArgumentException e) {
if (low.contains("уравня")) return Result.err(e.getMessage());
return null;
}
}
}
return null;
}
private static final String[][] FORMULAS = {
{"v=s/t", "скорость, путь, время"},
{"F=m*a", "второй закон Ньютона"},
{"p=m*v", "импульс тела"},
{"E=m*v^2/2", "кинетическая энергия"},
{"E=m*g*h", "потенциальная энергия (g = 9,8 м/с², если не задано)"},
{"A=F*s", "механическая работа"},
{"N=A/t", "мощность"},
{"p=F/S", "давление"},
{"ρ=m/V", "плотность"},
{"F=ρ*g*V", "сила Архимеда (g = 9,8 м/с², если не задано)"},
{"I=U/R", "закон Ома"},
{"P=U*I", "электрическая мощность"},
{"Q=I^2*R*t", "закон Джоуля — Ленца"},
{"v=u+a*t", "скорость при равноускоренном движении (u — начальная скорость)"},
{"s=u*t+a*t^2/2", "путь при равноускоренном движении (u — начальная скорость)"},
{"h=g*t^2/2", "свободное падение (g = 9,8 м/с², если не задано)"},
{"F=k*x", "закон Гука"},
{"T=1/f", "период и частота"},
{"Q=c*m*d", "нагревание (d — изменение температуры)"},
{"a=v^2/r", "центростремительное ускорение"},
{"q=I*t", "электрический заряд"},
{"v=λ*f", "скорость волны"}
};
private static final String ASSIGN = "([A-Za-zρλ])\\s*=\\s*(-?\\d+(?:[.,]\\d+)?)";
private static Result physics(String t, String low) {
Matcher tm = Misc.re("(?:найти|найди|найдите|вычисли\\S*|чему\\s+равн\\S*|определи\\S*)\\s+([A-Za-zρλ])(?![\\p{L}\\d])").matcher(t);
String target = null;
if (tm.find()) target = tm.group(1);
if (target == null) {
Matcher h = Misc.re("^\\s*([A-Za-zρλ])\\s+(?:если|при|где)\\b").matcher(t);
if (h.find()) target = h.group(1);
}
if (target == null) return null;
Map<String, Frac> given = new LinkedHashMap<>();
Matcher am = Pattern.compile(ASSIGN).matcher(t);
while (am.find()) given.put(am.group(1), Frac.parse(am.group(2)));
if (given.isEmpty() || given.containsKey(target)) return null;
String head = t.split("(?iu)(?<!\\p{L})(если|при|где|дано)(?!\\p{L})")[0];
String hs = strip(head);
if (!hs.matches("^[A-Za-zρλ]?$") && hs.length() > 0 && Pattern.compile("[=+\\-*/^]").matcher(hs).find()) return null;
for (String[] f : FORMULAS) {
String[] sides = f[0].split("=");
Node lhs = Node.parse(sides[0]), rhs = Node.parse(sides[1]);
Set<String> vs = new LinkedHashSet<>(Node.vars(lhs));
vs.addAll(Node.vars(rhs));
if (!vs.contains(target)) continue;
boolean ok = true;
Map<String, Frac> env = new LinkedHashMap<>(given);
boolean usedG = false;
for (String v : vs) {
if (v.equals(target)) continue;
if (!env.containsKey(v)) {
if (v.equals("g")) {
env.put("g", Frac.parse("9.8"));
usedG = true;
} else {
ok = false;
break;
}
}
}
if (!ok) continue;
Result r = new Result("physics");
r.step("Формула: " + Node.str(lhs) + " = " + Node.str(rhs) + " — " + f[1]);
Node l = lhs, rr = rhs, dl = lhs, dr = rhs;
for (Map.Entry<String, Frac> e : env.entrySet()) {
if (e.getKey().equals(target)) continue;
l = Node.subst(l, e.getKey(), Node.num(e.getValue()));
rr = Node.subst(rr, e.getKey(), Node.num(e.getValue()));
Node shown = Node.var(Misc.plain(e.getValue()));
dl = Node.subst(dl, e.getKey(), shown);
dr = Node.subst(dr, e.getKey(), shown);
}
r.step("Подставляем числа: " + Node.str(dl) + " = " + Node.str(dr));
String note = usedG ? " (g = 9,8)" : "";
if (lhs.t == Node.VAR && lhs.s.equals(target)) {
Node.V v = Node.eval(rr, null);
return r.ans(target + " = " + (v.exact() ? show(v.f) : Misc.fmt(v.d)) + note);
}
Rat q = Rat.from(Node.bin(Node.SUB, l, rr), target);
if (q == null || q.n.deg() < 1) return null;
List<Root> roots = polyRoots(q.n, target, r);
List<Root> keep = new ArrayList<>();
for (Root x : roots) {
boolean bad = x.exact != null ? q.d.eval(x.exact).isZero() : Math.abs(q.d.evalD(x.val)) < 1e-9;
if (!bad) keep.add(x);
}
if (keep.isEmpty()) return Result.err("при таких числах решения нет");
Root best = keep.get(0);
for (Root x : keep) if (x.val > 0) {
best = x;
break;
}
String shown = best.exact != null ? show(best.exact) : best.txt;
return r.ans(target + " = " + shown + note);
}
return null;
}
private static Frac constFrac(Node n) {
Node.V v = Node.eval(n, null);
if (!v.exact()) throw new Node.EvalEx("нужны точные числа");
return v.f;
}
private static String pickVar(Set<String> vs, String pref) {
if (pref != null && vs.contains(pref)) return pref;
if (vs.contains("x")) return "x";
if (vs.contains("y")) return "y";
if (vs.contains("t")) return "t";
return vs.iterator().next();
}
private static Node parseSub(String text, Map<String, Frac> given) {
Node n = Node.parse(text);
for (Map.Entry<String, Frac> e : given.entrySet()) n = Node.subst(n, e.getKey(), Node.num(e.getValue()));
return n;
}
static final class Rat {
final Poly n, d;
Rat(Poly n, Poly d) {
this.n = n;
this.d = d;
}
static Rat from(Node f, String x) {
switch (f.t) {
case Node.NEG: {
Rat a = from(f.a, x);
return a == null ? null : new Rat(a.n.scale(Frac.of(-1)), a.d);
}
case Node.ADD: case Node.SUB: {
Rat a = from(f.a, x), b = from(f.b, x);
if (a == null || b == null) return null;
Poly bn = f.t == Node.ADD ? b.n : b.n.scale(Frac.of(-1));
Poly g = gcd(a.d, b.d);
Poly ad = divRem(a.d, g)[0], bd = divRem(b.d, g)[0];
return new Rat(a.n.mul(bd).add(bn.mul(ad)), a.d.mul(bd));
}
case Node.MUL: {
Rat a = from(f.a, x), b = from(f.b, x);
if (a == null || b == null) return null;
return new Rat(a.n.mul(b.n), a.d.mul(b.d));
}
case Node.DIV: {
Rat a = from(f.a, x), b = from(f.b, x);
if (a == null || b == null || b.n.isZero()) return null;
return new Rat(a.n.mul(b.d), a.d.mul(b.n));
}
case Node.POW: {
if (f.b.t == Node.NUM && f.b.v.isInt()) {
Integer e = f.b.v.toIntOrNull();
Rat a = from(f.a, x);
if (e == null || a == null || Math.abs(e) > 40) return null;
if (e >= 0) return new Rat(a.n.pow(e), a.d.pow(e));
if (a.n.isZero()) return null;
return new Rat(a.d.pow(-e), a.n.pow(-e));
}
Poly p = Poly.from(f, x);
return p == null ? null : new Rat(p, Poly.constant(Frac.ONE));
}
default: {
Poly p = Poly.from(f, x);
return p == null ? null : new Rat(p, Poly.constant(Frac.ONE));
}
}
}
Rat reduce() {
if (n.isZero()) return new Rat(n, Poly.constant(Frac.ONE));
Poly g = gcd(n, d);
Poly nn = n, dd = d;
if (g.deg() >= 1) {
nn = divRem(n, g)[0];
dd = divRem(d, g)[0];
}
Frac k = dd.lead();
if (dd.deg() == 0 || k.signum() < 0) {
nn = nn.scale(Frac.ONE.div(k));
dd = dd.scale(Frac.ONE.div(k));
}
return new Rat(nn, dd);
}
}
static Poly[] divRem(Poly a, Poly b) {
if (b.isZero()) throw new ArithmeticException("деление на нулевой многочлен");
Poly q = new Poly();
Poly r = a;
while (!r.isZero() && r.deg() >= b.deg()) {
Frac k = r.lead().div(b.lead());
int sh = r.deg() - b.deg();
Frac[] mono = new Frac[sh + 1];
for (int i = 0; i < mono.length; i++) mono[i] = Frac.ZERO;
mono[sh] = k;
Poly m = new Poly(mono);
q = q.add(m);
r = r.sub(m.mul(b));
}
return new Poly[]{q, r};
}
static Poly gcd(Poly a, Poly b) {
while (!b.isZero()) {
Poly r = divRem(a, b)[1];
a = b;
b = r;
}
return a.isZero() ? a : a.scale(Frac.ONE.div(a.lead()));
}
static final class Root {
final Frac exact;
final double val;
final String txt;
Root(Frac f) {
exact = f;
val = f.toDouble();
txt = f.toString();
}
Root(String txt, double val) {
this.exact = null;
this.val = val;
this.txt = txt;
}
}
private static Poly integerize(Poly p) {
BigInteger l = BigInteger.ONE;
for (Frac f : p.c) l = l.multiply(f.d).divide(l.gcd(f.d));
Poly q = p.scale(Frac.of(l));
BigInteger g = BigInteger.ZERO;
for (Frac f : q.c) g = g.gcd(f.n);
if (g.signum() != 0 && !g.equals(BigInteger.ONE)) q = q.scale(new Frac(BigInteger.ONE, g));
if (q.lead().signum() < 0) q = q.scale(Frac.of(-1));
return q;
}
private static BigInteger[] sqrtParts(BigInteger n) {
BigInteger k = BigInteger.ONE, m = n;
if (n.bitLength() < 62) {
long v = n.longValue(), kk = 1;
for (long p = 2; p * p <= v; p++) {
while (v % (p * p) == 0) {
v /= p * p;
kk *= p;
}
}
k = BigInteger.valueOf(kk);
m = BigInteger.valueOf(v);
}
return new BigInteger[]{k, m};
}
private static String radicalText(BigInteger a, BigInteger b, BigInteger absD, boolean plus, boolean imaginary) {
BigInteger[] km = sqrtParts(absD);
BigInteger two_a = a.multiply(BigInteger.valueOf(2));
BigInteger g = b.abs().gcd(km[0]).gcd(two_a.abs());
if (g.signum() == 0) g = BigInteger.ONE;
BigInteger b1 = b.negate().divide(g), k1 = km[0].divide(g), den = two_a.divide(g);
String rad = (k1.equals(BigInteger.ONE) ? "" : k1.toString()) + "√" + km[1] + (imaginary ? "·i" : "");
String sign = plus ? " + " : " − ";
String num;
if (b1.signum() == 0) num = plus ? rad : "−" + rad;
else num = b1 + sign + rad;
if (den.equals(BigInteger.ONE)) return num;
if (b1.signum() == 0) return num + "/" + den;
return "(" + num + ")/" + den;
}
private static String numStr(BigInteger v) {
return v.signum() < 0 ? "(" + v + ")" : v.toString();
}
static List<Root> polyRoots(Poly p0, String x, Result r) {
List<Root> out = new ArrayList<>();
Poly p = integerize(p0);
int deg = p.deg();
if (deg < 1) return out;
if (deg == 1) {
Frac root = p.c[0].neg().div(p.c[1]);
Poly q0 = p0.deg() == 1 ? p0 : p;
if (q0.c[1].isOne()) {
r.step("Линейное уравнение " + q0.str(x) + " = 0, значит " + x + " = " + show(q0.c[0].neg()));
} else {
r.step("Линейное уравнение " + q0.str(x) + " = 0: переносим число и делим на коэффициент при " + x + ": " +
x + " = " + Misc.plain(q0.c[0].neg()) + " ÷ " + Misc.plain(q0.c[1]) + " = " + show(root));
}
out.add(new Root(root));
return out;
}
if (deg == 2) {
quadratic(p, x, r, out);
} else {
Poly.Factored f = p.factor();
if (!f.roots.isEmpty()) {
StringBuilder sb = new StringBuilder();
for (Frac q : f.roots) sb.append(sb.length() > 0 ? "; " : "").append(x).append(" = ").append(q);
r.step("Ищем рациональные корни (подбор среди дробей «делитель свободного члена / делитель старшего коэффициента»): " + sb);
String fs = factorText(p, x);
if (fs != null) r.step("Раскладываем на множители: " + fs + " = 0");
} else {
r.step("Рациональных корней нет, находим корни приближённо");
}
Set<Frac> seen = new LinkedHashSet<>(f.roots);
for (Frac q : seen) out.add(new Root(q));
if (f.rest.deg() == 2) {
r.step("Остаток " + integerize(f.rest).str(x) + " = 0 решаем через дискриминант");
quadratic(integerize(f.rest), x, r, out);
} else if (f.rest.deg() >= 1) {
for (double v : f.rest.realRoots()) {
double rv = Math.rint(v * 1e6) / 1e6;
out.add(new Root("≈ " + Misc.fmt(rv), rv));
}
}
}
Collections.sort(out, (u, v) -> Double.compare(u.val, v.val));
return out;
}
private static void quadratic(Poly p, String x, Result r, List<Root> out) {
BigInteger a = p.c[2].n, b = p.c[1].n, c = p.c[0].n;
r.step("Квадратное уравнение " + p.str(x) + " = 0: a = " + a + ", b = " + b + ", c = " + c);
BigInteger D = b.multiply(b).subtract(BigInteger.valueOf(4).multiply(a).multiply(c));
r.step("D = b² − 4ac = " + numStr(b) + "² − 4·" + numStr(a) + "·" + numStr(c) + " = " + D);
BigInteger two_a = a.multiply(BigInteger.valueOf(2));
if (D.signum() < 0) {
r.step("D < 0, значит действительных корней нет");
r.step("(Комплексные корни: " + x + " = " + radicalText(a, b, D.negate(), true, true) + " и " +
radicalText(a, b, D.negate(), false, true) + ")");
return;
}
if (D.signum() == 0) {
Frac root = new Frac(b.negate(), two_a);
r.step("D = 0, корень один: " + x + " = −b/(2a) = " + show(root));
out.add(new Root(root));
return;
}
BigInteger k = Node.iroot(D, 2);
if (k != null) {
Frac x1 = new Frac(b.negate().subtract(k), two_a), x2 = new Frac(b.negate().add(k), two_a);
r.step("√D = " + k + ", " + x + "₁,₂ = (−b ± √D)/(2a) = (" + b.negate() + " ± " + k + ")/" + two_a);
r.step(x + "₁ = " + show(x1) + ", " + x + "₂ = " + show(x2));
out.add(new Root(x1));
out.add(new Root(x2));
return;
}
double sq = Math.sqrt(D.doubleValue());
r.step("D > 0, но не квадрат целого числа, поэтому корни с радикалом: " + x + "₁,₂ = (−b ± √D)/(2a) = (" +
b.negate() + " ± √" + D + ")/" + two_a);
double v1 = (-b.doubleValue() - sq) / two_a.doubleValue(), v2 = (-b.doubleValue() + sq) / two_a.doubleValue();
String t1 = radicalText(a, b, D, false, false) + " ≈ " + Misc.fmt(Math.rint(v1 * 1e6) / 1e6);
String t2 = radicalText(a, b, D, true, false) + " ≈ " + Misc.fmt(Math.rint(v2 * 1e6) / 1e6);
out.add(new Root(t1, v1));
out.add(new Root(t2, v2));
}
static String factorText(Poly p, String x) {
Poly.Factored f = p.factor();
Map<Frac, Integer> cnt = new LinkedHashMap<>();
for (Frac q : f.roots) cnt.merge(q, 1, Integer::sum);
Frac lead = f.lead;
List<String> parts = new ArrayList<>();
for (Map.Entry<Frac, Integer> e : cnt.entrySet()) {
Frac q = e.getKey();
String base;
if (q.isZero()) {
base = x;
} else if (q.isInt()) {
base = "(" + x + (q.signum() > 0 ? " − " : " + ") + q.abs() + ")";
} else {
BigInteger den = q.d;
String coef = den.equals(BigInteger.ONE) ? "" : den.toString();
base = "(" + coef + x + (q.signum() > 0 ? " − " : " + ") + q.n.abs() + ")";
lead = lead.div(Frac.of(den.pow(e.getValue())));
}
parts.add(e.getValue() > 1 ? (q.isZero() ? Poly.power(x, e.getValue()) : base + Poly.power("", e.getValue())) : base);
}
if (f.rest.deg() >= 1) {
BigInteger l = BigInteger.ONE;
for (Frac c : f.rest.c) l = l.multiply(c.d).divide(l.gcd(c.d));
Poly rs = f.rest.scale(Frac.of(l));
lead = lead.div(Frac.of(l));
parts.add("(" + rs.str(x) + ")");
}
if (parts.size() == 1 && cnt.isEmpty()) return null;
if (parts.size() == 1 && cnt.size() == 1 && cnt.values().iterator().next() == 1 && f.rest.deg() < 1 && lead.isOne()) return null;
StringBuilder sb = new StringBuilder();
if (lead.isMinusOne()) sb.append("−");
else if (!lead.isOne()) sb.append(lead.isInt() ? lead.toString() : "(" + lead + ")");
for (String s : parts) sb.append(s);
return sb.toString();
}
private static String rootsAnswer(String x, List<Root> roots) {
if (roots.isEmpty()) return "действительных корней нет";
StringBuilder sb = new StringBuilder();
for (int i = 0; i < roots.size(); i++) {
Root q = roots.get(i);
if (i > 0) sb.append(roots.size() > 4 ? "; " : ", ");
sb.append(x);
if (roots.size() > 1 && roots.size() <= 9) sb.append(sub(i + 1));
sb.append(" = ").append(q.exact != null ? (q.exact.isInt() ? q.exact.toString() : q.exact.toString() + " (= " + q.exact.decimal() + ")") : q.txt);
}
return sb.toString();
}
private static final Pattern GIVEN_SPLIT = Misc.re("(?<!\\p{L})(если|при|где|дано)(?!\\p{L})");
private static Result algebra(String t, String low) {
Matcher pm = Misc.re("(?:выраз\\S*\\s+(?:переменн\\S*\\s+)?|найд\\S*\\s+|найти\\s+|реши\\S*\\s+относительно\\s+)([a-zA-Z])(?=\\s|$|,|\\.|;|\\?)").matcher(t);
String pref = pm.find() ? pm.group(1) : null;
String work = t;
Map<String, Frac> given = new LinkedHashMap<>();
String[] gs = GIVEN_SPLIT.split(work, 2);
if (gs.length == 2) {
Matcher am = Pattern.compile(ASSIGN).matcher(gs[1]);
while (am.find()) given.put(am.group(1), Frac.parse(am.group(2)));
if (!given.isEmpty()) work = gs[0];
}
WANT_FACTOR.set(low.contains("разлож") || low.contains("множител"));
work = strip(work);
work = work.replaceAll("(?iu)(выраз\\S*|найд\\S*|найти|реши\\S*)\\s+(?:переменную\\s+)?[a-zA-Z](?![\\p{L}\\d])(?!\\s*[=+\\-*/^<>(0-9])(\\s+через\\s+[a-zA-Z](?![\\p{L}\\d]))?", " ");
work = work.replaceAll("(?iu)(относительно|через)\\s+[a-zA-Z](?![\\p{L}\\d])", " ").trim();
work = unwrap(work);
if (work.isEmpty()) return null;
if (Pattern.compile("[а-яА-ЯёЁ]{2,}").matcher(work).find()) return null;
List<String> parts = splitSystem(work);
if (parts.size() >= 2) return system(parts, given);
return single(work, pref, given);
}
static String unwrap(String s) {
String r = s.trim();
while (r.length() >= 2 && "({[".indexOf(r.charAt(0)) >= 0 && ")}]".indexOf(r.charAt(r.length() - 1)) >= 0) {
int depth = 0;
boolean pair = true;
for (int i = 0; i < r.length(); i++) {
char c = r.charAt(i);
if ("({[".indexOf(c) >= 0) depth++;
else if (")}]".indexOf(c) >= 0) depth--;
if (depth == 0 && i < r.length() - 1) {
pair = false;
break;
}
}
if (!pair) break;
r = r.substring(1, r.length() - 1).trim();
}
return r;
}
private static List<String> splitSystem(String s) {
List<String> parts = new ArrayList<>();
String norm = s.replace("\n", ";");
for (String p : norm.split(";|(?<=\\S),\\s+|\\s+(?:и|and)\\s+")) {
String q = p.trim();
if (!q.isEmpty()) parts.add(q);
}
for (String p : parts) if (!p.contains("=") || p.contains("<") || p.contains(">")) return Collections.singletonList(s);
return parts;
}
private static int relationPos(String s, String[] op) {
int depth = 0;
for (int i = 0; i < s.length(); i++) {
char c = s.charAt(i);
if (c == '(') depth++;
else if (c == ')') depth--;
if (depth != 0) continue;
if (c == '<' || c == '>' || c == '≤' || c == '≥') {
if (i + 1 < s.length() && s.charAt(i + 1) == '=') {
op[0] = c + "=";
return i;
}
op[0] = String.valueOf(c);
return i;
}
if (c == '=') {
op[0] = "=";
return i;
}
}
return -1;
}
private static Result single(String work, String pref, Map<String, Frac> given) {
String[] op = new String[1];
int pos = relationPos(work, op);
if (pos < 0) return expression(work, given, pref);
int len = op[0].length() == 2 && op[0].charAt(1) == '=' && !op[0].equals("==") ? 2 : 1;
if (op[0].equals("=")) len = 1;
String l = work.substring(0, pos).trim(), r = work.substring(pos + len).trim();
if (l.isEmpty() || r.isEmpty()) return null;
if (r.contains("=") && !r.startsWith("=")) return null;
Node L = parseSub(l, given), R = parseSub(r, given);
if (op[0].equals("=")) return equation(L, R, pref);
return inequality(L, R, op[0]);
}
private static Result expression(String s, Map<String, Frac> given, String pref) {
Node f = parseSub(s, given);
Set<String> vs = Node.vars(f);
if (vs.size() == 1 && vs.contains("e") && given.isEmpty()) {
f = Node.subst(f, "e", Node.cst("e"));
vs = Node.vars(f);
}
if (vs.isEmpty()) return numeric(f);
return symbolic(f, vs, pref);
}
private static Node foldNeg(Node n) {
if (n == null) return null;
if (n.t == Node.NEG && n.a.t == Node.NUM) return Node.num(n.a.v.neg());
if (n.a == null && n.b == null) return n;
Node a = foldNeg(n.a), b = foldNeg(n.b);
if (a == n.a && b == n.b) return n;
switch (n.t) {
case Node.NEG: return Node.neg(a);
case Node.FUN: return Node.fun(n.s, a, b);
case Node.FACT: return Node.fact(a);
default: return Node.bin(n.t, a, b);
}
}
private static boolean ready(Node n) {
switch (n.t) {
case Node.ADD: case Node.SUB: case Node.MUL: case Node.DIV: case Node.POW:
return n.a.t == Node.NUM && n.b.t == Node.NUM;
case Node.FUN:
return n.a.t == Node.NUM && (n.b == null || n.b.t == Node.NUM);
case Node.FACT: case Node.NEG:
return n.a.t == Node.NUM;
default:
return false;
}
}
private static int opRank(Node n) {
switch (n.t) {
case Node.POW: case Node.FUN: case Node.FACT: return 0;
case Node.NEG: return 1;
case Node.MUL: case Node.DIV: return 2;
default: return 3;
}
}
private static void pick(Node n, int paren, Node[] best, int[] key) {
if (n == null) return;
int p1 = paren;
if (n.t == Node.NEG) {
pick(n.a, p1 + (Node.prec(n.a) < 2 ? 1 : 0), best, key);
} else if (n.t == Node.ADD) {
pick(n.a, p1, best, key);
pick(n.b, p1 + (n.b.t == Node.NEG ? 1 : 0), best, key);
} else if (n.t == Node.SUB) {
pick(n.a, p1, best, key);
pick(n.b, p1 + (Node.prec(n.b) < 2 ? 1 : 0), best, key);
} else if (n.t == Node.MUL || n.t == Node.DIV) {
pick(n.a, p1 + (Node.prec(n.a) < 2 ? 1 : 0), best, key);
pick(n.b, p1 + (Node.prec(n.b) < 3 ? 1 : 0), best, key);
} else if (n.t == Node.POW) {
pick(n.a, p1 + (Node.prec(n.a) < 5 ? 1 : 0), best, key);
pick(n.b, p1 + (Node.prec(n.b) < 6 ? 1 : 0), best, key);
} else if (n.t == Node.FUN) {
pick(n.a, p1 + 1, best, key);
pick(n.b, p1 + 1, best, key);
} else if (n.t == Node.FACT) {
pick(n.a, p1, best, key);
}
if (ready(n)) {
int rank = opRank(n);
if (best[0] == null || p1 > key[0] || (p1 == key[0] && rank < key[1])) {
best[0] = n;
key[0] = p1;
key[1] = rank;
}
}
}
private static Result numeric(Node f0) {
Node f = foldNeg(f0);
Result r = new Result("calc");
Node.V v = Node.eval(f, null);
List<String> lines = new ArrayList<>();
Node cur = f;
lines.add(Node.str(cur));
for (int i = 0; i < 14; i++) {
Node[] best = new Node[1];
int[] key = new int[]{-1, 99};
pick(cur, 0, best, key);
if (best[0] == null) break;
Node.V bv;
try {
bv = Node.eval(best[0], null);
} catch (Node.EvalEx e) {
throw e;
}
if (!bv.exact()) break;
cur = Node.replace(cur, best[0], Node.num(bv.f));
lines.add(Node.str(cur));
}
List<String> uniq = new ArrayList<>();
for (String s : lines) if (uniq.isEmpty() || !uniq.get(uniq.size() - 1).equals(s)) uniq.add(s);
if (uniq.size() > 1) {
r.step(uniq.get(0));
for (int i = 1; i < uniq.size(); i++) r.step("= " + uniq.get(i));
}
String radical = null;
if (f.t == Node.FUN && f.s.equals("sqrt") && f.a.t == Node.NUM && f.a.v.isInt() && f.a.v.signum() > 0 && !v.exact()) {
String rs = Misc.sqrtExact(f.a.v.n);
if (!rs.equals("√" + f.a.v.n)) radical = rs + " ≈ " + Misc.fmt(v.d);
}
if (f.t == Node.FUN && f.s.equals("sqrt") && !v.exact() && f.a.t != Node.NUM) {
Node.V inner = Node.eval(f.a, null);
if (inner.exact() && inner.f.isInt() && inner.f.signum() > 0) {
String rs = Misc.sqrtExact(inner.f.n);
if (!rs.equals("√" + inner.f.n)) radical = rs + " ≈ " + Misc.fmt(v.d);
}
}
if (radical != null) {
r.step("Выносим множитель из-под корня");
return r.ans(radical);
}
if (v.exact()) {
if (uniq.size() <= 1) r.step(Node.str(f) + " = " + (v.f.isInt() ? v.f.toString() : v.f.toString()));
return r.ans(v.f.isInt() ? v.f.toString() : v.f.full());
}
if (uniq.size() <= 1) r.step(Node.str(f));
return r.ans("≈ " + Misc.fmt(v.d));
}
static final class MP {
final Map<String, Frac> t = new LinkedHashMap<>(); // ключ — одночлен вида "x2y1" (буква, степень)
static MP constant(Frac f) {
MP m = new MP();
if (!f.isZero()) m.t.put("", f);
return m;
}
static MP var(String v) {
MP m = new MP();
m.t.put(v + "\u0001" + 1, Frac.ONE);
return m;
}
MP add(MP o, int sign) {
MP r = new MP();
r.t.putAll(t);
for (Map.Entry<String, Frac> e : o.t.entrySet()) {
Frac c = r.t.get(e.getKey());
Frac nv = (c == null ? Frac.ZERO : c).add(sign < 0 ? e.getValue().neg() : e.getValue());
if (nv.isZero()) r.t.remove(e.getKey());
else r.t.put(e.getKey(), nv);
}
return r;
}
static Map<String, Integer> expo(String key) {
Map<String, Integer> m = new java.util.TreeMap<>();
if (key.isEmpty()) return m;
for (String part : key.split("\u0002")) {
String[] kv = part.split("\u0001");
m.put(kv[0], Integer.parseInt(kv[1]));
}
return m;
}
static String key(Map<String, Integer> m) {
StringBuilder sb = new StringBuilder();
for (Map.Entry<String, Integer> e : m.entrySet()) {
if (e.getValue() == 0) continue;
if (sb.length() > 0) sb.append('\u0002');
sb.append(e.getKey()).append('\u0001').append(e.getValue());
}
return sb.toString();
}
MP mul(MP o) {
MP r = new MP();
for (Map.Entry<String, Frac> a : t.entrySet()) {
for (Map.Entry<String, Frac> b : o.t.entrySet()) {
Map<String, Integer> ea = expo(a.getKey()), eb = expo(b.getKey());
for (Map.Entry<String, Integer> e : eb.entrySet()) ea.merge(e.getKey(), e.getValue(), Integer::sum);
String k = key(ea);
Frac c = a.getValue().mul(b.getValue());
Frac cur = r.t.get(k);
Frac nv = cur == null ? c : cur.add(c);
if (nv.isZero()) r.t.remove(k);
else r.t.put(k, nv);
}
}
return r;
}
static MP from(Node n) {
switch (n.t) {
case Node.NUM: return constant(n.v);
case Node.VAR: return var(n.s);
case Node.NEG: {
MP a = from(n.a);
return a == null ? null : constant(Frac.ZERO).add(a, -1);
}
case Node.ADD: case Node.SUB: {
MP a = from(n.a), b = from(n.b);
return a == null || b == null ? null : a.add(b, n.t == Node.ADD ? 1 : -1);
}
case Node.MUL: {
MP a = from(n.a), b = from(n.b);
return a == null || b == null ? null : a.mul(b);
}
case Node.DIV: {
MP a = from(n.a), b = from(n.b);
if (a == null || b == null || b.t.size() != 1 || !b.t.containsKey("")) return null;
Frac inv = Frac.ONE.div(b.t.get(""));
MP r = new MP();
for (Map.Entry<String, Frac> e : a.t.entrySet()) r.t.put(e.getKey(), e.getValue().mul(inv));
return r;
}
case Node.POW: {
if (n.b.t != Node.NUM || !n.b.v.isInt()) return null;
Integer e = n.b.v.toIntOrNull();
if (e == null || e < 0 || e > 30) return null;
MP a = from(n.a);
if (a == null) return null;
MP r = constant(Frac.ONE);
for (int i = 0; i < e; i++) r = r.mul(a);
return r;
}
default: return null;
}
}
String str() {
if (t.isEmpty()) return "0";
List<String> keys = new ArrayList<>(t.keySet());
Collections.sort(keys, (a, b) -> {
Map<String, Integer> ea = expo(a), eb = expo(b);
int da = 0, db = 0;
for (int v : ea.values()) da += v;
for (int v : eb.values()) db += v;
if (da != db) return db - da;
Set<String> names = new java.util.TreeSet<>(ea.keySet());
names.addAll(eb.keySet());
for (String nm : names) {
int xa = ea.containsKey(nm) ? ea.get(nm) : 0, xb = eb.containsKey(nm) ? eb.get(nm) : 0;
if (xa != xb) return xb - xa;
}
return 0;
});
StringBuilder sb = new StringBuilder();
for (String k : keys) {
Frac c = t.get(k);
boolean neg = c.signum() < 0;
Frac a = c.abs();
if (sb.length() == 0) {
if (neg) sb.append("−");
} else {
sb.append(neg ? " − " : " + ");
}
Map<String, Integer> e = expo(k);
if (e.isEmpty()) {
sb.append(a);
} else {
if (!a.isOne()) sb.append(a.isInt() ? a.toString() : "(" + a + ")");
for (Map.Entry<String, Integer> v : e.entrySet()) sb.append(Poly.power(v.getKey(), v.getValue()));
}
}
return sb.toString();
}
}
private static final ThreadLocal<Boolean> WANT_FACTOR = new ThreadLocal<>();
private static Result symbolic(Node f, Set<String> vs, String pref) {
boolean wf = Boolean.TRUE.equals(WANT_FACTOR.get());
Result r = new Result("simplify");
r.step("Выражение: " + Node.str(f));
if (vs.size() == 1) {
String x = vs.iterator().next();
Rat q = Rat.from(f, x);
if (q != null) {
Rat red = q.reduce();
if (red.d.deg() == 0) {
Poly p = red.n.scale(Frac.ONE.div(red.d.c[0]));
if (!p.str(x).equals(Node.str(f))) r.step("Раскрываем скобки и приводим подобные слагаемые: " + p.str(x));
String ft = p.deg() >= 2 ? factorText(p, x) : null;
if (ft != null) {
r.step("Разложение на множители: " + ft);
if (wf) return r.ans(ft);
} else if (wf && p.deg() >= 2) {
return r.ans(p.str(x) + " (на множители с рациональными корнями не раскладывается)");
}
return r.ans(p.str(x));
}
String ns = red.n.str(x), ds = red.d.str(x);
String nf = red.n.deg() >= 2 ? factorText(red.n, x) : null;
String df = red.d.deg() >= 2 ? factorText(red.d, x) : null;
if (red.n.deg() == 0 || red.n.isZero()) {
return r.ans("(" + ns + ")/(" + ds + ")");
}
if (nf != null || df != null) {
r.step("Раскладываем числитель и знаменатель на множители: (" + (nf != null ? nf : ns) + ")/(" + (df != null ? df : ds) + ")");
}
boolean cancelled = q.d.deg() > red.d.deg() || q.n.deg() > red.n.deg();
if (cancelled) r.step("Сокращаем общий множитель");
String num = red.n.deg() >= 1 && red.n.c.length > 2 ? "(" + ns + ")" : ns;
String den = red.d.c.length > 2 ? "(" + ds + ")" : (red.d.deg() == 1 && red.d.c[0].isZero() ? ds : "(" + ds + ")");
return r.ans(num + "/" + den + (cancelled ? "  (при " + x + ", при которых знаменатель ≠ 0)" : ""));
}
}
MP m = MP.from(f);
if (m != null) {
r.step("Раскрываем скобки и приводим подобные слагаемые");
return r.ans(m.str());
}
Node s = Node.simp(f);
r.step("Упрощаем: " + Node.str(s));
return r.ans(Node.str(s));
}
private static Result equation(Node L, Node R, String pref) {
Set<String> vs = new LinkedHashSet<>(Node.vars(L));
vs.addAll(Node.vars(R));
Result r = new Result("equation");
if (vs.isEmpty()) {
Node.V a = Node.eval(L, null), b = Node.eval(R, null);
boolean eq = a.exact() && b.exact() ? a.f.equals(b.f) : Math.abs(a.dbl() - b.dbl()) < 1e-9;
r.step(Node.str(L) + " = " + Node.str(R));
r.step("Слева: " + showV(a) + ", справа: " + showV(b));
return r.ans(eq ? "равенство верное" : "равенство неверное");
}
if (vs.size() > 1) return multiVar(L, R, vs, pref);
String x = vs.iterator().next();
Node f = Node.bin(Node.SUB, L, R);
Rat q = Rat.from(f, x);
if (q != null) {
Rat red = q;
if (q.d.deg() == 0) red = q.reduce();
Poly N = red.n, D = red.d;
r.step("Уравнение: " + Node.str(L) + " = " + Node.str(R));
if (N.isZero()) return r.ans(D.deg() > 0 ? x + " — любое число, кроме тех, при которых знаменатель равен 0" : x + " — любое число");
if (N.deg() == 0) return r.ans("решений нет");
if (D.deg() > 0) {
Rat raw = Rat.from(f, x);
r.step("Переносим всё влево и приводим к общему знаменателю: (" + raw.n.str(x) + ") / (" + raw.d.str(x) + ") = 0");
r.step("ОДЗ: знаменатель не равен нулю: " + D.str(x) + " ≠ 0");
r.step("Дробь равна нулю, когда числитель равен нулю: " + N.str(x) + " = 0");
} else {
if (!(R.t == Node.NUM && R.v.isZero())) r.step("Переносим всё в левую часть и приводим подобные: " + N.str(x) + " = 0");
}
List<Root> roots = polyRoots(N, x, r);
if (D.deg() > 0) {
List<Root> keep = new ArrayList<>();
for (Root q2 : roots) {
boolean bad = q2.exact != null ? D.eval(q2.exact).isZero() : Math.abs(D.evalD(q2.val)) < 1e-9;
if (bad) r.step(x + " = " + q2.txt + " обращает знаменатель в 0, поэтому не подходит");
else keep.add(q2);
}
roots = keep;
}
if (roots.isEmpty()) return r.ans("действительных решений нет");
return r.ans(rootsAnswer(x, roots));
}
return numericRoots(L, R, x, r);
}
private static boolean hasFun(Node n, String... names) {
if (n == null) return false;
if (n.t == Node.FUN) for (String s : names) if (n.s.equals(s)) return true;
return hasFun(n.a, names) || hasFun(n.b, names);
}
private static double gval(Node f, String x, double v) {
try {
Map<String, Node.V> env = new java.util.HashMap<>();
env.put(x, new Node.V(v));
return Node.eval(f, env).dbl();
} catch (RuntimeException e) {
return Double.NaN;
}
}
private static Result numericRoots(Node L, Node R, String x, Result r) {
Node f = Node.bin(Node.SUB, L, R);
boolean trig = hasFun(f, "sin", "cos", "tan", "ctg", "sec");
double lo = trig ? 0 : -100, hi = trig ? 2 * Math.PI : 100;
int steps = trig ? 20000 : 40000;
double h = (hi - lo) / steps;
List<Double> roots = new ArrayList<>();
double prevX = lo, prevV = gval(f, x, lo);
if (Math.abs(prevV) < 1e-11) roots.add(lo);
for (int i = 1; i <= steps; i++) {
double cx = lo + i * h, cv = gval(f, x, cx);
if (!Double.isNaN(cv) && Math.abs(cv) < 1e-11) {
if (roots.isEmpty() || Math.abs(roots.get(roots.size() - 1) - cx) > 2 * h) roots.add(cx);
} else if (!Double.isNaN(prevV) && !Double.isNaN(cv) && prevV * cv < 0 &&
!(Math.abs(prevV) > 1e6 && Math.abs(cv) > 1e6)) {
double a = prevX, b = cx, fa = prevV;
for (int k = 0; k < 100; k++) {
double mid = (a + b) / 2, fm = gval(f, x, mid);
if (Double.isNaN(fm)) break;
if (fa * fm <= 0) b = mid;
else {
a = mid;
fa = fm;
}
}
double root = (a + b) / 2;
double fr = gval(f, x, root);
if (!Double.isNaN(fr) && Math.abs(fr) < 1e-6) {
if (roots.isEmpty() || Math.abs(roots.get(roots.size() - 1) - root) > 2 * h) roots.add(root);
}
}
prevX = cx;
prevV = cv;
}
r.step("Уравнение: " + Node.str(L) + " = " + Node.str(R));
r.step("Это не многочлен, поэтому ищем корни численно" + (trig
? " на промежутке [0; 2π] (всего решений бесконечно много, они повторяются с периодом функции)"
: " на промежутке [−100; 100]"));
if (roots.isEmpty()) return r.ans("корней на этом промежутке не нашлось");
StringBuilder sb = new StringBuilder();
int idx = 0;
for (double v : roots) {
if (idx++ >= 12) break;
if (sb.length() > 0) sb.append("; ");
sb.append(x).append(" = ").append(rootText(v, trig));
}
return r.ans(sb.toString());
}
static String rootText(double v, boolean trig) {
if (trig) {
double k = v / Math.PI;
for (int q = 1; q <= 12; q++) {
double p = k * q;
if (Math.abs(p - Math.rint(p)) < 1e-7) {
long pp = Math.round(p);
if (pp == 0) return "0";
String num = (pp == 1 ? "" : (pp == -1 ? "−" : String.valueOf(pp))) + "π";
return q == 1 ? num : num + "/" + q + "  (≈ " + Misc.fmt(Math.rint(v * 1e6) / 1e6) + ")";
}
}
} else {
for (int q = 1; q <= 100; q++) {
double p = v * q;
if (Math.abs(p - Math.rint(p)) < 1e-8) {
Frac fr = Frac.of(Math.round(p), q);
return fr.isInt() ? fr.toString() : fr + " (= " + fr.decimal() + ")";
}
}
if (Math.abs(v - Math.E) < 1e-8) return "e ≈ 2.718282";
}
return "≈ " + Misc.fmt(Math.rint(v * 1e6) / 1e6);
}
private static String linTerms(Poly.Lin l, String skip) {
StringBuilder sb = new StringBuilder();
for (Map.Entry<String, Frac> e : l.co.entrySet()) {
if (e.getKey().equals(skip) || e.getValue().isZero()) continue;
Frac c = e.getValue();
boolean neg = c.signum() < 0;
Frac a = c.abs();
if (sb.length() == 0) {
if (neg) sb.append("−");
} else {
sb.append(neg ? " − " : " + ");
}
if (!a.isOne()) sb.append(a.isInt() ? a.toString() : "(" + a + ")");
sb.append(e.getKey());
}
if (!l.k.isZero()) {
boolean neg = l.k.signum() < 0;
if (sb.length() == 0) {
if (neg) sb.append("−");
} else {
sb.append(neg ? " − " : " + ");
}
sb.append(l.k.abs());
}
return sb.length() == 0 ? "0" : sb.toString();
}
private static Result multiVar(Node L, Node R, Set<String> vs, String pref) {
Poly.Lin lin = Poly.Lin.from(Node.bin(Node.SUB, L, R));
if (lin == null) return Result.err("в уравнении несколько неизвестных и оно не линейное — такое я пока не умею");
String tgt = pref != null && vs.contains(pref) ? pref : null;
if (tgt == null) {
List<String> order = new ArrayList<>(vs);
tgt = order.contains("y") ? "y" : order.get(order.size() - 1);
}
Frac a = lin.coef(tgt);
Result r = new Result("equation");
r.step("Уравнение: " + Node.str(L) + " = " + Node.str(R));
if (a.isZero()) return r.ans("буквы «" + tgt + "» в уравнении нет после упрощения");
Poly.Lin res = new Poly.Lin();
for (Map.Entry<String, Frac> e : lin.co.entrySet()) {
if (e.getKey().equals(tgt)) continue;
res.co.put(e.getKey(), e.getValue().neg().div(a));
}
res.k = lin.k.neg().div(a);
r.step("Переносим всё, кроме «" + tgt + "», в другую часть и делим на коэффициент " + show(a));
return r.ans(tgt + " = " + linTerms(res, tgt));
}
private static Result inequality(Node L, Node R, String op) {
Set<String> vs = new LinkedHashSet<>(Node.vars(L));
vs.addAll(Node.vars(R));
if (vs.size() != 1) return Result.err("неравенства я решаю с одной неизвестной");
String x = vs.iterator().next();
Node f = Node.bin(Node.SUB, L, R);
Rat q0 = Rat.from(f, x);
if (q0 == null) return Result.err("такие неравенства (с функциями) я пока не умею — с интернетом поможет ИИ");
Rat q = q0.reduce();
boolean nonstrict = op.contains("=") || op.equals("≤") || op.equals("≥");
boolean greater = op.startsWith(">") || op.equals("≥");
Result r = new Result("inequality");
r.step("Неравенство: " + Node.str(L) + " " + op.replace("<=", "≤").replace(">=", "≥") + " " + Node.str(R));
r.step("Переносим всё влево: " + (q.d.deg() > 0 ? "(" + q.n.str(x) + ")/(" + q.d.str(x) + ")" : q.n.str(x)) +
(greater ? (nonstrict ? " ≥ 0" : " > 0") : (nonstrict ? " ≤ 0" : " < 0")));
Poly P = q.n.mul(q.d);
if (P.isZero()) return r.ans(nonstrict ? "любое число" : "решений нет");
if (q.n.deg() <= 0 && q.d.deg() <= 0) {
boolean pos = q.n.c[0].signum() * q.d.c[0].signum() > 0;
boolean ok = greater == pos;
return r.ans(ok ? "любое число" : "решений нет");
}
List<Double> pts = new ArrayList<>();
List<String> labels = new ArrayList<>();
List<Boolean> numZero = new ArrayList<>();
List<Boolean> denZero = new ArrayList<>();
collectPoints(q.n, x, pts, labels, numZero, denZero, true);
collectPoints(q.d, x, pts, labels, numZero, denZero, false);
List<Integer> idx = new ArrayList<>();
for (int i = 0; i < pts.size(); i++) idx.add(i);
Collections.sort(idx, (a, b) -> Double.compare(pts.get(a), pts.get(b)));
List<Double> sp = new ArrayList<>();
List<String> sl = new ArrayList<>();
List<Boolean> included = new ArrayList<>();
for (int i : idx) {
double v = pts.get(i);
if (!sp.isEmpty() && Math.abs(sp.get(sp.size() - 1) - v) < 1e-9) {
int last = sp.size() - 1;
if (denZero.get(i)) included.set(last, false);
continue;
}
sp.add(v);
sl.add(labels.get(i));
included.add(nonstrict && numZero.get(i) && !denZero.get(i));
}
StringBuilder crit = new StringBuilder();
for (int i = 0; i < sp.size(); i++) crit.append(crit.length() > 0 ? "; " : "").append(sl.get(i));
r.step("Особые точки (где числитель или знаменатель равен нулю): " + (sp.isEmpty() ? "их нет" : crit));
r.step("Определяем знак на каждом промежутке (метод интервалов)");
int n = sp.size();
int elems = 2 * n + 1;
boolean[] ok = new boolean[elems];
for (int e = 0; e < elems; e++) {
if (e % 2 == 1) {
ok[e] = included.get(e / 2);
} else {
int k = e / 2;
double mid = n == 0 ? 0 : k == 0 ? sp.get(0) - 1 : k == n ? sp.get(n - 1) + 1 : (sp.get(k - 1) + sp.get(k)) / 2;
double val = P.evalD(mid);
ok[e] = greater ? val > 0 : val < 0;
}
}
List<String> ranges = new ArrayList<>();
int e = 0;
while (e < elems) {
if (!ok[e]) {
e++;
continue;
}
int s = e;
while (e + 1 < elems && ok[e + 1]) e++;
int en = e;
String left, right;
if (s % 2 == 1) left = "[" + sl.get(s / 2);
else left = s == 0 ? "(−∞" : "(" + sl.get(s / 2 - 1);
if (en % 2 == 1) right = sl.get(en / 2) + "]";
else right = en == elems - 1 ? "+∞)" : sl.get(en / 2) + ")";
if (s == en && s % 2 == 1) ranges.add("{" + sl.get(s / 2) + "}");
else ranges.add(left + "; " + right);
e++;
}
if (ranges.isEmpty()) return r.ans("решений нет");
if (ranges.size() == 1 && ranges.get(0).equals("(−∞; +∞)")) return r.ans(x + " — любое число");
return r.ans(x + " ∈ " + String.join(" ∪ ", ranges));
}
private static void collectPoints(Poly p, String x, List<Double> pts, List<String> labels,
List<Boolean> numZero, List<Boolean> denZero, boolean isNum) {
if (p.deg() < 1) return;
Poly pi = integerize(p);
Poly.Factored f = pi.factor();
Set<Frac> seen = new LinkedHashSet<>(f.roots);
for (Frac q : seen) {
pts.add(q.toDouble());
labels.add(q.isInt() ? q.toString() : q.toString());
numZero.add(isNum);
denZero.add(!isNum);
}
if (f.rest.deg() == 2) {
Poly rs = integerize(f.rest);
BigInteger a = rs.c[2].n, b = rs.c[1].n, c = rs.c[0].n;
BigInteger D = b.multiply(b).subtract(BigInteger.valueOf(4).multiply(a).multiply(c));
if (D.signum() > 0) {
double sq = Math.sqrt(D.doubleValue());
double v1 = (-b.doubleValue() - sq) / (2 * a.doubleValue()), v2 = (-b.doubleValue() + sq) / (2 * a.doubleValue());
String t1 = radicalText(a, b, D, false, false), t2 = radicalText(a, b, D, true, false);
pts.add(v1);
labels.add(t1);
numZero.add(isNum);
denZero.add(!isNum);
pts.add(v2);
labels.add(t2);
numZero.add(isNum);
denZero.add(!isNum);
}
} else if (f.rest.deg() >= 1) {
for (double v : f.rest.realRoots()) {
pts.add(v);
labels.add(Misc.fmt(Math.rint(v * 1e6) / 1e6) + "≈");
numZero.add(isNum);
denZero.add(!isNum);
}
}
}
private static Result system(List<String> parts, Map<String, Frac> given) {
List<Node> eqs = new ArrayList<>();
Set<String> vs = new LinkedHashSet<>();
Result r = new Result("system");
for (String p : parts) {
int pos = p.indexOf('=');
Node l = parseSub(p.substring(0, pos), given), rr = parseSub(p.substring(pos + 1), given);
Node d = Node.bin(Node.SUB, l, rr);
eqs.add(d);
vs.addAll(Node.vars(d));
r.step("• " + Node.str(l) + " = " + Node.str(rr));
}
if (vs.isEmpty()) return Result.err("в системе нет неизвестных");
List<String> vars = new ArrayList<>(vs);
Collections.sort(vars);
List<Poly.Lin> lins = new ArrayList<>();
boolean allLinear = true;
for (Node d : eqs) {
Poly.Lin l = Poly.Lin.from(d);
if (l == null) {
allLinear = false;
break;
}
lins.add(l);
}
if (allLinear) return gauss(r, lins, vars);
if (vars.size() == 2 && eqs.size() == 2) return substitution(r, eqs, vars);
return Result.err("такую систему (с нелинейными уравнениями) я пока решаю только из двух уравнений с двумя неизвестными");
}
private static Result gauss(Result r, List<Poly.Lin> lins, List<String> vars) {
int rows = lins.size(), cols = vars.size();
Frac[][] a = new Frac[rows][cols + 1];
for (int i = 0; i < rows; i++) {
for (int j = 0; j < cols; j++) a[i][j] = lins.get(i).coef(vars.get(j));
a[i][cols] = lins.get(i).k.neg();
}
int row = 0;
int[] piv = new int[cols];
java.util.Arrays.fill(piv, -1);
for (int c = 0; c < cols && row < rows; c++) {
int p = -1;
for (int i = row; i < rows; i++) if (!a[i][c].isZero()) { p = i; break; }
if (p < 0) continue;
Frac[] tmp = a[p]; a[p] = a[row]; a[row] = tmp;
Frac pv = a[row][c];
for (int j = 0; j <= cols; j++) a[row][j] = a[row][j].div(pv);
for (int i = 0; i < rows; i++) {
if (i == row || a[i][c].isZero()) continue;
Frac fct = a[i][c];
for (int j = 0; j <= cols; j++) a[i][j] = a[i][j].sub(fct.mul(a[row][j]));
}
piv[c] = row;
row++;
}
for (int i = row; i < rows; i++) {
if (!a[i][cols].isZero()) {
r.step("Метод Гаусса (исключаем неизвестные по очереди)");
return r.ans("решений нет: уравнения противоречат друг другу");
}
}
r.step("Решаем методом Гаусса (складываем и вычитаем уравнения, исключая неизвестные)");
boolean unique = row == cols;
StringBuilder sb = new StringBuilder();
if (unique) {
for (int c = 0; c < cols; c++) {
Frac v = a[piv[c]][cols];
sb.append(sb.length() > 0 ? "; " : "").append(vars.get(c)).append(" = ").append(v.isInt() ? v.toString() : v + " (= " + v.decimal() + ")");
}
return r.ans(sb.toString());
}
List<String> free = new ArrayList<>();
for (int c = 0; c < cols; c++) if (piv[c] < 0) free.add(vars.get(c));
r.step("Уравнений меньше, чем неизвестных, свободные неизвестные: " + String.join(", ", free));
for (int c = 0; c < cols; c++) {
if (piv[c] < 0) continue;
Poly.Lin res = new Poly.Lin();
for (int j = 0; j < cols; j++) {
if (piv[j] >= 0 || a[piv[c]][j].isZero()) continue;
res.co.put(vars.get(j), a[piv[c]][j].neg());
}
res.k = a[piv[c]][cols];
sb.append(sb.length() > 0 ? "; " : "").append(vars.get(c)).append(" = ").append(linTerms(res, ""));
}
return r.ans("бесконечно много решений: " + sb);
}
private static Node linToNode(Poly.Lin l, String skip) {
Node res = Node.num(l.k);
for (Map.Entry<String, Frac> e : l.co.entrySet()) {
if (e.getKey().equals(skip) || e.getValue().isZero()) continue;
res = Node.bin(Node.ADD, res, Node.bin(Node.MUL, Node.num(e.getValue()), Node.var(e.getKey())));
}
return res;
}
private static Result substitution(Result r, List<Node> eqs, List<String> vars) {
for (int i = 0; i < 2; i++) {
Poly.Lin l = Poly.Lin.from(eqs.get(i));
if (l == null) continue;
for (String v : vars) {
Frac a = l.coef(v);
if (a.isZero()) continue;
String u = vars.get(0).equals(v) ? vars.get(1) : vars.get(0);
Poly.Lin res = new Poly.Lin();
for (Map.Entry<String, Frac> e : l.co.entrySet()) {
if (!e.getKey().equals(v)) res.co.put(e.getKey(), e.getValue().neg().div(a));
}
res.k = l.k.neg().div(a);
Node expr = linToNode(res, v);
r.step("Из уравнения " + (i + 1) + " выражаем " + v + " = " + linTerms(res, v));
Node other = Node.subst(eqs.get(1 - i), v, expr);
Rat q = Rat.from(other, u);
if (q == null) return Result.err("после подстановки получилось уравнение не из многочленов — такое я пока не умею");
Rat red = q.reduce();
r.step("Подставляем в уравнение " + (2 - i) + ": " + red.n.str(u) + " = 0");
if (red.n.isZero()) return r.ans("бесконечно много решений (уравнения совпадают)");
if (red.n.deg() == 0) return r.ans("решений нет");
List<Root> roots = polyRoots(red.n, u, r);
if (roots.isEmpty()) return r.ans("действительных решений нет");
StringBuilder sb = new StringBuilder();
for (Root rt : roots) {
String vv;
if (rt.exact != null) {
Frac val = res.k;
for (Map.Entry<String, Frac> e : res.co.entrySet()) {
if (e.getKey().equals(u)) val = val.add(e.getValue().mul(rt.exact));
}
vv = val.isInt() ? val.toString() : val.toString();
sb.append(sb.length() > 0 ? "; " : "").append("(").append(var2(vars, v, u, vv, rt.txt)).append(")");
} else {
double val = res.k.toDouble();
for (Map.Entry<String, Frac> e : res.co.entrySet()) {
if (e.getKey().equals(u)) val += e.getValue().toDouble() * rt.val;
}
sb.append(sb.length() > 0 ? "; " : "").append("(").append(var2(vars, v, u, "≈ " + Misc.fmt(Math.rint(val * 1e6) / 1e6), rt.txt)).append(")");
}
}
return r.ans(sb.toString());
}
}
return Result.err("в системе нет линейного уравнения для подстановки — такую систему я пока не умею");
}
private static String var2(List<String> vars, String v, String u, String vv, String uu) {
String first = vars.get(0), second = vars.get(1);
String a = first.equals(v) ? first + " = " + vv : first + " = " + uu;
String b = second.equals(v) ? second + " = " + vv : second + " = " + uu;
return a + ", " + b;
}
private static Result calculus(String t, String low) {
boolean der = low.contains("производн") || low.contains("дифференцир") || low.matches(".*d\\s*/\\s*d[a-z].*");
boolean integ = low.contains("интеграл") || t.contains("∫") || low.contains("первообразн");
if (!der && !integ) return null;
String body = t;
Node lo = null, hi = null;
Matcher bm = Misc.re("(?:от|from)\\s*(-?[\\dπ.,/√a-z()+\\-*^]+?)\\s*(?:до|to)\\s*(-?[\\dπ.,/√a-z()+\\-*^]+)").matcher(body);
if (integ && bm.find()) {
try {
lo = Node.subst(Node.parse(bm.group(1)), "e", Node.cst("e"));
hi = Node.subst(Node.parse(bm.group(2)), "e", Node.cst("e"));
body = body.substring(0, bm.start()) + " " + body.substring(bm.end());
} catch (RuntimeException e) {
lo = null;
hi = null;
}
}
if (integ && lo == null) {
Matcher sm = Misc.re("[\\[(]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[;,]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[\\])]").matcher(body);
if (sm.find() && low.contains("отрез") || (sm.find(0) && t.contains("∫"))) {
sm = Misc.re("[\\[(]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[;,]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[\\])]").matcher(body);
if (sm.find()) {
try {
lo = Node.subst(Node.parse(sm.group(1)), "e", Node.cst("e"));
hi = Node.subst(Node.parse(sm.group(2)), "e", Node.cst("e"));
body = body.substring(0, sm.start()) + " " + body.substring(sm.end());
} catch (RuntimeException e) {
lo = null;
hi = null;
}
}
}
}
Double pointVal = null;
String pointVar = null;
Node pointNode = null;
Matcher pt = Misc.re("(?:в\\s+точке|при)\\s+([a-z])\\s*=\\s*(-?[\\dπ.,/√a-z()+\\-*^]+)").matcher(body);
if (der && pt.find()) {
try {
pointNode = Node.parse(pt.group(2));
pointVar = pt.group(1);
body = body.substring(0, pt.start()) + " " + body.substring(pt.end());
} catch (RuntimeException e) {
pointNode = null;
}
}
body = body.replace("∫", " ");
body = Misc.re("(?<!\\p{L})(найди(?:те)?|найти|вычисли(?:ть)?|производн\\S*|интеграл\\S*|неопределённ\\S*|неопределенн\\S*|определённ\\S*|определенн\\S*|" +
"дифференцир\\S*|первообразн\\S*|функци\\S*|от|по|вторую|второго|порядка|значени\\S*)(?!\\p{L})").matcher(body).replaceAll(" ");
body = body.replaceAll("d\\s*/\\s*d[a-z]", " ");
body = body.replaceAll("(?<![A-Za-z])d([xyt])(?![A-Za-z])", " ");
body = body.replaceAll("^\\s*[fFyY]\\s*(?:\\(\\s*[a-z]\\s*\\))?\\s*=\\s*", "");
body = body.replaceAll("[\\s,;:]+$", "").replaceAll("^[\\s,;:]+", "").trim();
body = body.replaceAll("^\\((.*)\\)'$", "$1");
if (body.isEmpty()) return null;
Node f;
try {
f = Node.parse(body);
} catch (RuntimeException e) {
return null;
}
Set<String> vs = Node.vars(f);
String x = vs.isEmpty() ? "x" : (vs.contains("x") ? "x" : vs.iterator().next());
Result r = new Result(der ? "derivative" : "integral");
if (der) {
int times = low.contains("втор") ? 2 : 1;
Node cur = f;
r.step("f(" + x + ") = " + Node.str(Node.simp(f)));
for (int i = 0; i < times; i++) {
cur = Node.simp(Node.deriv(cur, x));
r.step((i == 0 ? "f′(" + x + ")" : "f″(" + x + ")") + " = " + Node.str(cur));
}
if (pointNode != null) {
Node.V pv = Node.eval(pointNode, null);
Map<String, Node.V> env = new java.util.HashMap<>();
env.put(pointVar, pv);
Node.V val = Node.eval(cur, env);
return r.ans((times == 1 ? "f′(" : "f″(") + Node.str(pointNode) + ") = " + showV(val));
}
return r.ans((times == 1 ? "f′(" : "f″(") + x + ") = " + Node.str(cur));
}
Poly p = Poly.from(f, x);
Node F = null;
String Fs;
if (p != null) {
Poly ip = p.integral();
Fs = ip.str(x);
F = polyNode(ip, x);
} else {
Node n = integ(f, x);
if (n != null) {
F = Node.simp(n);
Fs = Node.str(F);
} else {
Fs = null;
}
}
r.step("∫ " + Node.str(Node.simp(f)) + " d" + x);
if (lo == null) {
if (Fs == null) return Result.err("такой интеграл я пока не умею находить — с интернетом поможет ИИ");
r.step("Первообразная: F(" + x + ") = " + Fs);
return r.ans(Fs + " + C");
}
Node.V a = Node.eval(lo, null), b = Node.eval(hi, null);
if (F != null) {
r.step("F(" + x + ") = " + Fs);
Map<String, Node.V> ea = new java.util.HashMap<>(), eb = new java.util.HashMap<>();
ea.put(x, a);
eb.put(x, b);
Node.V Fa = Node.eval(F, ea), Fb = Node.eval(F, eb);
r.step("F(" + Node.str(hi) + ") − F(" + Node.str(lo) + ") = " + shortV(Fb) + " − " + shortV(Fa));
Node.V res = Fb.exact() && Fa.exact() ? new Node.V(Fb.f.sub(Fa.f)) : new Node.V(Fb.dbl() - Fa.dbl());
return r.ans(showV(res));
}
int n = 4000;
double da = a.dbl(), db = b.dbl(), h = (db - da) / n, s = 0;
for (int i = 0; i <= n; i++) {
double xv = da + i * h, fv = gval(f, x, xv);
if (Double.isNaN(fv)) return Result.err("функция не определена на всём отрезке");
s += fv * (i == 0 || i == n ? 1 : (i % 2 == 1 ? 4 : 2));
}
s *= h / 3;
r.step("Первообразную в элементарном виде найти не удалось, считаем численно (формула Симпсона)");
return r.ans("≈ " + Misc.fmt(Math.rint(s * 1e8) / 1e8));
}
private static Node polyNode(Poly p, String x) {
Node res = null;
for (int i = p.deg(); i >= 0; i--) {
if (p.c[i].isZero()) continue;
Node term = i == 0 ? Node.num(p.c[i])
: Node.bin(Node.MUL, Node.num(p.c[i]), i == 1 ? Node.var(x) : Node.bin(Node.POW, Node.var(x), Node.num(i)));
res = res == null ? term : Node.bin(Node.ADD, res, term);
}
return res == null ? Node.num(0) : res;
}
private static Poly linearOf(Node n, String x) {
Poly p = Poly.from(n, x);
return p != null && p.deg() == 1 ? p : null;
}
private static Node integ(Node n, String x) {
if (!Node.has(n, x)) return Node.bin(Node.MUL, n, Node.var(x));
Poly poly = Poly.from(n, x);
if (poly != null) return polyNode(poly.integral(), x);
switch (n.t) {
case Node.NEG: {
Node i = integ(n.a, x);
return i == null ? null : Node.neg(i);
}
case Node.ADD: case Node.SUB: {
Node i = integ(n.a, x), j = integ(n.b, x);
return i == null || j == null ? null : Node.bin(n.t, i, j);
}
case Node.MUL: {
if (!Node.has(n.a, x)) {
Node i = integ(n.b, x);
return i == null ? null : Node.bin(Node.MUL, n.a, i);
}
if (!Node.has(n.b, x)) {
Node i = integ(n.a, x);
return i == null ? null : Node.bin(Node.MUL, n.b, i);
}
return null;
}
case Node.DIV: {
if (!Node.has(n.b, x)) {
Node i = integ(n.a, x);
return i == null ? null : Node.bin(Node.DIV, i, n.b);
}
Poly den = linearOf(n.b, x);
if (den != null && !Node.has(n.a, x)) {
return Node.bin(Node.DIV, Node.bin(Node.MUL, n.a, Node.fun("ln", Node.fun("abs", n.b, null), null)), Node.num(den.c[1]));
}
return null;
}
case Node.POW: {
if (!Node.has(n.b, x)) {
Poly lin = linearOf(n.a, x);
if (lin == null || n.b.t != Node.NUM) return null;
Frac e = n.b.v;
if (e.equals(Frac.of(-1))) {
return Node.bin(Node.DIV, Node.fun("ln", Node.fun("abs", n.a, null), null), Node.num(lin.c[1]));
}
Frac e1 = e.add(Frac.ONE);
return Node.bin(Node.DIV, Node.bin(Node.POW, n.a, Node.num(e1)), Node.num(lin.c[1].mul(e1)));
}
if (!Node.has(n.a, x)) {
Poly lin = linearOf(n.b, x);
if (lin == null) return null;
boolean isE = n.a.t == Node.CST && n.a.s.equals("e");
if (isE) return Node.bin(Node.DIV, n, Node.num(lin.c[1]));
return Node.bin(Node.DIV, n, Node.bin(Node.MUL, Node.num(lin.c[1]), Node.fun("ln", n.a, null)));
}
return null;
}
case Node.FUN: {
Poly lin = linearOf(n.a, x);
if (lin == null) return null;
Node k = Node.num(lin.c[1]);
switch (n.s) {
case "sin": return Node.neg(Node.bin(Node.DIV, Node.fun("cos", n.a, null), k));
case "cos": return Node.bin(Node.DIV, Node.fun("sin", n.a, null), k);
case "exp": return Node.bin(Node.DIV, n, k);
case "tan": return Node.neg(Node.bin(Node.DIV, Node.fun("ln", Node.fun("abs", Node.fun("cos", n.a, null), null), null), k));
case "sqrt":
return Node.bin(Node.DIV, Node.bin(Node.MUL, Node.num(2), Node.bin(Node.POW, n.a, Node.num(Frac.of(3, 2)))),
Node.bin(Node.MUL, Node.num(3), k));
case "ln":
return Node.bin(Node.DIV, Node.bin(Node.SUB, Node.bin(Node.MUL, n.a, n), n.a), k);
default: return null;
}
}
default:
return null;
}
}
}

package com.sasha.schedule;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/**
* Встроенный решатель без интернета: арифметика, уравнения и неравенства, системы, производные и интегралы,
* проценты, единицы, системы счисления, НОД/НОК, геометрия, физика и химия. Выдаёт решение по шагам.
*/
public final class Solver {
private Solver() {
}
public static Result solve(String raw) {
if (raw == null) return null;
String t = raw.replace('\r', '\n').trim();
if (t.isEmpty()) return null;
try {
return dispatch(t);
} catch (Node.EvalEx | ArithmeticException e) {
return Result.err(e.getMessage() == null ? "не получилось посчитать" : e.getMessage());
} catch (RuntimeException | StackOverflowError e) {
return null;
}
}
private static Result dispatch(String t) {
String low = t.toLowerCase(Locale.ROOT);
Result r;
if ((r = chem(t, low)) != null) return r;
if ((r = Misc.bases(low)) != null) return r;
if ((r = Misc.roman(t, low)) != null) return r;
if ((r = Misc.units(low)) != null) return r;
if ((r = Misc.percent(low)) != null) return r;
if ((r = Misc.gcdLcm(low)) != null) return r;
if ((r = Misc.primes(low)) != null) return r;
if ((r = Misc.stats(low)) != null) return r;
if ((r = Misc.geometry(low)) != null) return r;
if ((r = physics(t, low)) != null) return r;
if ((r = calculus(t, low)) != null) return r;
return algebra(t, low);
}
private static final Pattern WORDS = Misc.re(
"(?<!\\p{L})(реши(?:ть|те)?|найди(?:те)?|найти|вычисли(?:ть|те)?|посчитай(?:те)?|сколько\\s+будет|чему\\s+равн\\S*|" +
"упрости(?:ть|те)?|раскрой(?:те)?\\s+скобки|раскрыть\\s+скобки|уравнени\\S*|неравенств\\S*|пример\\S*|" +
"выражени\\S*|значени\\S*|систем\\S*|ответ|задач\\S*|раскрой(?:те)?|вычислени\\S*|разложи(?:ть|те)?|" +
"на\\s+множител\\S*|множител\\S*)(?!\\p{L})");
static String strip(String s) {
String r = WORDS.matcher(s).replaceAll(" ");
r = r.replaceAll("[\\s:;,]*[?]+\\s*$", "").trim();
r = r.replaceAll("[=\\s]+$", "").trim();
r = r.replaceAll("^[:;,\\s]+", "").trim();
return r;
}
static String sub(int i) {
String d = "₀₁₂₃₄₅₆₇₈₉";
StringBuilder sb = new StringBuilder();
for (char c : String.valueOf(i).toCharArray()) sb.append(d.charAt(c - '0'));
return sb.toString();
}
static String show(Frac f) {
return Misc.show(f);
}
static String shortV(Node.V v) {
if (v.exact()) return v.f.toString();
return "≈ " + Misc.fmt(v.d);
}
static String showV(Node.V v) {
if (v.exact()) return v.f.isInt() ? v.f.toString() : v.f.full();
return "≈ " + Misc.fmt(v.d);
}
private static Result chem(String t, String low) {
Matcher m = Misc.re("^\\s*(?:M|М)(?:r|р)?\\s*\\((.+)\\)\\s*=?\\s*\\??\\s*$").matcher(t);
String formula = null;
if (m.find()) formula = m.group(1).trim();
if (formula == null) {
m = Misc.re("(?:молярн\\S*\\s+масс\\S*|масс\\S*\\s+молекул\\S*|относительн\\S*\\s+молекулярн\\S*\\s+масс\\S*|массов\\S*\\s+дол\\S*)\\s+(?:вещества\\s+|в\\s+)?([A-Z][A-Za-z0-9()·.\\[\\]]*)").matcher(t);
if (m.find()) formula = m.group(1).replaceAll("[?.,]+$", "");
}
if (formula != null) {
try {
Map<String, Integer> comp = Chem.parse(formula);
Result r = new Result("chem");
double total = Chem.schoolMass(comp);
StringBuilder sum = new StringBuilder();
for (Map.Entry<String, Integer> e : comp.entrySet()) {
double a = Chem.schoolMass(e.getKey());
r.step(e.getKey() + ": " + e.getValue() + " × " + Misc.fmt(a) + " = " + Misc.fmt(a * e.getValue()));
sum.append(sum.length() > 0 ? " + " : "").append(Misc.fmt(a * e.getValue()));
}
r.step("M = " + sum + " = " + Misc.fmt(total) + " г/моль");
if (low.contains("дол")) {
for (Map.Entry<String, Integer> e : comp.entrySet()) {
double w = Chem.schoolMass(e.getKey()) * e.getValue() / total * 100;
r.step("ω(" + e.getKey() + ") = " + Misc.fmt(Chem.schoolMass(e.getKey()) * e.getValue()) + " ÷ " +
Misc.fmt(total) + " × 100% ≈ " + Misc.fmt(Math.rint(w * 100) / 100) + " %");
}
}
return r.ans("M(" + Chem.pretty(formula) + ") = " + Misc.fmt(total) + " г/моль" +
" (точнее " + Misc.fmt(Math.rint(Chem.mass(comp) * 100) / 100) + ")");
} catch (IllegalArgumentException e) {
return null;
}
}
if (t.contains("=") || t.contains("→") || t.contains("->")) {
String eq = t.replaceAll("(?iu)(?<!\\p{L})(уравняй\\S*|уравнять|расставь\\S*\\s+коэффициент\\S*|реакци\\S*)(?!\\p{L})", " ").trim();
eq = eq.replaceAll("^[:\\s]+", "");
if (low.contains("уравня") || Chem.looksLikeReaction(eq)) {
try {
String res = Chem.balance(eq);
Result r = new Result("chem");
r.step("Подбираем коэффициенты так, чтобы число атомов каждого элемента слева и справа совпадало");
return r.ans(res);
} catch (IllegalArgumentException e) {
if (low.contains("уравня")) return Result.err(e.getMessage());
return null;
}
}
}
return null;
}
private static final String[][] FORMULAS = {
{"v=s/t", "скорость, путь, время"},
{"F=m*a", "второй закон Ньютона"},
{"p=m*v", "импульс тела"},
{"E=m*v^2/2", "кинетическая энергия"},
{"E=m*g*h", "потенциальная энергия (g = 9,8 м/с², если не задано)"},
{"A=F*s", "механическая работа"},
{"N=A/t", "мощность"},
{"p=F/S", "давление"},
{"ρ=m/V", "плотность"},
{"F=ρ*g*V", "сила Архимеда (g = 9,8 м/с², если не задано)"},
{"I=U/R", "закон Ома"},
{"P=U*I", "электрическая мощность"},
{"Q=I^2*R*t", "закон Джоуля — Ленца"},
{"v=u+a*t", "скорость при равноускоренном движении (u — начальная скорость)"},
{"s=u*t+a*t^2/2", "путь при равноускоренном движении (u — начальная скорость)"},
{"h=g*t^2/2", "свободное падение (g = 9,8 м/с², если не задано)"},
{"F=k*x", "закон Гука"},
{"T=1/f", "период и частота"},
{"Q=c*m*d", "нагревание (d — изменение температуры)"},
{"a=v^2/r", "центростремительное ускорение"},
{"q=I*t", "электрический заряд"},
{"v=λ*f", "скорость волны"}
};
private static final String ASSIGN = "([A-Za-zρλ])\\s*=\\s*(-?\\d+(?:[.,]\\d+)?)";
private static Result physics(String t, String low) {
Matcher tm = Misc.re("(?:найти|найди|найдите|вычисли\\S*|чему\\s+равн\\S*|определи\\S*)\\s+([A-Za-zρλ])(?![\\p{L}\\d])").matcher(t);
String target = null;
if (tm.find()) target = tm.group(1);
if (target == null) {
Matcher h = Misc.re("^\\s*([A-Za-zρλ])\\s+(?:если|при|где)\\b").matcher(t);
if (h.find()) target = h.group(1);
}
if (target == null) return null;
Map<String, Frac> given = new LinkedHashMap<>();
Matcher am = Pattern.compile(ASSIGN).matcher(t);
while (am.find()) given.put(am.group(1), Frac.parse(am.group(2)));
if (given.isEmpty() || given.containsKey(target)) return null;
String head = t.split("(?iu)(?<!\\p{L})(если|при|где|дано)(?!\\p{L})")[0];
String hs = strip(head);
if (!hs.matches("^[A-Za-zρλ]?$") && hs.length() > 0 && Pattern.compile("[=+\\-*/^]").matcher(hs).find()) return null;
for (String[] f : FORMULAS) {
String[] sides = f[0].split("=");
Node lhs = Node.parse(sides[0]), rhs = Node.parse(sides[1]);
Set<String> vs = new LinkedHashSet<>(Node.vars(lhs));
vs.addAll(Node.vars(rhs));
if (!vs.contains(target)) continue;
boolean ok = true;
Map<String, Frac> env = new LinkedHashMap<>(given);
boolean usedG = false;
for (String v : vs) {
if (v.equals(target)) continue;
if (!env.containsKey(v)) {
if (v.equals("g")) {
env.put("g", Frac.parse("9.8"));
usedG = true;
} else {
ok = false;
break;
}
}
}
if (!ok) continue;
Result r = new Result("physics");
r.step("Формула: " + Node.str(lhs) + " = " + Node.str(rhs) + " — " + f[1]);
Node l = lhs, rr = rhs, dl = lhs, dr = rhs;
for (Map.Entry<String, Frac> e : env.entrySet()) {
if (e.getKey().equals(target)) continue;
l = Node.subst(l, e.getKey(), Node.num(e.getValue()));
rr = Node.subst(rr, e.getKey(), Node.num(e.getValue()));
Node shown = Node.var(Misc.plain(e.getValue()));
dl = Node.subst(dl, e.getKey(), shown);
dr = Node.subst(dr, e.getKey(), shown);
}
r.step("Подставляем числа: " + Node.str(dl) + " = " + Node.str(dr));
String note = usedG ? " (g = 9,8)" : "";
if (lhs.t == Node.VAR && lhs.s.equals(target)) {
Node.V v = Node.eval(rr, null);
return r.ans(target + " = " + (v.exact() ? show(v.f) : Misc.fmt(v.d)) + note);
}
Rat q = Rat.from(Node.bin(Node.SUB, l, rr), target);
if (q == null || q.n.deg() < 1) return null;
List<Root> roots = polyRoots(q.n, target, r);
List<Root> keep = new ArrayList<>();
for (Root x : roots) {
boolean bad = x.exact != null ? q.d.eval(x.exact).isZero() : Math.abs(q.d.evalD(x.val)) < 1e-9;
if (!bad) keep.add(x);
}
if (keep.isEmpty()) return Result.err("при таких числах решения нет");
Root best = keep.get(0);
for (Root x : keep) if (x.val > 0) {
best = x;
break;
}
String shown = best.exact != null ? show(best.exact) : best.txt;
return r.ans(target + " = " + shown + note);
}
return null;
}
private static Frac constFrac(Node n) {
Node.V v = Node.eval(n, null);
if (!v.exact()) throw new Node.EvalEx("нужны точные числа");
return v.f;
}
private static String pickVar(Set<String> vs, String pref) {
if (pref != null && vs.contains(pref)) return pref;
if (vs.contains("x")) return "x";
if (vs.contains("y")) return "y";
if (vs.contains("t")) return "t";
return vs.iterator().next();
}
private static Node parseSub(String text, Map<String, Frac> given) {
Node n = Node.parse(text);
for (Map.Entry<String, Frac> e : given.entrySet()) n = Node.subst(n, e.getKey(), Node.num(e.getValue()));
return n;
}
static final class Rat {
final Poly n, d;
Rat(Poly n, Poly d) {
this.n = n;
this.d = d;
}
static Rat from(Node f, String x) {
switch (f.t) {
case Node.NEG: {
Rat a = from(f.a, x);
return a == null ? null : new Rat(a.n.scale(Frac.of(-1)), a.d);
}
case Node.ADD: case Node.SUB: {
Rat a = from(f.a, x), b = from(f.b, x);
if (a == null || b == null) return null;
Poly bn = f.t == Node.ADD ? b.n : b.n.scale(Frac.of(-1));
Poly g = gcd(a.d, b.d);
Poly ad = divRem(a.d, g)[0], bd = divRem(b.d, g)[0];
return new Rat(a.n.mul(bd).add(bn.mul(ad)), a.d.mul(bd));
}
case Node.MUL: {
Rat a = from(f.a, x), b = from(f.b, x);
if (a == null || b == null) return null;
return new Rat(a.n.mul(b.n), a.d.mul(b.d));
}
case Node.DIV: {
Rat a = from(f.a, x), b = from(f.b, x);
if (a == null || b == null || b.n.isZero()) return null;
return new Rat(a.n.mul(b.d), a.d.mul(b.n));
}
case Node.POW: {
if (f.b.t == Node.NUM && f.b.v.isInt()) {
Integer e = f.b.v.toIntOrNull();
Rat a = from(f.a, x);
if (e == null || a == null || Math.abs(e) > 40) return null;
if (e >= 0) return new Rat(a.n.pow(e), a.d.pow(e));
if (a.n.isZero()) return null;
return new Rat(a.d.pow(-e), a.n.pow(-e));
}
Poly p = Poly.from(f, x);
return p == null ? null : new Rat(p, Poly.constant(Frac.ONE));
}
default: {
Poly p = Poly.from(f, x);
return p == null ? null : new Rat(p, Poly.constant(Frac.ONE));
}
}
}
Rat reduce() {
if (n.isZero()) return new Rat(n, Poly.constant(Frac.ONE));
Poly g = gcd(n, d);
Poly nn = n, dd = d;
if (g.deg() >= 1) {
nn = divRem(n, g)[0];
dd = divRem(d, g)[0];
}
Frac k = dd.lead();
if (dd.deg() == 0 || k.signum() < 0) {
nn = nn.scale(Frac.ONE.div(k));
dd = dd.scale(Frac.ONE.div(k));
}
return new Rat(nn, dd);
}
}
static Poly[] divRem(Poly a, Poly b) {
if (b.isZero()) throw new ArithmeticException("деление на нулевой многочлен");
Poly q = new Poly();
Poly r = a;
while (!r.isZero() && r.deg() >= b.deg()) {
Frac k = r.lead().div(b.lead());
int sh = r.deg() - b.deg();
Frac[] mono = new Frac[sh + 1];
for (int i = 0; i < mono.length; i++) mono[i] = Frac.ZERO;
mono[sh] = k;
Poly m = new Poly(mono);
q = q.add(m);
r = r.sub(m.mul(b));
}
return new Poly[]{q, r};
}
static Poly gcd(Poly a, Poly b) {
while (!b.isZero()) {
Poly r = divRem(a, b)[1];
a = b;
b = r;
}
return a.isZero() ? a : a.scale(Frac.ONE.div(a.lead()));
}
static final class Root {
final Frac exact;
final double val;
final String txt;
Root(Frac f) {
exact = f;
val = f.toDouble();
txt = f.toString();
}
Root(String txt, double val) {
this.exact = null;
this.val = val;
this.txt = txt;
}
}
private static Poly integerize(Poly p) {
BigInteger l = BigInteger.ONE;
for (Frac f : p.c) l = l.multiply(f.d).divide(l.gcd(f.d));
Poly q = p.scale(Frac.of(l));
BigInteger g = BigInteger.ZERO;
for (Frac f : q.c) g = g.gcd(f.n);
if (g.signum() != 0 && !g.equals(BigInteger.ONE)) q = q.scale(new Frac(BigInteger.ONE, g));
if (q.lead().signum() < 0) q = q.scale(Frac.of(-1));
return q;
}
private static BigInteger[] sqrtParts(BigInteger n) {
BigInteger k = BigInteger.ONE, m = n;
if (n.bitLength() < 62) {
long v = n.longValue(), kk = 1;
for (long p = 2; p * p <= v; p++) {
while (v % (p * p) == 0) {
v /= p * p;
kk *= p;
}
}
k = BigInteger.valueOf(kk);
m = BigInteger.valueOf(v);
}
return new BigInteger[]{k, m};
}
private static String radicalText(BigInteger a, BigInteger b, BigInteger absD, boolean plus, boolean imaginary) {
BigInteger[] km = sqrtParts(absD);
BigInteger two_a = a.multiply(BigInteger.valueOf(2));
BigInteger g = b.abs().gcd(km[0]).gcd(two_a.abs());
if (g.signum() == 0) g = BigInteger.ONE;
BigInteger b1 = b.negate().divide(g), k1 = km[0].divide(g), den = two_a.divide(g);
String rad = (k1.equals(BigInteger.ONE) ? "" : k1.toString()) + "√" + km[1] + (imaginary ? "·i" : "");
String sign = plus ? " + " : " − ";
String num;
if (b1.signum() == 0) num = plus ? rad : "−" + rad;
else num = b1 + sign + rad;
if (den.equals(BigInteger.ONE)) return num;
if (b1.signum() == 0) return num + "/" + den;
return "(" + num + ")/" + den;
}
private static String numStr(BigInteger v) {
return v.signum() < 0 ? "(" + v + ")" : v.toString();
}
static List<Root> polyRoots(Poly p0, String x, Result r) {
List<Root> out = new ArrayList<>();
Poly p = integerize(p0);
int deg = p.deg();
if (deg < 1) return out;
if (deg == 1) {
Frac root = p.c[0].neg().div(p.c[1]);
Poly q0 = p0.deg() == 1 ? p0 : p;
if (q0.c[1].isOne()) {
r.step("Линейное уравнение " + q0.str(x) + " = 0, значит " + x + " = " + show(q0.c[0].neg()));
} else {
r.step("Линейное уравнение " + q0.str(x) + " = 0: переносим число и делим на коэффициент при " + x + ": " +
x + " = " + Misc.plain(q0.c[0].neg()) + " ÷ " + Misc.plain(q0.c[1]) + " = " + show(root));
}
out.add(new Root(root));
return out;
}
if (deg == 2) {
quadratic(p, x, r, out);
} else {
Poly.Factored f = p.factor();
if (!f.roots.isEmpty()) {
StringBuilder sb = new StringBuilder();
for (Frac q : f.roots) sb.append(sb.length() > 0 ? "; " : "").append(x).append(" = ").append(q);
r.step("Ищем рациональные корни (подбор среди дробей «делитель свободного члена / делитель старшего коэффициента»): " + sb);
String fs = factorText(p, x);
if (fs != null) r.step("Раскладываем на множители: " + fs + " = 0");
} else {
r.step("Рациональных корней нет, находим корни приближённо");
}
Set<Frac> seen = new LinkedHashSet<>(f.roots);
for (Frac q : seen) out.add(new Root(q));
if (f.rest.deg() == 2) {
r.step("Остаток " + integerize(f.rest).str(x) + " = 0 решаем через дискриминант");
quadratic(integerize(f.rest), x, r, out);
} else if (f.rest.deg() >= 1) {
for (double v : f.rest.realRoots()) {
double rv = Math.rint(v * 1e6) / 1e6;
out.add(new Root("≈ " + Misc.fmt(rv), rv));
}
}
}
Collections.sort(out, (u, v) -> Double.compare(u.val, v.val));
return out;
}
private static void quadratic(Poly p, String x, Result r, List<Root> out) {
BigInteger a = p.c[2].n, b = p.c[1].n, c = p.c[0].n;
r.step("Квадратное уравнение " + p.str(x) + " = 0: a = " + a + ", b = " + b + ", c = " + c);
BigInteger D = b.multiply(b).subtract(BigInteger.valueOf(4).multiply(a).multiply(c));
r.step("D = b² − 4ac = " + numStr(b) + "² − 4·" + numStr(a) + "·" + numStr(c) + " = " + D);
BigInteger two_a = a.multiply(BigInteger.valueOf(2));
if (D.signum() < 0) {
r.step("D < 0, значит действительных корней нет");
r.step("(Комплексные корни: " + x + " = " + radicalText(a, b, D.negate(), true, true) + " и " +
radicalText(a, b, D.negate(), false, true) + ")");
return;
}
if (D.signum() == 0) {
Frac root = new Frac(b.negate(), two_a);
r.step("D = 0, корень один: " + x + " = −b/(2a) = " + show(root));
out.add(new Root(root));
return;
}
BigInteger k = Node.iroot(D, 2);
if (k != null) {
Frac x1 = new Frac(b.negate().subtract(k), two_a), x2 = new Frac(b.negate().add(k), two_a);
r.step("√D = " + k + ", " + x + "₁,₂ = (−b ± √D)/(2a) = (" + b.negate() + " ± " + k + ")/" + two_a);
r.step(x + "₁ = " + show(x1) + ", " + x + "₂ = " + show(x2));
out.add(new Root(x1));
out.add(new Root(x2));
return;
}
double sq = Math.sqrt(D.doubleValue());
r.step("D > 0, но не квадрат целого числа, поэтому корни с радикалом: " + x + "₁,₂ = (−b ± √D)/(2a) = (" +
b.negate() + " ± √" + D + ")/" + two_a);
double v1 = (-b.doubleValue() - sq) / two_a.doubleValue(), v2 = (-b.doubleValue() + sq) / two_a.doubleValue();
String t1 = radicalText(a, b, D, false, false) + " ≈ " + Misc.fmt(Math.rint(v1 * 1e6) / 1e6);
String t2 = radicalText(a, b, D, true, false) + " ≈ " + Misc.fmt(Math.rint(v2 * 1e6) / 1e6);
out.add(new Root(t1, v1));
out.add(new Root(t2, v2));
}
static String factorText(Poly p, String x) {
Poly.Factored f = p.factor();
Map<Frac, Integer> cnt = new LinkedHashMap<>();
for (Frac q : f.roots) cnt.merge(q, 1, Integer::sum);
Frac lead = f.lead;
List<String> parts = new ArrayList<>();
for (Map.Entry<Frac, Integer> e : cnt.entrySet()) {
Frac q = e.getKey();
String base;
if (q.isZero()) {
base = x;
} else if (q.isInt()) {
base = "(" + x + (q.signum() > 0 ? " − " : " + ") + q.abs() + ")";
} else {
BigInteger den = q.d;
String coef = den.equals(BigInteger.ONE) ? "" : den.toString();
base = "(" + coef + x + (q.signum() > 0 ? " − " : " + ") + q.n.abs() + ")";
lead = lead.div(Frac.of(den.pow(e.getValue())));
}
parts.add(e.getValue() > 1 ? (q.isZero() ? Poly.power(x, e.getValue()) : base + Poly.power("", e.getValue())) : base);
}
if (f.rest.deg() >= 1) {
BigInteger l = BigInteger.ONE;
for (Frac c : f.rest.c) l = l.multiply(c.d).divide(l.gcd(c.d));
Poly rs = f.rest.scale(Frac.of(l));
lead = lead.div(Frac.of(l));
parts.add("(" + rs.str(x) + ")");
}
if (parts.size() == 1 && cnt.isEmpty()) return null;
if (parts.size() == 1 && cnt.size() == 1 && cnt.values().iterator().next() == 1 && f.rest.deg() < 1 && lead.isOne()) return null;
StringBuilder sb = new StringBuilder();
if (lead.isMinusOne()) sb.append("−");
else if (!lead.isOne()) sb.append(lead.isInt() ? lead.toString() : "(" + lead + ")");
for (String s : parts) sb.append(s);
return sb.toString();
}
private static String rootsAnswer(String x, List<Root> roots) {
if (roots.isEmpty()) return "действительных корней нет";
StringBuilder sb = new StringBuilder();
for (int i = 0; i < roots.size(); i++) {
Root q = roots.get(i);
if (i > 0) sb.append(roots.size() > 4 ? "; " : ", ");
sb.append(x);
if (roots.size() > 1 && roots.size() <= 9) sb.append(sub(i + 1));
sb.append(" = ").append(q.exact != null ? (q.exact.isInt() ? q.exact.toString() : q.exact.toString() + " (= " + q.exact.decimal() + ")") : q.txt);
}
return sb.toString();
}
private static final Pattern GIVEN_SPLIT = Misc.re("(?<!\\p{L})(если|при|где|дано)(?!\\p{L})");
private static Result algebra(String t, String low) {
Matcher pm = Misc.re("(?:выраз\\S*\\s+(?:переменн\\S*\\s+)?|найд\\S*\\s+|найти\\s+|реши\\S*\\s+относительно\\s+)([a-zA-Z])(?=\\s|$|,|\\.|;|\\?)").matcher(t);
String pref = pm.find() ? pm.group(1) : null;
String work = t;
Map<String, Frac> given = new LinkedHashMap<>();
String[] gs = GIVEN_SPLIT.split(work, 2);
if (gs.length == 2) {
Matcher am = Pattern.compile(ASSIGN).matcher(gs[1]);
while (am.find()) given.put(am.group(1), Frac.parse(am.group(2)));
if (!given.isEmpty()) work = gs[0];
}
WANT_FACTOR.set(low.contains("разлож") || low.contains("множител"));
work = strip(work);
work = work.replaceAll("(?iu)(выраз\\S*|найд\\S*|найти|реши\\S*)\\s+(?:переменную\\s+)?[a-zA-Z](?![\\p{L}\\d])(?!\\s*[=+\\-*/^<>(0-9])(\\s+через\\s+[a-zA-Z](?![\\p{L}\\d]))?", " ");
work = work.replaceAll("(?iu)(относительно|через)\\s+[a-zA-Z](?![\\p{L}\\d])", " ").trim();
work = unwrap(work);
if (work.isEmpty()) return null;
if (Pattern.compile("[а-яА-ЯёЁ]{2,}").matcher(work).find()) return null;
List<String> parts = splitSystem(work);
if (parts.size() >= 2) return system(parts, given);
return single(work, pref, given);
}
static String unwrap(String s) {
String r = s.trim();
while (r.length() >= 2 && "({[".indexOf(r.charAt(0)) >= 0 && ")}]".indexOf(r.charAt(r.length() - 1)) >= 0) {
int depth = 0;
boolean pair = true;
for (int i = 0; i < r.length(); i++) {
char c = r.charAt(i);
if ("({[".indexOf(c) >= 0) depth++;
else if (")}]".indexOf(c) >= 0) depth--;
if (depth == 0 && i < r.length() - 1) {
pair = false;
break;
}
}
if (!pair) break;
r = r.substring(1, r.length() - 1).trim();
}
return r;
}
private static List<String> splitSystem(String s) {
List<String> parts = new ArrayList<>();
String norm = s.replace("\n", ";");
for (String p : norm.split(";|(?<=\\S),\\s+|\\s+(?:и|and)\\s+")) {
String q = p.trim();
if (!q.isEmpty()) parts.add(q);
}
for (String p : parts) if (!p.contains("=") || p.contains("<") || p.contains(">")) return Collections.singletonList(s);
return parts;
}
private static int relationPos(String s, String[] op) {
int depth = 0;
for (int i = 0; i < s.length(); i++) {
char c = s.charAt(i);
if (c == '(') depth++;
else if (c == ')') depth--;
if (depth != 0) continue;
if (c == '<' || c == '>' || c == '≤' || c == '≥') {
if (i + 1 < s.length() && s.charAt(i + 1) == '=') {
op[0] = c + "=";
return i;
}
op[0] = String.valueOf(c);
return i;
}
if (c == '=') {
op[0] = "=";
return i;
}
}
return -1;
}
private static Result single(String work, String pref, Map<String, Frac> given) {
String[] op = new String[1];
int pos = relationPos(work, op);
if (pos < 0) return expression(work, given, pref);
int len = op[0].length() == 2 && op[0].charAt(1) == '=' && !op[0].equals("==") ? 2 : 1;
if (op[0].equals("=")) len = 1;
String l = work.substring(0, pos).trim(), r = work.substring(pos + len).trim();
if (l.isEmpty() || r.isEmpty()) return null;
if (r.contains("=") && !r.startsWith("=")) return null;
Node L = parseSub(l, given), R = parseSub(r, given);
if (op[0].equals("=")) return equation(L, R, pref);
return inequality(L, R, op[0]);
}
private static Result expression(String s, Map<String, Frac> given, String pref) {
Node f = parseSub(s, given);
Set<String> vs = Node.vars(f);
if (vs.size() == 1 && vs.contains("e") && given.isEmpty()) {
f = Node.subst(f, "e", Node.cst("e"));
vs = Node.vars(f);
}
if (vs.isEmpty()) return numeric(f);
return symbolic(f, vs, pref);
}
private static Node foldNeg(Node n) {
if (n == null) return null;
if (n.t == Node.NEG && n.a.t == Node.NUM) return Node.num(n.a.v.neg());
if (n.a == null && n.b == null) return n;
Node a = foldNeg(n.a), b = foldNeg(n.b);
if (a == n.a && b == n.b) return n;
switch (n.t) {
case Node.NEG: return Node.neg(a);
case Node.FUN: return Node.fun(n.s, a, b);
case Node.FACT: return Node.fact(a);
default: return Node.bin(n.t, a, b);
}
}
private static boolean ready(Node n) {
switch (n.t) {
case Node.ADD: case Node.SUB: case Node.MUL: case Node.DIV: case Node.POW:
return n.a.t == Node.NUM && n.b.t == Node.NUM;
case Node.FUN:
return n.a.t == Node.NUM && (n.b == null || n.b.t == Node.NUM);
case Node.FACT: case Node.NEG:
return n.a.t == Node.NUM;
default:
return false;
}
}
private static int opRank(Node n) {
switch (n.t) {
case Node.POW: case Node.FUN: case Node.FACT: return 0;
case Node.NEG: return 1;
case Node.MUL: case Node.DIV: return 2;
default: return 3;
}
}
private static void pick(Node n, int paren, Node[] best, int[] key) {
if (n == null) return;
int p1 = paren;
if (n.t == Node.NEG) {
pick(n.a, p1 + (Node.prec(n.a) < 2 ? 1 : 0), best, key);
} else if (n.t == Node.ADD) {
pick(n.a, p1, best, key);
pick(n.b, p1 + (n.b.t == Node.NEG ? 1 : 0), best, key);
} else if (n.t == Node.SUB) {
pick(n.a, p1, best, key);
pick(n.b, p1 + (Node.prec(n.b) < 2 ? 1 : 0), best, key);
} else if (n.t == Node.MUL || n.t == Node.DIV) {
pick(n.a, p1 + (Node.prec(n.a) < 2 ? 1 : 0), best, key);
pick(n.b, p1 + (Node.prec(n.b) < 3 ? 1 : 0), best, key);
} else if (n.t == Node.POW) {
pick(n.a, p1 + (Node.prec(n.a) < 5 ? 1 : 0), best, key);
pick(n.b, p1 + (Node.prec(n.b) < 6 ? 1 : 0), best, key);
} else if (n.t == Node.FUN) {
pick(n.a, p1 + 1, best, key);
pick(n.b, p1 + 1, best, key);
} else if (n.t == Node.FACT) {
pick(n.a, p1, best, key);
}
if (ready(n)) {
int rank = opRank(n);
if (best[0] == null || p1 > key[0] || (p1 == key[0] && rank < key[1])) {
best[0] = n;
key[0] = p1;
key[1] = rank;
}
}
}
private static Result numeric(Node f0) {
Node f = foldNeg(f0);
Result r = new Result("calc");
Node.V v = Node.eval(f, null);
List<String> lines = new ArrayList<>();
Node cur = f;
lines.add(Node.str(cur));
for (int i = 0; i < 14; i++) {
Node[] best = new Node[1];
int[] key = new int[]{-1, 99};
pick(cur, 0, best, key);
if (best[0] == null) break;
Node.V bv;
try {
bv = Node.eval(best[0], null);
} catch (Node.EvalEx e) {
throw e;
}
if (!bv.exact()) break;
cur = Node.replace(cur, best[0], Node.num(bv.f));
lines.add(Node.str(cur));
}
List<String> uniq = new ArrayList<>();
for (String s : lines) if (uniq.isEmpty() || !uniq.get(uniq.size() - 1).equals(s)) uniq.add(s);
if (uniq.size() > 1) {
r.step(uniq.get(0));
for (int i = 1; i < uniq.size(); i++) r.step("= " + uniq.get(i));
}
String radical = null;
if (f.t == Node.FUN && f.s.equals("sqrt") && f.a.t == Node.NUM && f.a.v.isInt() && f.a.v.signum() > 0 && !v.exact()) {
String rs = Misc.sqrtExact(f.a.v.n);
if (!rs.equals("√" + f.a.v.n)) radical = rs + " ≈ " + Misc.fmt(v.d);
}
if (f.t == Node.FUN && f.s.equals("sqrt") && !v.exact() && f.a.t != Node.NUM) {
Node.V inner = Node.eval(f.a, null);
if (inner.exact() && inner.f.isInt() && inner.f.signum() > 0) {
String rs = Misc.sqrtExact(inner.f.n);
if (!rs.equals("√" + inner.f.n)) radical = rs + " ≈ " + Misc.fmt(v.d);
}
}
if (radical != null) {
r.step("Выносим множитель из-под корня");
return r.ans(radical);
}
if (v.exact()) {
if (uniq.size() <= 1) r.step(Node.str(f) + " = " + (v.f.isInt() ? v.f.toString() : v.f.toString()));
return r.ans(v.f.isInt() ? v.f.toString() : v.f.full());
}
if (uniq.size() <= 1) r.step(Node.str(f));
return r.ans("≈ " + Misc.fmt(v.d));
}
static final class MP {
final Map<String, Frac> t = new LinkedHashMap<>(); // ключ — одночлен вида "x2y1" (буква, степень)
static MP constant(Frac f) {
MP m = new MP();
if (!f.isZero()) m.t.put("", f);
return m;
}
static MP var(String v) {
MP m = new MP();
m.t.put(v + "\u0001" + 1, Frac.ONE);
return m;
}
MP add(MP o, int sign) {
MP r = new MP();
r.t.putAll(t);
for (Map.Entry<String, Frac> e : o.t.entrySet()) {
Frac c = r.t.get(e.getKey());
Frac nv = (c == null ? Frac.ZERO : c).add(sign < 0 ? e.getValue().neg() : e.getValue());
if (nv.isZero()) r.t.remove(e.getKey());
else r.t.put(e.getKey(), nv);
}
return r;
}
static Map<String, Integer> expo(String key) {
Map<String, Integer> m = new java.util.TreeMap<>();
if (key.isEmpty()) return m;
for (String part : key.split("\u0002")) {
String[] kv = part.split("\u0001");
m.put(kv[0], Integer.parseInt(kv[1]));
}
return m;
}
static String key(Map<String, Integer> m) {
StringBuilder sb = new StringBuilder();
for (Map.Entry<String, Integer> e : m.entrySet()) {
if (e.getValue() == 0) continue;
if (sb.length() > 0) sb.append('\u0002');
sb.append(e.getKey()).append('\u0001').append(e.getValue());
}
return sb.toString();
}
MP mul(MP o) {
MP r = new MP();
for (Map.Entry<String, Frac> a : t.entrySet()) {
for (Map.Entry<String, Frac> b : o.t.entrySet()) {
Map<String, Integer> ea = expo(a.getKey()), eb = expo(b.getKey());
for (Map.Entry<String, Integer> e : eb.entrySet()) ea.merge(e.getKey(), e.getValue(), Integer::sum);
String k = key(ea);
Frac c = a.getValue().mul(b.getValue());
Frac cur = r.t.get(k);
Frac nv = cur == null ? c : cur.add(c);
if (nv.isZero()) r.t.remove(k);
else r.t.put(k, nv);
}
}
return r;
}
static MP from(Node n) {
switch (n.t) {
case Node.NUM: return constant(n.v);
case Node.VAR: return var(n.s);
case Node.NEG: {
MP a = from(n.a);
return a == null ? null : constant(Frac.ZERO).add(a, -1);
}
case Node.ADD: case Node.SUB: {
MP a = from(n.a), b = from(n.b);
return a == null || b == null ? null : a.add(b, n.t == Node.ADD ? 1 : -1);
}
case Node.MUL: {
MP a = from(n.a), b = from(n.b);
return a == null || b == null ? null : a.mul(b);
}
case Node.DIV: {
MP a = from(n.a), b = from(n.b);
if (a == null || b == null || b.t.size() != 1 || !b.t.containsKey("")) return null;
Frac inv = Frac.ONE.div(b.t.get(""));
MP r = new MP();
for (Map.Entry<String, Frac> e : a.t.entrySet()) r.t.put(e.getKey(), e.getValue().mul(inv));
return r;
}
case Node.POW: {
if (n.b.t != Node.NUM || !n.b.v.isInt()) return null;
Integer e = n.b.v.toIntOrNull();
if (e == null || e < 0 || e > 30) return null;
MP a = from(n.a);
if (a == null) return null;
MP r = constant(Frac.ONE);
for (int i = 0; i < e; i++) r = r.mul(a);
return r;
}
default: return null;
}
}
String str() {
if (t.isEmpty()) return "0";
List<String> keys = new ArrayList<>(t.keySet());
Collections.sort(keys, (a, b) -> {
Map<String, Integer> ea = expo(a), eb = expo(b);
int da = 0, db = 0;
for (int v : ea.values()) da += v;
for (int v : eb.values()) db += v;
if (da != db) return db - da;
Set<String> names = new java.util.TreeSet<>(ea.keySet());
names.addAll(eb.keySet());
for (String nm : names) {
int xa = ea.containsKey(nm) ? ea.get(nm) : 0, xb = eb.containsKey(nm) ? eb.get(nm) : 0;
if (xa != xb) return xb - xa;
}
return 0;
});
StringBuilder sb = new StringBuilder();
for (String k : keys) {
Frac c = t.get(k);
boolean neg = c.signum() < 0;
Frac a = c.abs();
if (sb.length() == 0) {
if (neg) sb.append("−");
} else {
sb.append(neg ? " − " : " + ");
}
Map<String, Integer> e = expo(k);
if (e.isEmpty()) {
sb.append(a);
} else {
if (!a.isOne()) sb.append(a.isInt() ? a.toString() : "(" + a + ")");
for (Map.Entry<String, Integer> v : e.entrySet()) sb.append(Poly.power(v.getKey(), v.getValue()));
}
}
return sb.toString();
}
}
private static final ThreadLocal<Boolean> WANT_FACTOR = new ThreadLocal<>();
private static Result symbolic(Node f, Set<String> vs, String pref) {
boolean wf = Boolean.TRUE.equals(WANT_FACTOR.get());
Result r = new Result("simplify");
r.step("Выражение: " + Node.str(f));
if (vs.size() == 1) {
String x = vs.iterator().next();
Rat q = Rat.from(f, x);
if (q != null) {
Rat red = q.reduce();
if (red.d.deg() == 0) {
Poly p = red.n.scale(Frac.ONE.div(red.d.c[0]));
if (!p.str(x).equals(Node.str(f))) r.step("Раскрываем скобки и приводим подобные слагаемые: " + p.str(x));
String ft = p.deg() >= 2 ? factorText(p, x) : null;
if (ft != null) {
r.step("Разложение на множители: " + ft);
if (wf) return r.ans(ft);
} else if (wf && p.deg() >= 2) {
return r.ans(p.str(x) + " (на множители с рациональными корнями не раскладывается)");
}
return r.ans(p.str(x));
}
String ns = red.n.str(x), ds = red.d.str(x);
String nf = red.n.deg() >= 2 ? factorText(red.n, x) : null;
String df = red.d.deg() >= 2 ? factorText(red.d, x) : null;
if (red.n.deg() == 0 || red.n.isZero()) {
return r.ans("(" + ns + ")/(" + ds + ")");
}
if (nf != null || df != null) {
r.step("Раскладываем числитель и знаменатель на множители: (" + (nf != null ? nf : ns) + ")/(" + (df != null ? df : ds) + ")");
}
boolean cancelled = q.d.deg() > red.d.deg() || q.n.deg() > red.n.deg();
if (cancelled) r.step("Сокращаем общий множитель");
String num = red.n.deg() >= 1 && red.n.c.length > 2 ? "(" + ns + ")" : ns;
String den = red.d.c.length > 2 ? "(" + ds + ")" : (red.d.deg() == 1 && red.d.c[0].isZero() ? ds : "(" + ds + ")");
return r.ans(num + "/" + den + (cancelled ? "  (при " + x + ", при которых знаменатель ≠ 0)" : ""));
}
}
MP m = MP.from(f);
if (m != null) {
r.step("Раскрываем скобки и приводим подобные слагаемые");
return r.ans(m.str());
}
Node s = Node.simp(f);
r.step("Упрощаем: " + Node.str(s));
return r.ans(Node.str(s));
}
private static Result equation(Node L, Node R, String pref) {
Set<String> vs = new LinkedHashSet<>(Node.vars(L));
vs.addAll(Node.vars(R));
Result r = new Result("equation");
if (vs.isEmpty()) {
Node.V a = Node.eval(L, null), b = Node.eval(R, null);
boolean eq = a.exact() && b.exact() ? a.f.equals(b.f) : Math.abs(a.dbl() - b.dbl()) < 1e-9;
r.step(Node.str(L) + " = " + Node.str(R));
r.step("Слева: " + showV(a) + ", справа: " + showV(b));
return r.ans(eq ? "равенство верное" : "равенство неверное");
}
if (vs.size() > 1) return multiVar(L, R, vs, pref);
String x = vs.iterator().next();
Node f = Node.bin(Node.SUB, L, R);
Rat q = Rat.from(f, x);
if (q != null) {
Rat red = q;
if (q.d.deg() == 0) red = q.reduce();
Poly N = red.n, D = red.d;
r.step("Уравнение: " + Node.str(L) + " = " + Node.str(R));
if (N.isZero()) return r.ans(D.deg() > 0 ? x + " — любое число, кроме тех, при которых знаменатель равен 0" : x + " — любое число");
if (N.deg() == 0) return r.ans("решений нет");
if (D.deg() > 0) {
Rat raw = Rat.from(f, x);
r.step("Переносим всё влево и приводим к общему знаменателю: (" + raw.n.str(x) + ") / (" + raw.d.str(x) + ") = 0");
r.step("ОДЗ: знаменатель не равен нулю: " + D.str(x) + " ≠ 0");
r.step("Дробь равна нулю, когда числитель равен нулю: " + N.str(x) + " = 0");
} else {
if (!(R.t == Node.NUM && R.v.isZero())) r.step("Переносим всё в левую часть и приводим подобные: " + N.str(x) + " = 0");
}
List<Root> roots = polyRoots(N, x, r);
if (D.deg() > 0) {
List<Root> keep = new ArrayList<>();
for (Root q2 : roots) {
boolean bad = q2.exact != null ? D.eval(q2.exact).isZero() : Math.abs(D.evalD(q2.val)) < 1e-9;
if (bad) r.step(x + " = " + q2.txt + " обращает знаменатель в 0, поэтому не подходит");
else keep.add(q2);
}
roots = keep;
}
if (roots.isEmpty()) return r.ans("действительных решений нет");
return r.ans(rootsAnswer(x, roots));
}
return numericRoots(L, R, x, r);
}
private static boolean hasFun(Node n, String... names) {
if (n == null) return false;
if (n.t == Node.FUN) for (String s : names) if (n.s.equals(s)) return true;
return hasFun(n.a, names) || hasFun(n.b, names);
}
private static double gval(Node f, String x, double v) {
try {
Map<String, Node.V> env = new java.util.HashMap<>();
env.put(x, new Node.V(v));
return Node.eval(f, env).dbl();
} catch (RuntimeException e) {
return Double.NaN;
}
}
private static Result numericRoots(Node L, Node R, String x, Result r) {
Node f = Node.bin(Node.SUB, L, R);
boolean trig = hasFun(f, "sin", "cos", "tan", "ctg", "sec");
double lo = trig ? 0 : -100, hi = trig ? 2 * Math.PI : 100;
int steps = trig ? 20000 : 40000;
double h = (hi - lo) / steps;
List<Double> roots = new ArrayList<>();
double prevX = lo, prevV = gval(f, x, lo);
if (Math.abs(prevV) < 1e-11) roots.add(lo);
for (int i = 1; i <= steps; i++) {
double cx = lo + i * h, cv = gval(f, x, cx);
if (!Double.isNaN(cv) && Math.abs(cv) < 1e-11) {
if (roots.isEmpty() || Math.abs(roots.get(roots.size() - 1) - cx) > 2 * h) roots.add(cx);
} else if (!Double.isNaN(prevV) && !Double.isNaN(cv) && prevV * cv < 0 &&
!(Math.abs(prevV) > 1e6 && Math.abs(cv) > 1e6)) {
double a = prevX, b = cx, fa = prevV;
for (int k = 0; k < 100; k++) {
double mid = (a + b) / 2, fm = gval(f, x, mid);
if (Double.isNaN(fm)) break;
if (fa * fm <= 0) b = mid;
else {
a = mid;
fa = fm;
}
}
double root = (a + b) / 2;
double fr = gval(f, x, root);
if (!Double.isNaN(fr) && Math.abs(fr) < 1e-6) {
if (roots.isEmpty() || Math.abs(roots.get(roots.size() - 1) - root) > 2 * h) roots.add(root);
}
}
prevX = cx;
prevV = cv;
}
r.step("Уравнение: " + Node.str(L) + " = " + Node.str(R));
r.step("Это не многочлен, поэтому ищем корни численно" + (trig
? " на промежутке [0; 2π] (всего решений бесконечно много, они повторяются с периодом функции)"
: " на промежутке [−100; 100]"));
if (roots.isEmpty()) return r.ans("корней на этом промежутке не нашлось");
StringBuilder sb = new StringBuilder();
int idx = 0;
for (double v : roots) {
if (idx++ >= 12) break;
if (sb.length() > 0) sb.append("; ");
sb.append(x).append(" = ").append(rootText(v, trig));
}
return r.ans(sb.toString());
}
static String rootText(double v, boolean trig) {
if (trig) {
double k = v / Math.PI;
for (int q = 1; q <= 12; q++) {
double p = k * q;
if (Math.abs(p - Math.rint(p)) < 1e-7) {
long pp = Math.round(p);
if (pp == 0) return "0";
String num = (pp == 1 ? "" : (pp == -1 ? "−" : String.valueOf(pp))) + "π";
return q == 1 ? num : num + "/" + q + "  (≈ " + Misc.fmt(Math.rint(v * 1e6) / 1e6) + ")";
}
}
} else {
for (int q = 1; q <= 100; q++) {
double p = v * q;
if (Math.abs(p - Math.rint(p)) < 1e-8) {
Frac fr = Frac.of(Math.round(p), q);
return fr.isInt() ? fr.toString() : fr + " (= " + fr.decimal() + ")";
}
}
if (Math.abs(v - Math.E) < 1e-8) return "e ≈ 2.718282";
}
return "≈ " + Misc.fmt(Math.rint(v * 1e6) / 1e6);
}
private static String linTerms(Poly.Lin l, String skip) {
StringBuilder sb = new StringBuilder();
for (Map.Entry<String, Frac> e : l.co.entrySet()) {
if (e.getKey().equals(skip) || e.getValue().isZero()) continue;
Frac c = e.getValue();
boolean neg = c.signum() < 0;
Frac a = c.abs();
if (sb.length() == 0) {
if (neg) sb.append("−");
} else {
sb.append(neg ? " − " : " + ");
}
if (!a.isOne()) sb.append(a.isInt() ? a.toString() : "(" + a + ")");
sb.append(e.getKey());
}
if (!l.k.isZero()) {
boolean neg = l.k.signum() < 0;
if (sb.length() == 0) {
if (neg) sb.append("−");
} else {
sb.append(neg ? " − " : " + ");
}
sb.append(l.k.abs());
}
return sb.length() == 0 ? "0" : sb.toString();
}
private static Result multiVar(Node L, Node R, Set<String> vs, String pref) {
Poly.Lin lin = Poly.Lin.from(Node.bin(Node.SUB, L, R));
if (lin == null) return Result.err("в уравнении несколько неизвестных и оно не линейное — такое я пока не умею");
String tgt = pref != null && vs.contains(pref) ? pref : null;
if (tgt == null) {
List<String> order = new ArrayList<>(vs);
tgt = order.contains("y") ? "y" : order.get(order.size() - 1);
}
Frac a = lin.coef(tgt);
Result r = new Result("equation");
r.step("Уравнение: " + Node.str(L) + " = " + Node.str(R));
if (a.isZero()) return r.ans("буквы «" + tgt + "» в уравнении нет после упрощения");
Poly.Lin res = new Poly.Lin();
for (Map.Entry<String, Frac> e : lin.co.entrySet()) {
if (e.getKey().equals(tgt)) continue;
res.co.put(e.getKey(), e.getValue().neg().div(a));
}
res.k = lin.k.neg().div(a);
r.step("Переносим всё, кроме «" + tgt + "», в другую часть и делим на коэффициент " + show(a));
return r.ans(tgt + " = " + linTerms(res, tgt));
}
private static Result inequality(Node L, Node R, String op) {
Set<String> vs = new LinkedHashSet<>(Node.vars(L));
vs.addAll(Node.vars(R));
if (vs.size() != 1) return Result.err("неравенства я решаю с одной неизвестной");
String x = vs.iterator().next();
Node f = Node.bin(Node.SUB, L, R);
Rat q0 = Rat.from(f, x);
if (q0 == null) return Result.err("такие неравенства (с функциями) я пока не умею — с интернетом поможет ИИ");
Rat q = q0.reduce();
boolean nonstrict = op.contains("=") || op.equals("≤") || op.equals("≥");
boolean greater = op.startsWith(">") || op.equals("≥");
Result r = new Result("inequality");
r.step("Неравенство: " + Node.str(L) + " " + op.replace("<=", "≤").replace(">=", "≥") + " " + Node.str(R));
r.step("Переносим всё влево: " + (q.d.deg() > 0 ? "(" + q.n.str(x) + ")/(" + q.d.str(x) + ")" : q.n.str(x)) +
(greater ? (nonstrict ? " ≥ 0" : " > 0") : (nonstrict ? " ≤ 0" : " < 0")));
Poly P = q.n.mul(q.d);
if (P.isZero()) return r.ans(nonstrict ? "любое число" : "решений нет");
if (q.n.deg() <= 0 && q.d.deg() <= 0) {
boolean pos = q.n.c[0].signum() * q.d.c[0].signum() > 0;
boolean ok = greater == pos;
return r.ans(ok ? "любое число" : "решений нет");
}
List<Double> pts = new ArrayList<>();
List<String> labels = new ArrayList<>();
List<Boolean> numZero = new ArrayList<>();
List<Boolean> denZero = new ArrayList<>();
collectPoints(q.n, x, pts, labels, numZero, denZero, true);
collectPoints(q.d, x, pts, labels, numZero, denZero, false);
List<Integer> idx = new ArrayList<>();
for (int i = 0; i < pts.size(); i++) idx.add(i);
Collections.sort(idx, (a, b) -> Double.compare(pts.get(a), pts.get(b)));
List<Double> sp = new ArrayList<>();
List<String> sl = new ArrayList<>();
List<Boolean> included = new ArrayList<>();
for (int i : idx) {
double v = pts.get(i);
if (!sp.isEmpty() && Math.abs(sp.get(sp.size() - 1) - v) < 1e-9) {
int last = sp.size() - 1;
if (denZero.get(i)) included.set(last, false);
continue;
}
sp.add(v);
sl.add(labels.get(i));
included.add(nonstrict && numZero.get(i) && !denZero.get(i));
}
StringBuilder crit = new StringBuilder();
for (int i = 0; i < sp.size(); i++) crit.append(crit.length() > 0 ? "; " : "").append(sl.get(i));
r.step("Особые точки (где числитель или знаменатель равен нулю): " + (sp.isEmpty() ? "их нет" : crit));
r.step("Определяем знак на каждом промежутке (метод интервалов)");
int n = sp.size();
int elems = 2 * n + 1;
boolean[] ok = new boolean[elems];
for (int e = 0; e < elems; e++) {
if (e % 2 == 1) {
ok[e] = included.get(e / 2);
} else {
int k = e / 2;
double mid = n == 0 ? 0 : k == 0 ? sp.get(0) - 1 : k == n ? sp.get(n - 1) + 1 : (sp.get(k - 1) + sp.get(k)) / 2;
double val = P.evalD(mid);
ok[e] = greater ? val > 0 : val < 0;
}
}
List<String> ranges = new ArrayList<>();
int e = 0;
while (e < elems) {
if (!ok[e]) {
e++;
continue;
}
int s = e;
while (e + 1 < elems && ok[e + 1]) e++;
int en = e;
String left, right;
if (s % 2 == 1) left = "[" + sl.get(s / 2);
else left = s == 0 ? "(−∞" : "(" + sl.get(s / 2 - 1);
if (en % 2 == 1) right = sl.get(en / 2) + "]";
else right = en == elems - 1 ? "+∞)" : sl.get(en / 2) + ")";
if (s == en && s % 2 == 1) ranges.add("{" + sl.get(s / 2) + "}");
else ranges.add(left + "; " + right);
e++;
}
if (ranges.isEmpty()) return r.ans("решений нет");
if (ranges.size() == 1 && ranges.get(0).equals("(−∞; +∞)")) return r.ans(x + " — любое число");
return r.ans(x + " ∈ " + String.join(" ∪ ", ranges));
}
private static void collectPoints(Poly p, String x, List<Double> pts, List<String> labels,
List<Boolean> numZero, List<Boolean> denZero, boolean isNum) {
if (p.deg() < 1) return;
Poly pi = integerize(p);
Poly.Factored f = pi.factor();
Set<Frac> seen = new LinkedHashSet<>(f.roots);
for (Frac q : seen) {
pts.add(q.toDouble());
labels.add(q.isInt() ? q.toString() : q.toString());
numZero.add(isNum);
denZero.add(!isNum);
}
if (f.rest.deg() == 2) {
Poly rs = integerize(f.rest);
BigInteger a = rs.c[2].n, b = rs.c[1].n, c = rs.c[0].n;
BigInteger D = b.multiply(b).subtract(BigInteger.valueOf(4).multiply(a).multiply(c));
if (D.signum() > 0) {
double sq = Math.sqrt(D.doubleValue());
double v1 = (-b.doubleValue() - sq) / (2 * a.doubleValue()), v2 = (-b.doubleValue() + sq) / (2 * a.doubleValue());
String t1 = radicalText(a, b, D, false, false), t2 = radicalText(a, b, D, true, false);
pts.add(v1);
labels.add(t1);
numZero.add(isNum);
denZero.add(!isNum);
pts.add(v2);
labels.add(t2);
numZero.add(isNum);
denZero.add(!isNum);
}
} else if (f.rest.deg() >= 1) {
for (double v : f.rest.realRoots()) {
pts.add(v);
labels.add(Misc.fmt(Math.rint(v * 1e6) / 1e6) + "≈");
numZero.add(isNum);
denZero.add(!isNum);
}
}
}
private static Result system(List<String> parts, Map<String, Frac> given) {
List<Node> eqs = new ArrayList<>();
Set<String> vs = new LinkedHashSet<>();
Result r = new Result("system");
for (String p : parts) {
int pos = p.indexOf('=');
Node l = parseSub(p.substring(0, pos), given), rr = parseSub(p.substring(pos + 1), given);
Node d = Node.bin(Node.SUB, l, rr);
eqs.add(d);
vs.addAll(Node.vars(d));
r.step("• " + Node.str(l) + " = " + Node.str(rr));
}
if (vs.isEmpty()) return Result.err("в системе нет неизвестных");
List<String> vars = new ArrayList<>(vs);
Collections.sort(vars);
List<Poly.Lin> lins = new ArrayList<>();
boolean allLinear = true;
for (Node d : eqs) {
Poly.Lin l = Poly.Lin.from(d);
if (l == null) {
allLinear = false;
break;
}
lins.add(l);
}
if (allLinear) return gauss(r, lins, vars);
if (vars.size() == 2 && eqs.size() == 2) return substitution(r, eqs, vars);
return Result.err("такую систему (с нелинейными уравнениями) я пока решаю только из двух уравнений с двумя неизвестными");
}
private static Result gauss(Result r, List<Poly.Lin> lins, List<String> vars) {
int rows = lins.size(), cols = vars.size();
Frac[][] a = new Frac[rows][cols + 1];
for (int i = 0; i < rows; i++) {
for (int j = 0; j < cols; j++) a[i][j] = lins.get(i).coef(vars.get(j));
a[i][cols] = lins.get(i).k.neg();
}
int row = 0;
int[] piv = new int[cols];
java.util.Arrays.fill(piv, -1);
for (int c = 0; c < cols && row < rows; c++) {
int p = -1;
for (int i = row; i < rows; i++) if (!a[i][c].isZero()) { p = i; break; }
if (p < 0) continue;
Frac[] tmp = a[p]; a[p] = a[row]; a[row] = tmp;
Frac pv = a[row][c];
for (int j = 0; j <= cols; j++) a[row][j] = a[row][j].div(pv);
for (int i = 0; i < rows; i++) {
if (i == row || a[i][c].isZero()) continue;
Frac fct = a[i][c];
for (int j = 0; j <= cols; j++) a[i][j] = a[i][j].sub(fct.mul(a[row][j]));
}
piv[c] = row;
row++;
}
for (int i = row; i < rows; i++) {
if (!a[i][cols].isZero()) {
r.step("Метод Гаусса (исключаем неизвестные по очереди)");
return r.ans("решений нет: уравнения противоречат друг другу");
}
}
r.step("Решаем методом Гаусса (складываем и вычитаем уравнения, исключая неизвестные)");
boolean unique = row == cols;
StringBuilder sb = new StringBuilder();
if (unique) {
for (int c = 0; c < cols; c++) {
Frac v = a[piv[c]][cols];
sb.append(sb.length() > 0 ? "; " : "").append(vars.get(c)).append(" = ").append(v.isInt() ? v.toString() : v + " (= " + v.decimal() + ")");
}
return r.ans(sb.toString());
}
List<String> free = new ArrayList<>();
for (int c = 0; c < cols; c++) if (piv[c] < 0) free.add(vars.get(c));
r.step("Уравнений меньше, чем неизвестных, свободные неизвестные: " + String.join(", ", free));
for (int c = 0; c < cols; c++) {
if (piv[c] < 0) continue;
Poly.Lin res = new Poly.Lin();
for (int j = 0; j < cols; j++) {
if (piv[j] >= 0 || a[piv[c]][j].isZero()) continue;
res.co.put(vars.get(j), a[piv[c]][j].neg());
}
res.k = a[piv[c]][cols];
sb.append(sb.length() > 0 ? "; " : "").append(vars.get(c)).append(" = ").append(linTerms(res, ""));
}
return r.ans("бесконечно много решений: " + sb);
}
private static Node linToNode(Poly.Lin l, String skip) {
Node res = Node.num(l.k);
for (Map.Entry<String, Frac> e : l.co.entrySet()) {
if (e.getKey().equals(skip) || e.getValue().isZero()) continue;
res = Node.bin(Node.ADD, res, Node.bin(Node.MUL, Node.num(e.getValue()), Node.var(e.getKey())));
}
return res;
}
private static Result substitution(Result r, List<Node> eqs, List<String> vars) {
for (int i = 0; i < 2; i++) {
Poly.Lin l = Poly.Lin.from(eqs.get(i));
if (l == null) continue;
for (String v : vars) {
Frac a = l.coef(v);
if (a.isZero()) continue;
String u = vars.get(0).equals(v) ? vars.get(1) : vars.get(0);
Poly.Lin res = new Poly.Lin();
for (Map.Entry<String, Frac> e : l.co.entrySet()) {
if (!e.getKey().equals(v)) res.co.put(e.getKey(), e.getValue().neg().div(a));
}
res.k = l.k.neg().div(a);
Node expr = linToNode(res, v);
r.step("Из уравнения " + (i + 1) + " выражаем " + v + " = " + linTerms(res, v));
Node other = Node.subst(eqs.get(1 - i), v, expr);
Rat q = Rat.from(other, u);
if (q == null) return Result.err("после подстановки получилось уравнение не из многочленов — такое я пока не умею");
Rat red = q.reduce();
r.step("Подставляем в уравнение " + (2 - i) + ": " + red.n.str(u) + " = 0");
if (red.n.isZero()) return r.ans("бесконечно много решений (уравнения совпадают)");
if (red.n.deg() == 0) return r.ans("решений нет");
List<Root> roots = polyRoots(red.n, u, r);
if (roots.isEmpty()) return r.ans("действительных решений нет");
StringBuilder sb = new StringBuilder();
for (Root rt : roots) {
String vv;
if (rt.exact != null) {
Frac val = res.k;
for (Map.Entry<String, Frac> e : res.co.entrySet()) {
if (e.getKey().equals(u)) val = val.add(e.getValue().mul(rt.exact));
}
vv = val.isInt() ? val.toString() : val.toString();
sb.append(sb.length() > 0 ? "; " : "").append("(").append(var2(vars, v, u, vv, rt.txt)).append(")");
} else {
double val = res.k.toDouble();
for (Map.Entry<String, Frac> e : res.co.entrySet()) {
if (e.getKey().equals(u)) val += e.getValue().toDouble() * rt.val;
}
sb.append(sb.length() > 0 ? "; " : "").append("(").append(var2(vars, v, u, "≈ " + Misc.fmt(Math.rint(val * 1e6) / 1e6), rt.txt)).append(")");
}
}
return r.ans(sb.toString());
}
}
return Result.err("в системе нет линейного уравнения для подстановки — такую систему я пока не умею");
}
private static String var2(List<String> vars, String v, String u, String vv, String uu) {
String first = vars.get(0), second = vars.get(1);
String a = first.equals(v) ? first + " = " + vv : first + " = " + uu;
String b = second.equals(v) ? second + " = " + vv : second + " = " + uu;
return a + ", " + b;
}
private static Result calculus(String t, String low) {
boolean der = low.contains("производн") || low.contains("дифференцир") || low.matches(".*d\\s*/\\s*d[a-z].*");
boolean integ = low.contains("интеграл") || t.contains("∫") || low.contains("первообразн");
if (!der && !integ) return null;
String body = t;
Node lo = null, hi = null;
Matcher bm = Misc.re("(?:от|from)\\s*(-?[\\dπ.,/√a-z()+\\-*^]+?)\\s*(?:до|to)\\s*(-?[\\dπ.,/√a-z()+\\-*^]+)").matcher(body);
if (integ && bm.find()) {
try {
lo = Node.subst(Node.parse(bm.group(1)), "e", Node.cst("e"));
hi = Node.subst(Node.parse(bm.group(2)), "e", Node.cst("e"));
body = body.substring(0, bm.start()) + " " + body.substring(bm.end());
} catch (RuntimeException e) {
lo = null;
hi = null;
}
}
if (integ && lo == null) {
Matcher sm = Misc.re("[\\[(]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[;,]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[\\])]").matcher(body);
if (sm.find() && low.contains("отрез") || (sm.find(0) && t.contains("∫"))) {
sm = Misc.re("[\\[(]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[;,]\\s*(-?[\\dπ.,/√+\\-*^()]+)\\s*[\\])]").matcher(body);
if (sm.find()) {
try {
lo = Node.subst(Node.parse(sm.group(1)), "e", Node.cst("e"));
hi = Node.subst(Node.parse(sm.group(2)), "e", Node.cst("e"));
body = body.substring(0, sm.start()) + " " + body.substring(sm.end());
} catch (RuntimeException e) {
lo = null;
hi = null;
}
}
}
}
Double pointVal = null;
String pointVar = null;
Node pointNode = null;
Matcher pt = Misc.re("(?:в\\s+точке|при)\\s+([a-z])\\s*=\\s*(-?[\\dπ.,/√a-z()+\\-*^]+)").matcher(body);
if (der && pt.find()) {
try {
pointNode = Node.parse(pt.group(2));
pointVar = pt.group(1);
body = body.substring(0, pt.start()) + " " + body.substring(pt.end());
} catch (RuntimeException e) {
pointNode = null;
}
}
body = body.replace("∫", " ");
body = Misc.re("(?<!\\p{L})(найди(?:те)?|найти|вычисли(?:ть)?|производн\\S*|интеграл\\S*|неопределённ\\S*|неопределенн\\S*|определённ\\S*|определенн\\S*|" +
"дифференцир\\S*|первообразн\\S*|функци\\S*|от|по|вторую|второго|порядка|значени\\S*)(?!\\p{L})").matcher(body).replaceAll(" ");
body = body.replaceAll("d\\s*/\\s*d[a-z]", " ");
body = body.replaceAll("(?<![A-Za-z])d([xyt])(?![A-Za-z])", " ");
body = body.replaceAll("^\\s*[fFyY]\\s*(?:\\(\\s*[a-z]\\s*\\))?\\s*=\\s*", "");
body = body.replaceAll("[\\s,;:]+$", "").replaceAll("^[\\s,;:]+", "").trim();
body = body.replaceAll("^\\((.*)\\)'$", "$1");
if (body.isEmpty()) return null;
Node f;
try {
f = Node.parse(body);
} catch (RuntimeException e) {
return null;
}
Set<String> vs = Node.vars(f);
String x = vs.isEmpty() ? "x" : (vs.contains("x") ? "x" : vs.iterator().next());
Result r = new Result(der ? "derivative" : "integral");
if (der) {
int times = low.contains("втор") ? 2 : 1;
Node cur = f;
r.step("f(" + x + ") = " + Node.str(Node.simp(f)));
for (int i = 0; i < times; i++) {
cur = Node.simp(Node.deriv(cur, x));
r.step((i == 0 ? "f′(" + x + ")" : "f″(" + x + ")") + " = " + Node.str(cur));
}
if (pointNode != null) {
Node.V pv = Node.eval(pointNode, null);
Map<String, Node.V> env = new java.util.HashMap<>();
env.put(pointVar, pv);
Node.V val = Node.eval(cur, env);
return r.ans((times == 1 ? "f′(" : "f″(") + Node.str(pointNode) + ") = " + showV(val));
}
return r.ans((times == 1 ? "f′(" : "f″(") + x + ") = " + Node.str(cur));
}
Poly p = Poly.from(f, x);
Node F = null;
String Fs;
if (p != null) {
Poly ip = p.integral();
Fs = ip.str(x);
F = polyNode(ip, x);
} else {
Node n = integ(f, x);
if (n != null) {
F = Node.simp(n);
Fs = Node.str(F);
} else {
Fs = null;
}
}
r.step("∫ " + Node.str(Node.simp(f)) + " d" + x);
if (lo == null) {
if (Fs == null) return Result.err("такой интеграл я пока не умею находить — с интернетом поможет ИИ");
r.step("Первообразная: F(" + x + ") = " + Fs);
return r.ans(Fs + " + C");
}
Node.V a = Node.eval(lo, null), b = Node.eval(hi, null);
if (F != null) {
r.step("F(" + x + ") = " + Fs);
Map<String, Node.V> ea = new java.util.HashMap<>(), eb = new java.util.HashMap<>();
ea.put(x, a);
eb.put(x, b);
Node.V Fa = Node.eval(F, ea), Fb = Node.eval(F, eb);
r.step("F(" + Node.str(hi) + ") − F(" + Node.str(lo) + ") = " + shortV(Fb) + " − " + shortV(Fa));
Node.V res = Fb.exact() && Fa.exact() ? new Node.V(Fb.f.sub(Fa.f)) : new Node.V(Fb.dbl() - Fa.dbl());
return r.ans(showV(res));
}
int n = 4000;
double da = a.dbl(), db = b.dbl(), h = (db - da) / n, s = 0;
for (int i = 0; i <= n; i++) {
double xv = da + i * h, fv = gval(f, x, xv);
if (Double.isNaN(fv)) return Result.err("функция не определена на всём отрезке");
s += fv * (i == 0 || i == n ? 1 : (i % 2 == 1 ? 4 : 2));
}
s *= h / 3;
r.step("Первообразную в элементарном виде найти не удалось, считаем численно (формула Симпсона)");
return r.ans("≈ " + Misc.fmt(Math.rint(s * 1e8) / 1e8));
}
private static Node polyNode(Poly p, String x) {
Node res = null;
for (int i = p.deg(); i >= 0; i--) {
if (p.c[i].isZero()) continue;
Node term = i == 0 ? Node.num(p.c[i])
: Node.bin(Node.MUL, Node.num(p.c[i]), i == 1 ? Node.var(x) : Node.bin(Node.POW, Node.var(x), Node.num(i)));
res = res == null ? term : Node.bin(Node.ADD, res, term);
}
return res == null ? Node.num(0) : res;
}
private static Poly linearOf(Node n, String x) {
Poly p = Poly.from(n, x);
return p != null && p.deg() == 1 ? p : null;
}
private static Node integ(Node n, String x) {
if (!Node.has(n, x)) return Node.bin(Node.MUL, n, Node.var(x));
Poly poly = Poly.from(n, x);
if (poly != null) return polyNode(poly.integral(), x);
switch (n.t) {
case Node.NEG: {
Node i = integ(n.a, x);
return i == null ? null : Node.neg(i);
}
case Node.ADD: case Node.SUB: {
Node i = integ(n.a, x), j = integ(n.b, x);
return i == null || j == null ? null : Node.bin(n.t, i, j);
}
case Node.MUL: {
if (!Node.has(n.a, x)) {
Node i = integ(n.b, x);
return i == null ? null : Node.bin(Node.MUL, n.a, i);
}
if (!Node.has(n.b, x)) {
Node i = integ(n.a, x);
return i == null ? null : Node.bin(Node.MUL, n.b, i);
}
return null;
}
case Node.DIV: {
if (!Node.has(n.b, x)) {
Node i = integ(n.a, x);
return i == null ? null : Node.bin(Node.DIV, i, n.b);
}
Poly den = linearOf(n.b, x);
if (den != null && !Node.has(n.a, x)) {
return Node.bin(Node.DIV, Node.bin(Node.MUL, n.a, Node.fun("ln", Node.fun("abs", n.b, null), null)), Node.num(den.c[1]));
}
return null;
}
case Node.POW: {
if (!Node.has(n.b, x)) {
Poly lin = linearOf(n.a, x);
if (lin == null || n.b.t != Node.NUM) return null;
Frac e = n.b.v;
if (e.equals(Frac.of(-1))) {
return Node.bin(Node.DIV, Node.fun("ln", Node.fun("abs", n.a, null), null), Node.num(lin.c[1]));
}
Frac e1 = e.add(Frac.ONE);
return Node.bin(Node.DIV, Node.bin(Node.POW, n.a, Node.num(e1)), Node.num(lin.c[1].mul(e1)));
}
if (!Node.has(n.a, x)) {
Poly lin = linearOf(n.b, x);
if (lin == null) return null;
boolean isE = n.a.t == Node.CST && n.a.s.equals("e");
if (isE) return Node.bin(Node.DIV, n, Node.num(lin.c[1]));
return Node.bin(Node.DIV, n, Node.bin(Node.MUL, Node.num(lin.c[1]), Node.fun("ln", n.a, null)));
}
return null;
}
case Node.FUN: {
Poly lin = linearOf(n.a, x);
if (lin == null) return null;
Node k = Node.num(lin.c[1]);
switch (n.s) {
case "sin": return Node.neg(Node.bin(Node.DIV, Node.fun("cos", n.a, null), k));
case "cos": return Node.bin(Node.DIV, Node.fun("sin", n.a, null), k);
case "exp": return Node.bin(Node.DIV, n, k);
case "tan": return Node.neg(Node.bin(Node.DIV, Node.fun("ln", Node.fun("abs", Node.fun("cos", n.a, null), null), null), k));
case "sqrt":
return Node.bin(Node.DIV, Node.bin(Node.MUL, Node.num(2), Node.bin(Node.POW, n.a, Node.num(Frac.of(3, 2)))),
Node.bin(Node.MUL, Node.num(3), k));
case "ln":
return Node.bin(Node.DIV, Node.bin(Node.SUB, Node.bin(Node.MUL, n.a, n), n.a), k);
default: return null;
}
}
default:
return null;
}
}
}

