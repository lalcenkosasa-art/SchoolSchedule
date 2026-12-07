package com.sasha.schedule;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.math.MathContext;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public final class Misc {
private Misc() {
}
static final int FL = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE | Pattern.UNICODE_CHARACTER_CLASS;
static final String NUM = "(-?\\d+(?:[.,]\\d+)?)";
static Pattern re(String p) {
return Pattern.compile(p, FL);
}
public static String fmt(double d) {
if (Double.isNaN(d) || Double.isInfinite(d)) return "?";
if (d == Math.rint(d) && Math.abs(d) < 1e15) return String.valueOf((long) d);
BigDecimal b = new BigDecimal(d).round(new MathContext(10));
String s = b.stripTrailingZeros().toPlainString();
return s;
}
static String plain(Frac f) {
return f.isInt() ? f.toString() : (f.terminates() ? f.decimal() : f.toString());
}
static String sqrtDisplay(Frac q) {
double v = Math.sqrt(q.toDouble());
if (q.isInt()) {
String s = sqrtExact(q.n);
return s.contains("√") ? s + " ≈ " + fmt(v) : s;
}
BigInteger rn = Node.iroot(q.n, 2), rd = Node.iroot(q.d, 2);
if (rn != null && rd != null) return new Frac(rn, rd).toString();
return "≈ " + fmt(v);
}
static String show(Frac f) {
return f.isInt() ? f.toString() : f.full();
}
static List<Frac> numbers(String s) {
List<Frac> r = new ArrayList<>();
Matcher m = re("(?<![\\w.])" + NUM).matcher(s);
while (m.find()) r.add(Frac.parse(m.group(1)));
return r;
}
static List<BigInteger> integers(String s) {
List<BigInteger> r = new ArrayList<>();
Matcher m = re("\\d+").matcher(s);
while (m.find()) r.add(new BigInteger(m.group()));
return r;
}
public static String sqrtExact(BigInteger n) {
if (n.signum() == 0) return "0";
BigInteger k = BigInteger.ONE, m = n;
if (n.bitLength() < 62) {
long v = n.longValue();
long kk = 1;
for (long p = 2; p * p <= v; p++) {
while (v % (p * p) == 0) {
v /= p * p;
kk *= p;
}
}
k = BigInteger.valueOf(kk);
m = BigInteger.valueOf(v);
}
if (m.equals(BigInteger.ONE)) return k.toString();
if (k.equals(BigInteger.ONE)) return "√" + m;
return k + "√" + m;
}
public static Result percent(String low) {
Matcher m;
m = re("(?:сколько|какой|какую)\\s+процент\\S*\\s+(?:составляет\\s+)?" + NUM + "\\s+от\\s+" + NUM).matcher(low);
if (m.find()) {
Frac a = Frac.parse(m.group(1)), b = Frac.parse(m.group(2));
Result r = new Result("percent");
r.step("Часть от целого, умноженная на 100%: " + a + " ÷ " + b + " × 100");
r.step("= " + show(a.div(b).mul(Frac.of(100))) + " %");
return r.ans(show(a.div(b).mul(Frac.of(100))) + " %");
}
m = re(NUM + "\\s*%\\s*(?:от|of)\\s*(?:числа\\s*)?" + NUM).matcher(low);
if (m.find() && !low.contains("равн")) {
Frac p = Frac.parse(m.group(1)), y = Frac.parse(m.group(2));
Result r = new Result("percent");
r.step("Чтобы найти " + p + "% от " + y + ", умножаем " + y + " на " + p + " и делим на 100");
Frac res = y.mul(p).div(Frac.of(100));
r.step(y + " × " + p + " ÷ 100 = " + show(res));
return r.ans(show(res));
}
if (low.contains("числ") && low.contains("%") && low.contains("равн")) {
Matcher p = re(NUM + "\\s*%").matcher(low);
if (p.find()) {
Frac pr = Frac.parse(p.group(1));
String rest = low.substring(0, p.start()) + " " + low.substring(p.end());
Matcher y = re(NUM).matcher(rest.substring(rest.indexOf("равн")));
if (y.find() && !pr.isZero()) {
Frac yy = Frac.parse(y.group(1));
Result r = new Result("percent");
r.step("Если " + pr + "% числа равны " + yy + ", то всё число = " + yy + " ÷ " + pr + " × 100");
Frac res = yy.div(pr).mul(Frac.of(100));
return r.step(yy + " ÷ " + pr + " × 100 = " + show(res)).ans(show(res));
}
}
}
m = re("(увелич\\S*|уменьш\\S*|снизь\\S*|повыс\\S*)\\s+" + NUM + "\\s+на\\s+" + NUM + "\\s*%").matcher(low);
if (m.find()) {
boolean up = m.group(1).startsWith("увелич") || m.group(1).startsWith("повыс");
Frac y = Frac.parse(m.group(2)), p = Frac.parse(m.group(3));
Frac delta = y.mul(p).div(Frac.of(100));
Frac res = up ? y.add(delta) : y.sub(delta);
Result r = new Result("percent");
r.step(p + "% от " + y + " = " + show(delta));
r.step(y + (up ? " + " : " − ") + show(delta) + " = " + show(res));
return r.ans(show(res));
}
if (low.contains("скидк") && low.contains("%")) {
Matcher p = re(NUM + "\\s*%").matcher(low);
if (p.find()) {
Frac pr = Frac.parse(p.group(1));
String rest = low.substring(0, p.start()) + " " + low.substring(p.end());
Matcher y = re("(?<![\\w.])" + NUM).matcher(rest);
if (y.find()) {
Frac price = Frac.parse(y.group(1));
Frac off = price.mul(pr).div(Frac.of(100));
Result r = new Result("percent");
r.step("Скидка: " + price + " × " + pr + " ÷ 100 = " + show(off));
r.step("Цена со скидкой: " + price + " − " + show(off) + " = " + show(price.sub(off)));
return r.ans(show(price.sub(off)));
}
}
}
return null;
}
static Map<BigInteger, Integer> factorize(BigInteger n) {
Map<BigInteger, Integer> r = new java.util.TreeMap<>();
if (n.bitLength() > 60) return null;
long v = n.longValue();
for (long p = 2; p * p <= v && p < 50_000_000L; p++) {
while (v % p == 0) {
r.merge(BigInteger.valueOf(p), 1, Integer::sum);
v /= p;
}
}
if (v > 1) r.merge(BigInteger.valueOf(v), 1, Integer::sum);
return r;
}
static String factorStr(Map<BigInteger, Integer> f) {
StringBuilder sb = new StringBuilder();
for (Map.Entry<BigInteger, Integer> e : f.entrySet()) {
if (sb.length() > 0) sb.append(" · ");
sb.append(e.getKey());
if (e.getValue() > 1) sb.append(Poly.power("", e.getValue()));
}
return sb.toString();
}
public static Result gcdLcm(String low) {
boolean g = re("(?<!\\p{L})(нод|gcd)(?!\\p{L})|наибольш\\S*\\s+общ\\S*\\s+делител").matcher(low).find();
boolean l = re("(?<!\\p{L})(нок|lcm)(?!\\p{L})|наименьш\\S*\\s+общ\\S*\\s+кратн").matcher(low).find();
if (!g && !l) return null;
List<BigInteger> ns = integers(low);
if (ns.size() < 2) return null;
for (BigInteger n : ns) if (n.signum() == 0) return Result.err("с нулём НОД и НОК считать не будем");
Result r = new Result("gcd");
List<Map<BigInteger, Integer>> fs = new ArrayList<>();
for (BigInteger n : ns) {
Map<BigInteger, Integer> f = factorize(n);
if (f == null) return Result.err("число слишком большое для разложения");
fs.add(f);
r.step(n + " = " + (f.size() == 1 && f.values().iterator().next() == 1 ? n + " (простое)" : factorStr(f)));
}
BigInteger gg = ns.get(0), ll = ns.get(0);
for (int i = 1; i < ns.size(); i++) {
gg = gg.gcd(ns.get(i));
ll = ll.divide(ll.gcd(ns.get(i))).multiply(ns.get(i));
}
if (g) {
Map<BigInteger, Integer> common = new java.util.TreeMap<>(fs.get(0));
for (Map<BigInteger, Integer> f : fs) {
for (BigInteger p : new ArrayList<>(common.keySet())) {
Integer e = f.get(p);
if (e == null) common.remove(p);
else common.put(p, Math.min(common.get(p), e));
}
}
r.step("НОД — общие простые множители с наименьшими степенями: " + (common.isEmpty() ? "их нет" : factorStr(common)));
}
if (l) {
Map<BigInteger, Integer> all = new java.util.TreeMap<>();
for (Map<BigInteger, Integer> f : fs) for (Map.Entry<BigInteger, Integer> e : f.entrySet()) all.merge(e.getKey(), e.getValue(), Math::max);
r.step("НОК — все простые множители с наибольшими степенями: " + factorStr(all));
}
String ans = (g ? "НОД = " + gg : "") + (g && l ? ", " : "") + (l ? "НОК = " + ll : "");
return r.ans(ans);
}
public static Result primes(String low) {
Matcher m = re("(?:разложи\\S*|раскладыва\\S*)[^\\d]*(\\d+)\\s*(?:на\\s+(?:простые\\s+)?множител\\S*)?\\s*$").matcher(low);
boolean wantFactor = m.find() && !low.matches(".*[a-zа-я]\\s*[\\^²].*");
if (!wantFactor) {
m = re("(?:делител\\S*|простое\\s+ли|является\\s+ли|проверь\\s+на\\s+простоту|простое\\s+число)[^\\d]*(\\d+)").matcher(low);
if (!m.find()) return null;
BigInteger n = new BigInteger(m.group(1));
if (low.contains("делител") && !low.contains("наибольш") && !low.contains("общ")) {
if (n.bitLength() > 40 || n.signum() == 0) return Result.err("число слишком большое или равно нулю");
long v = n.longValue();
List<Long> ds = new ArrayList<>();
for (long i = 1; i * i <= v; i++) {
if (v % i == 0) {
ds.add(i);
if (i * i != v) ds.add(v / i);
}
}
Collections.sort(ds);
StringBuilder sb = new StringBuilder();
for (long d : ds) sb.append(sb.length() > 0 ? ", " : "").append(d);
return new Result("div").step("Перебираем делители до √" + v + " и берём парные").ans(
"делителей: " + ds.size() + " — " + sb);
}
Map<BigInteger, Integer> f = factorize(n);
if (f == null) return Result.err("число слишком большое");
boolean prime = n.compareTo(BigInteger.ONE) > 0 && f.size() == 1 && f.values().iterator().next() == 1;
Result r = new Result("prime");
if (prime) return r.step("Проверяем делители до √" + n + " — подходящих нет").ans(n + " — простое число");
if (n.compareTo(BigInteger.ONE) <= 0) return r.ans(n + " не является простым (простые числа начинаются с 2)");
BigInteger first = f.keySet().iterator().next();
return r.step(n + " делится на " + first).ans(n + " — составное число: " + n + " = " + factorStr(f));
}
BigInteger n = new BigInteger(m.group(1));
if (n.compareTo(BigInteger.valueOf(2)) < 0) return Result.err("раскладывать можно числа от 2");
Map<BigInteger, Integer> f = factorize(n);
if (f == null) return Result.err("число слишком большое для разложения");
Result r = new Result("factor");
BigInteger cur = n;
for (Map.Entry<BigInteger, Integer> e : f.entrySet()) {
for (int i = 0; i < e.getValue(); i++) {
r.step(cur + " ÷ " + e.getKey() + " = " + cur.divide(e.getKey()));
cur = cur.divide(e.getKey());
}
}
boolean prime = f.size() == 1 && f.values().iterator().next() == 1;
return r.ans(prime ? n + " — простое число, на множители не раскладывается" : n + " = " + factorStr(f));
}
public static Result stats(String low) {
boolean avg = low.contains("средн"), med = low.contains("медиан"), mode = re("(?<!\\p{L})мод[ауые]?(?!\\p{L})").matcher(low).find();
boolean rng = low.contains("размах"), sum = re("(?<!\\p{L})сумм\\S*").matcher(low).find() && !low.contains("=");
if (!avg && !med && !mode && !rng) return null;
List<Frac> xs = numbers(low);
if (xs.size() < 2) return null;
Collections.sort(xs);
Frac total = Frac.ZERO;
for (Frac x : xs) total = total.add(x);
Frac mean = total.div(Frac.of(xs.size()));
Frac median = xs.size() % 2 == 1 ? xs.get(xs.size() / 2)
: xs.get(xs.size() / 2 - 1).add(xs.get(xs.size() / 2)).div(Frac.of(2));
Map<Frac, Integer> cnt = new java.util.LinkedHashMap<>();
for (Frac x : xs) cnt.merge(x, 1, Integer::sum);
int best = 0;
for (int c : cnt.values()) best = Math.max(best, c);
StringBuilder modes = new StringBuilder();
for (Map.Entry<Frac, Integer> e : cnt.entrySet()) {
if (e.getValue() == best) modes.append(modes.length() > 0 ? ", " : "").append(e.getKey());
}
Result r = new Result("stats");
StringBuilder sorted = new StringBuilder();
for (Frac x : xs) sorted.append(sorted.length() > 0 ? "; " : "").append(x);
r.step("Числа по порядку: " + sorted + " (всего " + xs.size() + ")");
StringBuilder ans = new StringBuilder();
if (avg) {
r.step("Среднее: сумма " + show(total) + " ÷ " + xs.size() + " = " + show(mean));
ans.append("среднее = ").append(show(mean));
}
if (med) {
r.step("Медиана — середина упорядоченного ряда: " + show(median));
ans.append(ans.length() > 0 ? "; " : "").append("медиана = ").append(show(median));
}
if (mode) {
if (best == 1) {
r.step("Все числа встречаются по одному разу");
ans.append(ans.length() > 0 ? "; " : "").append("моды нет");
} else {
r.step("Чаще всего (" + best + " раза) встречается: " + modes);
ans.append(ans.length() > 0 ? "; " : "").append("мода = ").append(modes);
}
}
if (rng) {
Frac rg = xs.get(xs.size() - 1).sub(xs.get(0));
r.step("Размах = наибольшее − наименьшее = " + xs.get(xs.size() - 1) + " − " + xs.get(0) + " = " + show(rg));
ans.append(ans.length() > 0 ? "; " : "").append("размах = ").append(show(rg));
}
if (sum && !avg) ans.append("; сумма = ").append(show(total));
return r.ans(ans.toString());
}
private static int baseOf(String w) {
if (w.startsWith("двоичн")) return 2;
if (w.startsWith("восьмеричн")) return 8;
if (w.startsWith("десятичн")) return 10;
if (w.startsWith("шестнадцатеричн")) return 16;
if (w.startsWith("троичн")) return 3;
return 0;
}
public static Result bases(String low) {
String B = "(двоичн\\S*|восьмеричн\\S*|десятичн\\S*|шестнадцатеричн\\S*|троичн\\S*)";
Matcher m = re("([0-9a-f]+)\\s+из\\s+" + B + "\\s+в\\s+" + B).matcher(low);
int from = 10, to = 0;
String digits = null;
if (m.find()) {
digits = m.group(1);
from = baseOf(m.group(2));
to = baseOf(m.group(3));
} else {
m = re("(\\d+)\\s+(?:в|на)\\s+" + B + "(?:\\s+(?:систем\\S*|запис\\S*))?").matcher(low);
if (m.find()) {
digits = m.group(1);
to = baseOf(m.group(2));
} else {
m = re("(?:из|в)\\s+" + B + "\\s+в\\s+" + B + "\\s+([0-9a-f]+)").matcher(low);
if (m.find()) {
from = baseOf(m.group(1));
to = baseOf(m.group(2));
digits = m.group(3);
} else {
m = re("([0-9a-f]+)\\s*\\((\\d{1,2})\\)\\s*(?:в|->|→)\\s*(\\d{1,2})\\s*(?:-?ичн\\S*)?").matcher(low);
if (!m.find()) return null;
digits = m.group(1);
from = Integer.parseInt(m.group(2));
to = Integer.parseInt(m.group(3));
}
}
}
if (from < 2 || to < 2 || from > 36 || to > 36) return null;
BigInteger v;
try {
v = new BigInteger(digits, from);
} catch (NumberFormatException e) {
return Result.err("в системе с основанием " + from + " нет такой цифры");
}
if (v.bitLength() > 200) return Result.err("число слишком большое");
Result r = new Result("base");
if (from != 10) {
StringBuilder sb = new StringBuilder();
int len = digits.length();
for (int i = 0; i < len; i++) {
int dv = Character.digit(digits.charAt(i), from);
if (sb.length() > 0) sb.append(" + ");
sb.append(dv).append("·").append(from).append(Poly.power("", len - 1 - i).isEmpty() ? "" : "");
sb.append(len - 1 - i == 0 ? "⁰" : (len - 1 - i == 1 ? "¹" : Poly.power("", len - 1 - i)));
}
r.step(digits + " (основание " + from + ") = " + sb + " = " + v);
}
if (to != 10) {
BigInteger cur = v;
BigInteger b = BigInteger.valueOf(to);
int steps = 0;
StringBuilder rem = new StringBuilder();
while (cur.signum() > 0 && steps < 40) {
BigInteger[] qr = cur.divideAndRemainder(b);
r.step(cur + " ÷ " + to + " = " + qr[0] + ", остаток " + qr[1]);
rem.insert(0, Character.toUpperCase(Character.forDigit(qr[1].intValue(), to)));
cur = qr[0];
steps++;
}
if (v.signum() == 0) rem.append('0');
r.step("Остатки читаем снизу вверх: " + rem);
return r.ans(rem + " (основание " + to + ")");
}
return r.ans(v.toString());
}
private static final String[] RS = {"M", "CM", "D", "CD", "C", "XC", "L", "XL", "X", "IX", "V", "IV", "I"};
private static final int[] RV = {1000, 900, 500, 400, 100, 90, 50, 40, 10, 9, 5, 4, 1};
public static String toRoman(int n) {
StringBuilder sb = new StringBuilder();
for (int i = 0; i < RV.length; i++) {
while (n >= RV[i]) {
sb.append(RS[i]);
n -= RV[i];
}
}
return sb.toString();
}
public static int fromRoman(String s) {
Map<Character, Integer> v = new HashMap<>();
v.put('I', 1); v.put('V', 5); v.put('X', 10); v.put('L', 50); v.put('C', 100); v.put('D', 500); v.put('M', 1000);
int total = 0;
for (int i = 0; i < s.length(); i++) {
int cur = v.get(s.charAt(i));
int next = i + 1 < s.length() ? v.get(s.charAt(i + 1)) : 0;
total += cur < next ? -cur : cur;
}
return total;
}
public static Result roman(String text, String low) {
if (!low.contains("римск") && !text.trim().matches("[IVXLCDM]{2,}")) return null;
Matcher m = Pattern.compile("(?<![A-Za-z])([IVXLCDM]+)(?![A-Za-z])").matcher(text);
if (m.find() && (text.trim().matches("[IVXLCDM]{2,}") || low.contains("римск"))) {
String s = m.group(1);
int val = fromRoman(s);
if (toRoman(val).equals(s)) {
return new Result("roman").step("Складываем значения знаков (если меньший стоит перед большим — вычитаем)").ans(s + " = " + val);
}
}
Matcher d = re("(\\d+)").matcher(low);
if (d.find()) {
int n = Integer.parseInt(d.group(1));
if (n < 1 || n > 3999) return Result.err("римскими цифрами записывают числа от 1 до 3999");
return new Result("roman").ans(n + " = " + toRoman(n));
}
return null;
}
private static final Map<String, String> DIM = new HashMap<>();
private static final Map<String, Frac> FAC = new HashMap<>();
private static void u(String dim, String factor, String... names) {
for (String n : names) {
DIM.put(n, dim);
FAC.put(n, Frac.parse(factor));
}
}
static {
u("len", "0.001", "мм", "миллиметр");
u("len", "0.01", "см", "сантиметр");
u("len", "0.1", "дм", "дециметр");
u("len", "1", "м", "метр");
u("len", "1000", "км", "километр");
u("len", "1609.344", "миля", "мили", "миль");
u("len", "0.0254", "дюйм");
u("len", "0.3048", "фут");
u("mass", "0.000001", "мг", "миллиграмм");
u("mass", "0.001", "г", "грамм", "гр");
u("mass", "1", "кг", "килограмм");
u("mass", "100", "ц", "центнер");
u("mass", "1000", "т", "тонн");
u("mass", "0.45359237", "фунт");
u("time", "1", "с", "сек", "секунд");
u("time", "60", "мин", "минут");
u("time", "3600", "ч", "час");
u("time", "86400", "сут", "сутки", "суток", "день", "дней", "дня", "дн");
u("time", "604800", "нед", "неделя", "недель", "недели");
u("vol", "0.001", "мл", "миллилитр");
u("vol", "1", "л", "литр");
u("vol", "1000", "м3", "кубометр");
u("vol", "0.001", "см3");
u("vol", "1", "дм3");
u("area", "0.0001", "см2");
u("area", "1", "м2");
u("area", "10000", "га", "гектар");
u("area", "1000000", "км2");
u("area", "0.01", "дм2");
u("area", "100", "ар", "сотка", "соток", "сотки");
u("spd", "1", "м/с");
u("spd", "0.2777777777777778", "км/ч");
u("data", "1", "байт", "б");
u("data", "1024", "кб", "килобайт");
u("data", "1048576", "мб", "мегабайт");
u("data", "1073741824", "гб", "гигабайт");
}
static {
FAC.put("км/ч", Frac.of(5, 18));
}
private static String unitKey(String tok) {
String t = tok.toLowerCase().replace("²", "2").replace("³", "3").replaceAll("[.,]$", "");
if (DIM.containsKey(t)) return t;
String best = null;
for (String k : DIM.keySet()) {
if (k.length() >= 4 && t.startsWith(k) && (best == null || k.length() > best.length())) best = k;
}
return best;
}
public static Result units(String low) {
String U = "([\\p{L}]+(?:/[\\p{L}]+)?[23²³]?\\.?)";
Matcher m = re(NUM + "\\s*" + U + "\\s+(?:в|->|→|=|to|перевед\\S*\\s+в)\\s+" + U).matcher(low);
String fromTok, toTok;
Frac val;
if (m.find()) {
val = Frac.parse(m.group(1));
fromTok = m.group(2);
toTok = m.group(3);
} else {
m = re("сколько\\s+" + U + "\\s+в\\s+" + NUM + "?\\s*" + U).matcher(low);
if (!m.find()) return null;
toTok = m.group(1);
val = m.group(2) == null ? Frac.ONE : Frac.parse(m.group(2));
fromTok = m.group(3);
}
String fk = unitKey(fromTok), tk = unitKey(toTok);
if (fk == null || tk == null) return null;
if (!DIM.get(fk).equals(DIM.get(tk))) return Result.err("«" + fromTok + "» и «" + toTok + "» нельзя переводить друг в друга: это разные величины");
Frac ff = FAC.get(fk), tf = FAC.get(tk);
Frac ratio = ff.div(tf);
Frac res = val.mul(ratio);
Result r = new Result("units");
r.step("1 " + fromTok + " = " + plain(ratio) + " " + toTok);
r.step(val + " × " + plain(ratio) + " = " + show(res));
return r.ans(show(res) + " " + toTok);
}
private static String piTimes(Frac k) {
String coef = k.isOne() ? "" : (k.isInt() ? k.toString() : "(" + k + ")");
return coef + "π ≈ " + fmt(k.toDouble() * Math.PI);
}
private static double d(Frac f) {
return f.toDouble();
}
public static Result geometry(String low) {
List<Frac> n = numbers(low);
if (n.isEmpty()) return null;
boolean area = low.contains("площад"), perim = low.contains("периметр"), vol = re("об[ъь][её]м").matcher(low).find();
boolean circLen = low.contains("длин") && (low.contains("окружн"));
Result r = new Result("geom");
Frac a = n.get(0);
if (re("круг|окружн").matcher(low).find() && !low.contains("шар")) {
Frac rad = low.contains("диаметр") ? a.div(Frac.of(2)) : a;
if (low.contains("диаметр")) r.step("Радиус = диаметр ÷ 2 = " + show(rad));
Frac s = rad.mul(rad), c = rad.mul(Frac.of(2));
if (circLen || (perim && !area) || (!area && low.contains("окружн"))) {
r.step("Длина окружности C = 2πr = 2π·" + show(rad));
return r.ans("C = " + piTimes(c));
}
r.step("Площадь круга S = πr² = π·" + show(rad) + "²");
String sa = "S = " + piTimes(s);
r.step("Длина окружности C = 2πr = " + piTimes(c));
return r.ans(sa + "; C = " + piTimes(c));
}
if (low.contains("шар") || low.contains("сфер")) {
Frac rad = low.contains("диаметр") ? a.div(Frac.of(2)) : a;
Frac v = rad.pow(3).mul(Frac.of(4, 3)), s = rad.pow(2).mul(Frac.of(4));
r.step("Объём шара V = 4/3·πr³");
r.step("Площадь сферы S = 4πr²");
return r.ans("V = " + piTimes(v) + "; S = " + piTimes(s));
}
if (low.contains("цилиндр") && n.size() >= 2) {
Frac rad = a, h = n.get(1);
r.step("Объём V = πr²h = π·" + show(rad.mul(rad)) + "·" + show(h));
r.step("Боковая поверхность = 2πrh");
return r.ans("V = " + piTimes(rad.mul(rad).mul(h)) + "; боковая = " + piTimes(rad.mul(h).mul(Frac.of(2))) +
"; полная = " + piTimes(rad.mul(rad.add(h)).mul(Frac.of(2))));
}
if (low.contains("конус") && n.size() >= 2) {
Frac rad = a, h = n.get(1);
Frac l2 = rad.mul(rad).add(h.mul(h));
r.step("Объём V = πr²h/3");
r.step("Образующая l = √(r² + h²) = √" + l2);
double l = Math.sqrt(d(l2));
return r.ans("V = " + piTimes(rad.mul(rad).mul(h).div(Frac.of(3))) + "; l = " + fmt(l) + "; боковая ≈ " + fmt(Math.PI * d(rad) * l));
}
if (low.contains("куб") && !low.contains("метр")) {
r.step("V = a³, S = 6a²");
return r.ans("V = " + show(a.pow(3)) + "; S = " + show(a.pow(2).mul(Frac.of(6))));
}
if (low.contains("параллелепипед") && n.size() >= 3) {
Frac b = n.get(1), c = n.get(2);
r.step("V = abc, S = 2(ab + bc + ac)");
return r.ans("V = " + show(a.mul(b).mul(c)) + "; S = " + show(a.mul(b).add(b.mul(c)).add(a.mul(c)).mul(Frac.of(2))));
}
if (low.contains("трапеци") && n.size() >= 3) {
Frac b = n.get(1), h = n.get(2);
r.step("S = (a + b)/2 · h = (" + a + " + " + b + ")/2 · " + h);
return r.ans("S = " + show(a.add(b).mul(h).div(Frac.of(2))));
}
if (low.contains("ромб") && n.size() >= 2) {
r.step("S = d₁·d₂/2");
return r.ans("S = " + show(a.mul(n.get(1)).div(Frac.of(2))));
}
if (low.contains("параллелограмм") && n.size() >= 2) {
r.step("S = a·h");
return r.ans("S = " + show(a.mul(n.get(1))));
}
if (low.contains("квадрат") && !low.contains("корень") && !low.contains("в квадрате")) {
StringBuilder ans = new StringBuilder("S = " + show(a.mul(a)) + "; P = " + show(a.mul(Frac.of(4))));
String diag = sqrtExact(a.mul(a).mul(Frac.of(2)).n);
if (a.isInt()) {
ans.append("; диагональ = ").append(a).append("√2 ≈ ").append(fmt(d(a) * Math.sqrt(2)));
}
r.step("S = a², P = 4a, диагональ d = a√2");
return r.ans(ans.toString());
}
if (low.contains("прямоугольник") && !low.contains("прямоугольный") && n.size() >= 2) {
Frac b = n.get(1);
r.step("S = a·b = " + a + "·" + b + ", P = 2(a + b)");
Frac dd = a.mul(a).add(b.mul(b));
String diag = dd.isInt() ? "√" + dd + " ≈ " + fmt(Math.sqrt(d(dd))) : fmt(Math.sqrt(d(dd)));
if (dd.isInt()) diag = sqrtExact(dd.n) + " ≈ " + fmt(Math.sqrt(d(dd)));
return r.ans("S = " + show(a.mul(b)) + "; P = " + show(a.add(b).mul(Frac.of(2))) + "; диагональ = " + diag);
}
if (low.contains("треугольник") || low.contains("гипотенуз") || low.contains("катет") || low.contains("пифагор")) {
boolean legs = low.contains("катет") || low.contains("пифагор") || low.contains("гипотенуз");
if (legs && n.size() >= 2) {
Frac b = n.get(1);
Frac c2 = a.mul(a).add(b.mul(b));
r.step("Теорема Пифагора: c² = a² + b² = " + show(a.mul(a)) + " + " + show(b.mul(b)) + " = " + show(c2));
Frac area2 = a.mul(b).div(Frac.of(2));
return r.ans("гипотенуза c = " + sqrtDisplay(c2) + "; площадь = " + show(area2));
}
if (n.size() >= 3 && (area || perim || low.contains("сторон"))) {
Frac b = n.get(1), c = n.get(2);
if (a.add(b).compareTo(c) <= 0 || a.add(c).compareTo(b) <= 0 || b.add(c).compareTo(a) <= 0) {
return Result.err("такого треугольника не существует: сумма двух сторон должна быть больше третьей");
}
Frac p = a.add(b).add(c).div(Frac.of(2));
Frac q = p.mul(p.sub(a)).mul(p.sub(b)).mul(p.sub(c));
r.step("Периметр P = " + show(p.mul(Frac.of(2))) + ", полупериметр p = " + show(p));
r.step("Формула Герона: S = √(p(p−a)(p−b)(p−c)) = √" + show(q));
return r.ans("S = " + sqrtDisplay(q) + "; P = " + show(p.mul(Frac.of(2))));
}
if (n.size() >= 2) {
Frac h = n.get(1);
r.step("S = ½·a·h = ½·" + a + "·" + h);
return r.ans("S = " + show(a.mul(h).div(Frac.of(2))));
}
}
return null;
}
}

