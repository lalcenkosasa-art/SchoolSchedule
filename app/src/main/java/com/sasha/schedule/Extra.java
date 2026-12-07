package com.sasha.schedule;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/** Школьные темы: тригонометрия в градусах, логарифмы, комбинаторика, прогрессии, реакции металлов, моли. */
final class Extra {
private Extra() {}
/** «2/3 : 4/9» → «2/3/(4/9)»: деление на дробь. */
static String norm(String t) {
return t.replaceAll("([\\d)])\\s*[:÷]\\s*(\\d+(?:[.,]\\d+)?/\\d+(?:[.,]\\d+)?)", "$1/($2)");
}
static Result solve(String t, String low) {
try {
String s = t.trim();
Result r;
if ((r = discr(s, low)) != null) return r;
if ((r = trig(s)) != null) return r;
if ((r = arc(s)) != null) return r;
if ((r = logs(s)) != null) return r;
if ((r = comb(s)) != null) return r;
if ((r = prog(s, low)) != null) return r;
if ((r = react(s)) != null) return r;
if ((r = moles(s, low)) != null) return r;
if ((r = Physics.solve(s, low)) != null) return r;
if ((r = physWords(s, low)) != null) return r;
} catch (RuntimeException e) {
return null;
}
return null;
}
// ------------------------------------------------------------------ помощники
private static Double numeric(String expr) {
String e = expr.replace("π", "pi").replace("°", "").replace("√", "sqrt").trim();
if (e.isEmpty()) return null;
try {
Node n = Node.parse(e);
if (!Node.vars(n).isEmpty()) return null;
Node.V v = Node.eval(n, new HashMap<String, Node.V>());
return v.dbl();
} catch (RuntimeException ex) {
return null;
}
}
private static Frac exactFrac(String expr) {
try {
Node n = Node.parse(expr.trim());
if (!Node.vars(n).isEmpty()) return null;
Node.V v = Node.eval(n, new HashMap<String, Node.V>());
return v.exact() ? v.f : null;
} catch (RuntimeException ex) {
return null;
}
}
private static String piStr(Frac k) {
if (k.isZero()) return "0";
String sign = k.signum() < 0 ? "−" : "";
Frac a = k.abs();
String num = a.n.equals(BigInteger.ONE) ? "" : a.n.toString();
String den = a.d.equals(BigInteger.ONE) ? "" : "/" + a.d;
return sign + num + "π" + den;
}
private static String sup(int v) {
String d = "⁰¹²³⁴⁵⁶⁷⁸⁹";
if (v == 1) return "⁺";
StringBuilder sb = new StringBuilder();
for (char c : String.valueOf(v).toCharArray()) sb.append(d.charAt(c - '0'));
return sb + "⁺";
}
// ------------------------------------------------------------------ дискриминант
private static Result discr(String s, String low) {
if (!low.contains("дискриминант")) return null;
String e = s.replaceAll("(?iu)дискриминант\\S*", " ").replaceAll("(?iu)(уравнения|уравнение|найти|найди|вычисли\\S*|для|от)", " ")
.replaceAll("[?:]", " ").trim();
e = e.replaceAll("\\s*=\\s*0\\s*$", "").trim();
if (e.isEmpty() || e.contains("=")) return null;
Node n = Node.parse(e);
java.util.Set<String> vs = Node.vars(n);
if (vs.size() != 1) return null;
String x = vs.iterator().next();
Poly p = Poly.from(n, x);
if (p == null || p.deg() != 2) return null;
Frac a = p.coef(2), b = p.coef(1), c = p.coef(0);
Frac d = b.mul(b).sub(Frac.of(4).mul(a).mul(c));
Result r = new Result("algebra");
r.step("Приводим к виду ax² + bx + c = 0: a = " + a + ", b = " + b + ", c = " + c);
r.step("D = b² − 4ac = (" + b + ")² − 4·(" + a + ")·(" + c + ") = " + d);
if (d.signum() > 0) r.step("D > 0 — два различных действительных корня");
else if (d.isZero()) r.step("D = 0 — один корень (два равных)");
else r.step("D < 0 — действительных корней нет");
return r.ans("D = " + d);
}
// ------------------------------------------------------------------ тригонометрия
private static final int[] REFS = {0, 30, 45, 60, 90};
private static final String[] SIN = {"0", "1/2", "√2/2", "√3/2", "1"};
private static final String[] COS = {"1", "√3/2", "√2/2", "1/2", "0"};
private static final String[] TG = {"0", "√3/3", "1", "√3", null};
private static final String[] CTG = {null, "√3", "1", "√3/3", "0"};
private static int refIdx(int ref) {
for (int i = 0; i < REFS.length; i++) if (REFS[i] == ref) return i;
return -1;
}
private static final Pattern TRIG = Misc.re(
"^(?:вычисли\\S*\\s+|найд\\S*\\s+|чему\\s+равен\\s+|чему\\s+равно\\s+)?(sin|cos|tg|tan|ctg|cot)\\s*\\^?\\s*\\(?\\s*(.+?)\\s*\\)?\\s*=?\\s*\\??$");
private static Result trig(String s) {
Matcher m = TRIG.matcher(s);
if (!m.find()) return null;
String fn = m.group(1).toLowerCase();
if (fn.equals("tan")) fn = "tg";
if (fn.equals("cot")) fn = "ctg";
String argText = m.group(2).replaceAll("(?iu)градус\\S*", "°").trim();
Double dv = numeric(argText);
if (dv == null) return null;
boolean rad = argText.contains("π") || argText.toLowerCase().contains("pi");
double deg = rad ? dv * 180 / Math.PI : dv;
String shown = argText.replace("pi", "π");
if (!shown.endsWith("°") && !rad) shown = shown + "°";
Result r = new Result("trig");
double rd = Math.rint(deg);
if (Math.abs(deg - rd) > 1e-7) {
double v = value(fn, deg);
r.step(fn + " " + shown + " (угол не табличный — считаем приближённо)");
return r.ans("≈ " + Misc.fmt(v));
}
int a0 = (int) rd;
int a = ((a0 % 360) + 360) % 360;
r.step("Угол " + shown + (rad ? " = " + Misc.fmt(rd) + "°" : "") + (a0 != a ? ", приводим к промежутку [0°; 360°): " + a + "°" : ""));
int ref;
boolean neg;
String quarter;
if (a <= 90) { ref = a; neg = false; quarter = "I"; }
else if (a <= 180) { ref = 180 - a; neg = fn.equals("cos") || fn.equals("tg") || fn.equals("ctg"); quarter = "II"; }
else if (a <= 270) { ref = a - 180; neg = fn.equals("sin") || fn.equals("cos"); quarter = "III"; }
else { ref = 360 - a; neg = fn.equals("sin") || fn.equals("tg") || fn.equals("ctg"); quarter = "IV"; }
if (a == 90 || a == 270) {
// особые точки: ref = 90
ref = 90;
}
int idx = refIdx(ref);
if (idx < 0) {
double v = value(fn, deg);
r.step("Это не табличный угол (нужны кратные 30° и 45°) — считаем приближённо");
return r.ans(fn + " " + a + "° ≈ " + Misc.fmt(v));
}
String[] tab = fn.equals("sin") ? SIN : fn.equals("cos") ? COS : fn.equals("tg") ? TG : CTG;
String base = tab[idx];
String sg = neg ? "−" : "+";
if (a == 90 || a == 270) {
// точные значения на осях
String v = fn.equals("sin") ? (a == 90 ? "1" : "−1") : fn.equals("cos") ? "0" : fn.equals("ctg") ? "0" : null;
if (v == null) return r.ans("тангенс " + a + "° не существует (cos " + a + "° = 0)");
r.step(fn + " " + a + "° — значение на оси координат, берём из таблицы");
return r.ans(fn + " " + a + "° = " + v);
}
if (base == null) {
return r.ans(fn + " " + a + "° не существует (деление на 0)");
}
if (a > 90) {
r.step("Угол в " + quarter + " четверти: приводим к острому углу " + ref + "°; " + fn + " в этой четверти имеет знак «" + sg + "»");
}
r.step(fn + " " + ref + "° = " + base + " (табличное значение)");
String val = base.equals("0") ? "0" : (neg ? "−" : "") + base;
return r.ans(fn + " " + a0 + "° = " + val);
}
private static double value(String fn, double deg) {
double rr = Math.toRadians(deg);
switch (fn) {
case "sin": return Math.sin(rr);
case "cos": return Math.cos(rr);
case "tg": return Math.tan(rr);
default: return 1 / Math.tan(rr);
}
}
private static final Pattern ARC = Misc.re(
"^(?:вычисли\\S*\\s+|найд\\S*\\s+)?(arcsin|arccos|arctg|arctan|arcctg)\\s*\\(?\\s*(.+?)\\s*\\)?\\s*=?\\s*\\??$");
private static Result arc(String s) {
Matcher m = ARC.matcher(s);
if (!m.find()) return null;
String fn = m.group(1).toLowerCase();
Double v = numeric(m.group(2));
if (v == null) return null;
Result r = new Result("trig");
double x = v;
double degs;
if (fn.equals("arcsin") || fn.equals("arccos")) {
if (Math.abs(x) > 1 + 1e-12) return Result.err(fn + " определён только для чисел от −1 до 1");
degs = Math.toDegrees(fn.equals("arcsin") ? Math.asin(x) : Math.acos(x));
r.step(fn.equals("arcsin")
? "arcsin a — угол из промежутка [−90°; 90°], синус которого равен a"
: "arccos a — угол из промежутка [0°; 180°], косинус которого равен a");
} else if (fn.equals("arcctg")) {
degs = 90 - Math.toDegrees(Math.atan(x));
r.step("arcctg a — угол из промежутка (0°; 180°), котангенс которого равен a");
} else {
degs = Math.toDegrees(Math.atan(x));
r.step("arctg a — угол из промежутка (−90°; 90°), тангенс которого равен a");
}
double rd = Math.rint(degs);
if (Math.abs(degs - rd) < 1e-7) {
int d = (int) rd;
Frac k = Frac.of(d, 180);
return r.ans(d + "° = " + piStr(k));
}
return r.ans("≈ " + Misc.fmt(degs) + "° ≈ " + Misc.fmt(Math.toRadians(degs)) + " рад");
}
// ------------------------------------------------------------------ логарифмы
private static final Pattern LOG = Misc.re(
"^(?:вычисли\\S*\\s+|найд\\S*\\s+)?log\\s*_?\\s*(\\d+(?:\\.\\d+)?)(?=[\\s(])\\s*(.+?)\\s*=?\\s*\\??$");
private static Result logs(String s) {
Matcher m = LOG.matcher(s);
if (!m.find()) return null;
Frac b = exactFrac(m.group(1));
Frac x = exactFrac(m.group(2));
if (b == null || x == null) return null;
if (b.signum() <= 0 || b.isOne()) return Result.err("основание логарифма должно быть больше 0 и не равно 1");
if (x.signum() <= 0) return Result.err("число под логарифмом должно быть больше 0");
Result r = new Result("log");
String bs = b.toString();
r.step("log" + bs + " " + x + " = t означает " + bs + "^t = " + x);
for (int q = 1; q <= 6; q++) {
for (int p = -40; p <= 40; p++) {
boolean ok;
if (p >= 0) ok = b.pow(p).equals(x.pow(q));
else ok = b.pow(-p).mul(x.pow(q)).isOne();
if (ok) {
Frac t = Frac.of(p, q);
if (q == 1) r.step(x + " = " + bs + "^" + p + ", поэтому t = " + p);
else r.step(x + " = " + bs + "^(" + t + ")");
return r.ans(t.toString());
}
}
}
double val = Math.log(x.toDouble()) / Math.log(b.toDouble());
r.step("число не является степенью основания с простым показателем — считаем приближённо: ln " + x + " / ln " + bs);
return r.ans("≈ " + Misc.fmt(val));
}
// ------------------------------------------------------------------ комбинаторика
private static BigInteger fact(int n) {
BigInteger r = BigInteger.ONE;
for (int i = 2; i <= n; i++) r = r.multiply(BigInteger.valueOf(i));
return r;
}
private static Result comb(String s) {
Matcher m = Misc.re("(сочетани\\S*|размещени\\S*|перестановк\\S*)\\s*(?:из\\s*)?(\\d+)(?:\\s*по\\s*(\\d+))?").matcher(s);
String kind = null;
int n = 0, k = 0;
if (m.find()) {
String w = m.group(1).toLowerCase();
kind = w.startsWith("соч") ? "C" : w.startsWith("раз") ? "A" : "P";
n = Integer.parseInt(m.group(2));
k = m.group(3) == null ? n : Integer.parseInt(m.group(3));
} else {
Matcher a = Pattern.compile("^\\s*(?:[AАaа])\\s*\\(\\s*(\\d+)\\s*[,;]\\s*(\\d+)\\s*\\)\\s*=?\\s*\\??\\s*$").matcher(s);
Matcher p = Pattern.compile("^\\s*[PРpр]\\s*\\(\\s*(\\d+)\\s*\\)\\s*=?\\s*\\??\\s*$").matcher(s);
if (a.find()) { kind = "A"; n = Integer.parseInt(a.group(1)); k = Integer.parseInt(a.group(2)); }
else if (p.find()) { kind = "P"; n = Integer.parseInt(p.group(1)); k = n; }
}
if (kind == null) return null;
if (n > 200 || k > n) return Result.err("число элементов должно быть не больше 200, а k ≤ n");
Result r = new Result("comb");
if (kind.equals("P")) {
r.step("Перестановки: P(n) = n!");
r.step("P(" + n + ") = " + n + "! = " + fact(n));
return r.ans(fact(n).toString());
}
if (kind.equals("A")) {
r.step("Размещения (порядок важен): A(n, k) = n! / (n − k)!");
BigInteger v = fact(n).divide(fact(n - k));
r.step("A(" + n + ", " + k + ") = " + n + "! / " + (n - k) + "! = " + v);
return r.ans(v.toString());
}
r.step("Сочетания (порядок не важен): C(n, k) = n! / (k!·(n − k)!)");
BigInteger v = fact(n).divide(fact(k).multiply(fact(n - k)));
r.step("C(" + n + ", " + k + ") = " + n + "! / (" + k + "!·" + (n - k) + "!) = " + v);
return r.ans(v.toString());
}
// ------------------------------------------------------------------ прогрессии
private static Frac grab(String t, String regex) {
Matcher m = Pattern.compile(regex, Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(t);
if (!m.find()) return null;
return Frac.parse(m.group(1).replace(',', '.'));
}
private static final String N = "(-?\\d+(?:\\.\\d+)?(?:/\\d+)?)";
private static Result prog(String s, String low) {
String t = s.replace('−', '-').replace('–', '-');
Frac a1 = grab(t, "(?<![A-Za-zа-я])[aаbв]\\s*_?\\s*1\\s*=\\s*" + N);
if (a1 == null) a1 = grab(t, "перв\\S*\\s+член\\S*\\s*(?:равен|=|—|-)?\\s*" + N);
Frac a2 = grab(t, "(?<![A-Za-zа-я])[aаbв]\\s*_?\\s*2\\s*=\\s*" + N);
Frac d = grab(t, "(?<![A-Za-zа-я])d\\s*=\\s*" + N);
if (d == null) d = grab(t, "разност\\S*\\s*(?:равна|=|—)?\\s*" + N);
Frac q = grab(t, "(?<![A-Za-zа-я])q\\s*=\\s*" + N);
if (q == null) q = grab(t, "знаменател\\S*\\s*(?:равен|=|—)?\\s*" + N);
boolean geo = low.contains("геометр") || (q != null && d == null);
boolean ar = low.contains("арифметич") || (d != null && q == null);
if (a1 == null || (!geo && !ar)) return null;
if (!low.contains("прогресс") && a2 == null && d == null && q == null) return null;
if (geo && q == null && a2 != null && !a1.isZero()) q = a2.div(a1);
if (ar && d == null && a2 != null) d = a2.sub(a1);
if (geo && q == null) return null;
if (ar && d == null) return null;
Frac nF = grab(t, "(?<![A-Za-zа-я])n\\s*=\\s*(\\d+)");
Frac nFind = grab(t, "(?:найти|найди\\S*|вычисли\\S*)\\s+[aаbв]\\s*_?\\s*(\\d+)");
Frac nSum = grab(t, "(?<![A-Za-zа-я])[SС]\\s*_?\\s*(\\d+)");
Integer n = null;
if (nFind != null) n = nFind.toIntOrNull();
else if (nF != null) n = nF.toIntOrNull();
else if (nSum != null) n = nSum.toIntOrNull();
if (n == null || n < 1 || n > 200) return null;
Result r = new Result("progression");
if (ar) {
r.step("Арифметическая прогрессия: a₁ = " + a1 + ", d = " + d);
Frac an = a1.add(d.mul(Frac.of(n - 1)));
r.step("aₙ = a₁ + (n − 1)·d → a" + Algebraic.sub(n) + " = " + a1 + " + " + (n - 1) + "·(" + d + ") = " + an);
Frac sn = a1.add(an).mul(Frac.of(n)).div(Frac.of(2));
r.step("Sₙ = (a₁ + aₙ)·n / 2 → S" + Algebraic.sub(n) + " = (" + a1 + " + " + an + ")·" + n + " / 2 = " + sn);
return r.ans("a" + Algebraic.sub(n) + " = " + an + ";  S" + Algebraic.sub(n) + " = " + sn);
}
r.step("Геометрическая прогрессия: b₁ = " + a1 + ", q = " + q);
Frac bn = a1.mul(q.pow(n - 1));
r.step("bₙ = b₁·qⁿ⁻¹ → b" + Algebraic.sub(n) + " = " + a1 + "·(" + q + ")^" + (n - 1) + " = " + bn);
Frac sn;
if (q.isOne()) {
sn = a1.mul(Frac.of(n));
r.step("q = 1, поэтому Sₙ = n·b₁ = " + sn);
} else {
sn = a1.mul(q.pow(n).sub(Frac.ONE)).div(q.sub(Frac.ONE));
r.step("Sₙ = b₁·(qⁿ − 1)/(q − 1) → S" + Algebraic.sub(n) + " = " + sn);
}
return r.ans("b" + Algebraic.sub(n) + " = " + bn + ";  S" + Algebraic.sub(n) + " = " + sn);
}
/** Нижние индексы. */
static final class Algebraic {
static String sub(int i) {
String d = "₀₁₂₃₄₅₆₇₈₉";
StringBuilder sb = new StringBuilder();
for (char c : String.valueOf(i).toCharArray()) sb.append(d.charAt(c - '0'));
return sb.toString();
}
}
// ------------------------------------------------------------------ химия: реакции металлов
private static final String[] ACT = {"Li", "K", "Rb", "Cs", "Ba", "Sr", "Ca", "Na", "Mg", "Al", "Mn", "Zn", "Cr", "Fe",
"Cd", "Co", "Ni", "Sn", "Pb", "H", "Cu", "Hg", "Ag", "Pt", "Au"};
private static final Map<String, Integer> VAL = new HashMap<>();
static {
String[] one = {"Li", "K", "Rb", "Cs", "Na"};
String[] two = {"Ba", "Sr", "Ca", "Mg", "Mn", "Zn", "Cr", "Fe", "Cd", "Co", "Ni", "Sn", "Pb"};
for (String e : one) VAL.put(e, 1);
for (String e : two) VAL.put(e, 2);
VAL.put("Al", 3);
}
private static int pos(String el) {
for (int i = 0; i < ACT.length; i++) if (ACT[i].equals(el)) return i;
return -1;
}
private static String ionPart(int count, String sym, String chargeStr) {
return (count == 1 ? "" : String.valueOf(count)) + sym + chargeStr;
}
private static String normFormula(String f) {
return f.replace('₂', '2').replace('₃', '3').replace('₄', '4').replace("·", "").trim();
}
private static final Pattern REACT = Pattern.compile(
"^\\s*([A-Z][a-z]?)\\s*\\+\\s*(HCl|HBr|HI|H2SO4|H₂SO₄|HNO3|HNO₃|H2O|H₂O)\\s*(?:\\(([^)]*)\\))?\\s*(?:=|->|→|=>)?\\s*\\??\\s*$");
private static Result react(String s) {
Matcher m = REACT.matcher(s);
String me, ac;
if (m.find()) {
me = m.group(1);
ac = normFormula(m.group(2));
} else {
Matcher m2 = Pattern.compile(
"^\\s*(HCl|HBr|HI|H2SO4|H₂SO₄|HNO3|HNO₃|H2O|H₂O)\\s*\\+\\s*([A-Z][a-z]?)\\s*(?:=|->|→|=>)?\\s*\\??\\s*$").matcher(s);
if (!m2.find()) return null;
me = m2.group(2);
ac = normFormula(m2.group(1));
}
if (pos(me) < 0 || me.equals("H")) return null;
Result r = new Result("chem");
int pm = pos(me), ph = pos("H");
if (ac.equals("HNO3")) {
r.step("Азотная кислота окисляет металлы за счёт N⁺⁵, а не H⁺, поэтому водород почти никогда не выделяется.");
r.step("Продукты зависят от металла и концентрации (NO₂, NO, N₂O, NH₄NO₃) — это отдельные реакции ОВР.");
return r.ans("для HNO₃ нужны конкретные условия: уточни металл и концентрацию");
}
if (ac.equals("H2O")) {
Integer v = VAL.get(me);
boolean active = pm <= pos("Na");
if (!active || v == null) {
if (me.equals("Mg")) return r.step("Mg с холодной водой почти не реагирует; при кипячении: Mg + 2H₂O → Mg(OH)₂ + H₂↑").ans("при обычных условиях реакции нет");
if (pm < ph) return r.step(me + " стоит до водорода, но реагирует с водой только при нагревании (с паром образуются оксиды: 3Fe + 4H₂O → Fe₃O₄ + 4H₂↑).").ans("при обычных условиях реакции нет");
return r.step(me + " стоит после водорода в ряду активности").ans("реакции с водой нет");
}
String hy = me + (v > 1 ? "(OH)" + v : "OH");
List<String> forms = new ArrayList<>();
forms.add(me);
forms.add("H2O");
forms.add(hy);
forms.add("H2");
BigInteger[] c = Chem.coefficients(forms, 2);
r.step("Щелочной/щёлочноземельный металл вытесняет водород из воды, образуя щёлочь.");
r.step("Молекулярное уравнение: " + eq(forms, c, 2));
r.step("Электронный баланс: " + me + "⁰ − " + v + "e⁻ → " + me + sup(v).replace("⁺", v == 1 ? "⁺" : "⁺") + " (окисление, восстановитель)");
r.step("2H₂O + 2e⁻ → H₂⁰↑ + 2OH⁻ (вода — окислитель)");
return r.ans(eq(forms, c, 2));
}
// кислоты HCl, HBr, HI, H2SO4 (разбавленная)
if (pm > ph) {
r.step(me + " стоит правее водорода в ряду активности металлов (Li … Zn … Fe … H … Cu … Ag … Au)");
r.step("Такой металл не вытесняет водород из кислот-неокислителей.");
return r.ans("реакция не идёт");
}
Integer v = VAL.get(me);
if (v == null) return null;
boolean sulfate = ac.equals("H2SO4");
String an = sulfate ? "SO4" : ac.substring(1);
int aCh = sulfate ? 2 : 1;
int g = BigInteger.valueOf(v).gcd(BigInteger.valueOf(aCh)).intValue();
int nM = aCh / g, nA = v / g;
String salt = me + (nM > 1 ? String.valueOf(nM) : "") + (nA == 1 ? an : (sulfate ? "(" + an + ")" + nA : an + nA));
List<String> forms = new ArrayList<>();
forms.add(me);
forms.add(ac);
forms.add(salt);
forms.add("H2");
BigInteger[] c = Chem.coefficients(forms, 2);
int ca = c[1].intValue(), cs = c[2].intValue(), ch = c[3].intValue(), cm = c[0].intValue();
int hPer = sulfate ? 2 : 1;
r.step(me + " стоит левее водорода в ряду активности → вытесняет H₂ из кислоты (реакция идёт)" +
(me.equals("Fe") || me.equals("Cr") ? ". Железо в таких реакциях проявляет степень окисления +2" : ""));
r.step("1) Молекулярное уравнение: " + eq(forms, c, 2));
String anCh = aCh == 1 ? "⁻" : (aCh == 2 ? "²⁻" : "³⁻");
String anSym = Chem.pretty(an);
String full = ionPart(cm, me, "") + " + " + ionPart(ca * hPer, "H", "⁺") + " + " + ionPart(ca, anSym, anCh) +
" → " + ionPart(cs * nM, me, sup(v)) + " + " + ionPart(cs * nA, anSym, anCh) + " + " + Chem.pretty(forms.get(3)).replaceAll("^", ch == 1 ? "" : ch + "") + "↑";
r.step("2) Полное ионное уравнение: " + full);
String shortEq = ionPart(cm, me, "") + " + " + ionPart(ca * hPer, "H", "⁺") + " → " + ionPart(cs * nM, me, sup(v)) + " + " +
(ch == 1 ? "" : ch) + "H₂↑";
r.step("3) Сокращённое ионное уравнение (анионы " + anSym + anCh + " сокращаем): " + shortEq);
int L = v * 2 / BigInteger.valueOf(v).gcd(BigInteger.valueOf(2)).intValue();
r.step("Электронный баланс: " + me + "⁰ − " + v + "e⁻ → " + me + sup(v) + " (×" + (L / v) + ", окисление);  2H⁺ + 2e⁻ → H₂⁰ (×" + (L / 2) + ", восстановление)");
return r.ans(eq(forms, c, 2).replace("→", "→") + "  (газ H₂↑)");
}
private static String eq(List<String> f, BigInteger[] c, int nLeft) {
StringBuilder sb = new StringBuilder();
for (int i = 0; i < f.size(); i++) {
if (i == nLeft) sb.append(" → ");
else if (i > 0) sb.append(" + ");
if (!c[i].equals(BigInteger.ONE)) sb.append(c[i]);
sb.append(Chem.pretty(f.get(i)));
if (i == f.size() - 1 && f.get(i).equals("H2")) sb.append("↑");
}
return sb.toString();
}
// ------------------------------------------------------------------ химия: моль, масса, объём
private static Result moles(String s, String low) {
String num = "(\\d+(?:[.,]\\d+)?)";
String form = "([A-Z][A-Za-z0-9()]*)";
Pattern formOnly = Pattern.compile(form);
Matcher m;
// масса по количеству вещества
m = Pattern.compile(num + "\\s*моль\\s+(?:вещества\\s+)?" + form).matcher(s);
boolean molFirst = m.find();
if (molFirst && (low.contains("масс") || low.contains("m("))) {
double n = Double.parseDouble(m.group(1).replace(',', '.'));
String f = m.group(2);
double mm = Chem.schoolMass(Chem.parse(f));
Result r = new Result("chem");
r.step("M(" + Chem.pretty(f) + ") = " + Misc.fmt(mm) + " г/моль");
r.step("m = n · M = " + Misc.fmt(n) + " · " + Misc.fmt(mm) + " = " + Misc.fmt(n * mm) + " г");
return r.ans("m(" + Chem.pretty(f) + ") = " + Misc.fmt(Math.rint(n * mm * 1e6) / 1e6) + " г");
}
// количество вещества по массе
m = Pattern.compile(num + "\\s*(кг|г)\\s+(?:вещества\\s+)?" + form).matcher(s);
if (m.find() && (low.contains("моль") || low.contains("количеств") || low.contains("n("))) {
double gram = Double.parseDouble(m.group(1).replace(',', '.')) * (m.group(2).equals("кг") ? 1000 : 1);
String f = m.group(3);
double mm = Chem.schoolMass(Chem.parse(f));
Result r = new Result("chem");
r.step("M(" + Chem.pretty(f) + ") = " + Misc.fmt(mm) + " г/моль");
r.step("n = m / M = " + Misc.fmt(gram) + " / " + Misc.fmt(mm) + " = " + Misc.fmt(Math.rint(gram / mm * 1e6) / 1e6) + " моль");
return r.ans("n(" + Chem.pretty(f) + ") = " + Misc.fmt(Math.rint(gram / mm * 1e6) / 1e6) + " моль");
}
// объём газа при н. у.
m = Pattern.compile("(?:объ[её]м\\S*.*?)" + num + "\\s*моль|" + num + "\\s*моль.*?объ[её]м", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(s);
if (m.find()) {
String g = m.group(1) != null ? m.group(1) : m.group(2);
double n = Double.parseDouble(g.replace(',', '.'));
Result r = new Result("chem");
r.step("При нормальных условиях 1 моль любого газа занимает Vm = 22,4 л/моль");
r.step("V = n · Vm = " + Misc.fmt(n) + " · 22.4 = " + Misc.fmt(Math.rint(n * 22.4 * 1e6) / 1e6) + " л");
return r.ans(Misc.fmt(Math.rint(n * 22.4 * 1e6) / 1e6) + " л");
}
// число частиц
m = Pattern.compile(num + "\\s*моль", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE).matcher(s);
if (low.contains("молекул") || low.contains("частиц") || low.contains("атомов")) {
if (m.find()) {
double n = Double.parseDouble(m.group(1).replace(',', '.'));
Result r = new Result("chem");
r.step("Число Авогадро Nₐ = 6,02·10²³ моль⁻¹");
r.step("N = n · Nₐ = " + Misc.fmt(n) + " · 6.02·10²³ = " + Misc.fmt(Math.rint(n * 6.02 * 1e6) / 1e6) + "·10²³");
return r.ans(Misc.fmt(Math.rint(n * 6.02 * 1e6) / 1e6) + "·10²³ частиц");
}
}
return null;
}
// ------------------------------------------------------------------ физика словами
private static final String[][] PW = {
{"сил[аыуе]?\\s+тока", "I"}, {"сопротивлен", "R"}, {"напряжен", "U"}, {"скорост", "v"},
{"пут[ьи]|расстояни", "s"}, {"врем", "t"}, {"масс", "m"}, {"ускорен", "a"}, {"импульс", "p"},
{"давлен", "p"}, {"высот", "h"}, {"работ", "A"}, {"мощност", "N"}, {"площад", "S"},
{"плотност", "ρ"}, {"объ[её]м", "V"}, {"заряд", "q"}, {"частот", "f"}, {"период", "T"},
{"[жж]ёсткост|жесткост", "k"}, {"удлинен|растяжен", "x"}, {"радиус", "r"}, {"энерги", "E"},
{"сил[аыуе]", "F"}
};
private static Result physWords(String s, String low) {
Matcher trig = Pattern.compile("(?:найти|найди\\S*|определи\\S*|вычисли\\S*|чему\\s+равн\\S*)").matcher(low);
if (!trig.find()) return null;
String tail = low.substring(trig.end());
String target = null;
int best = Integer.MAX_VALUE;
for (String[] p : PW) {
Matcher m = Pattern.compile("(?<!\\p{L})(?:" + p[0] + ")").matcher(tail);
if (m.find() && m.start() < best) {
best = m.start();
target = p[1];
}
}
if (target == null) return null;
StringBuilder given = new StringBuilder();
java.util.Set<String> seen = new java.util.HashSet<>();
for (String[] p : PW) {
if (p[1].equals(target) || seen.contains(p[1])) continue;
Matcher m = Pattern.compile("(?<!\\p{L})(?:" + p[0] + ")\\p{L}*\\s*(?:равн\\p{L}*|=|—|-|:)?\\s*(-?\\d+(?:[.,]\\d+)?)").matcher(low);
if (m.find()) {
seen.add(p[1]);
given.append(' ').append(p[1]).append('=').append(m.group(1).replace(',', '.'));
}
}
if (given.length() == 0) return null;
Result r = Solver.solve("найти " + target + " если" + given);
if (r != null && !r.error) r.steps.add(0, "Числа подставляем в единицах СИ (м, с, кг, Н, Дж, Вт, Па, В, А, Ом)");
return r;
}
}
