package com.sasha.schedule;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
/** Реакции ионного обмена: молекулярное (МУ), полное ионное (ПИУ) и сокращённое ионное (СИУ) уравнения. */
public final class Ions {
private Ions() {
}
static final class Ion {
final String sym;
final int q;
final boolean poly;
Ion(String sym, int q, boolean poly) {
this.sym = sym;
this.q = q;
this.poly = poly;
}
String show() {
String sup = "⁰¹²³⁴⁵⁶⁷⁸⁹";
StringBuilder sb = new StringBuilder(Chem.pretty(sym));
if (q > 1) sb.append(sup.charAt(q));
sb.append(cation() ? '⁺' : '⁻');
return sb.toString();
}
boolean cation() {
return isCat;
}
boolean isCat;
}
private static Ion cat(String s, int q, boolean poly) {
Ion i = new Ion(s, q, poly);
i.isCat = true;
return i;
}
private static Ion an(String s, int q, boolean poly) {
Ion i = new Ion(s, q, poly);
i.isCat = false;
return i;
}
private static final Ion[] CATS = {
cat("H", 1, false), cat("Li", 1, false), cat("Na", 1, false), cat("K", 1, false), cat("Rb", 1, false),
cat("Cs", 1, false), cat("NH4", 1, true), cat("Ag", 1, false), cat("Cu", 2, false), cat("Mg", 2, false),
cat("Ca", 2, false), cat("Ba", 2, false), cat("Sr", 2, false), cat("Zn", 2, false), cat("Fe", 2, false),
cat("Fe", 3, false), cat("Al", 3, false), cat("Pb", 2, false), cat("Cr", 3, false), cat("Mn", 2, false),
cat("Ni", 2, false), cat("Co", 2, false), cat("Hg", 2, false), cat("Sn", 2, false)
};
private static final Ion[] ANS = {
an("OH", 1, true), an("Cl", 1, false), an("Br", 1, false), an("I", 1, false), an("F", 1, false),
an("NO3", 1, true), an("NO2", 1, true), an("S", 2, false), an("SO4", 2, true), an("SO3", 2, true),
an("CO3", 2, true), an("SiO3", 2, true), an("PO4", 3, true), an("CH3COO", 1, true),
an("ClO4", 1, true), an("ClO3", 1, true)
};
private static final java.util.Set<String> GASES = new java.util.HashSet<>(Arrays.asList(
"CO2", "SO2", "H2S", "NH3", "H2", "O2", "N2", "Cl2", "NO", "NO2", "SO3", "CO", "HCl"));
/** Вещество реакции. */
static final class Sp {
String f;
Ion c, a;
int nc, na;
boolean ionic;
boolean water;
int state; // 0 растворено/молекула, 1 осадок, 2 газ
boolean diss; // распадается на ионы в этом уравнении
}
private static final Map<String, Sp> TABLE = new HashMap<>();
private static String catStr(Ion c, int n) {
if (n == 1) return c.sym;
return c.poly ? "(" + c.sym + ")" + n : c.sym + n;
}
private static String anStr(Ion a, int n) {
if (n == 1) return a.sym;
return a.poly ? "(" + a.sym + ")" + n : a.sym + n;
}
static String formula(Ion c, int nc, Ion a, int na) {
if (c.sym.equals("H") && a.sym.equals("OH")) return "H2O";
if (a.sym.equals("CH3COO")) {
if (c.sym.equals("H")) return "CH3COOH";
return anStr(a, na) + catStr(c, nc);
}
return catStr(c, nc) + anStr(a, na);
}
private static int gcd(int x, int y) {
return y == 0 ? x : gcd(y, x % y);
}
static {
for (Ion c : CATS) {
for (Ion a : ANS) {
int l = c.q * a.q / gcd(c.q, a.q);
Sp s = new Sp();
s.c = c;
s.a = a;
s.nc = l / c.q;
s.na = l / a.q;
s.ionic = true;
s.f = formula(c, s.nc, a, s.na);
s.water = s.f.equals("H2O");
TABLE.put(s.f, s);
if (a.sym.equals("CH3COO") && !c.sym.equals("H")) TABLE.put(catStr(c, s.nc) + anStr(a, s.na), s);
}
}
}
// ------------------------------------------------------------- растворимость
private static boolean alk(Ion c) {
String s = c.sym;
return s.equals("Na") || s.equals("K") || s.equals("Rb") || s.equals("Cs") || s.equals("NH4");
}
private static boolean in(String s, String... list) {
for (String x : list) if (x.equals(s)) return true;
return false;
}
private static boolean trivalent(Ion c) {
return c.q == 3;
}
/** Р, М, Н или — (полностью гидролизуется). */
static char sol(Ion c, Ion a) {
String cs = c.sym;
String as = a.sym;
if (cs.equals("H")) return as.equals("SiO3") ? 'Н' : 'Р';
switch (as) {
case "OH":
if (alk(c) || cs.equals("Li") || cs.equals("Ba") || cs.equals("Sr")) return 'Р';
if (cs.equals("Ca")) return 'М';
return 'Н';
case "Cl":
case "Br":
if (cs.equals("Ag")) return 'Н';
if (cs.equals("Pb")) return 'М';
return 'Р';
case "I":
if (in(cs, "Ag", "Pb", "Hg")) return 'Н';
return 'Р';
case "F":
if (alk(c) || cs.equals("Ag")) return 'Р';
if (in(cs, "Li", "Ba", "Zn", "Al")) return 'М';
if (in(cs, "Ca", "Mg", "Sr", "Pb")) return 'Н';
return 'Р';
case "NO3":
case "ClO4":
case "ClO3":
return 'Р';
case "NO2":
case "CH3COO":
return cs.equals("Ag") ? 'М' : 'Р';
case "S":
if (alk(c) || in(cs, "Ca", "Ba", "Sr", "Li")) return 'Р';
if (in(cs, "Mg", "Al", "Cr") || (cs.equals("Fe") && trivalent(c))) return '—';
return 'Н';
case "SO4":
if (in(cs, "Ba", "Sr", "Pb")) return 'Н';
if (in(cs, "Ca", "Ag")) return 'М';
return 'Р';
case "SO3":
if (alk(c) || cs.equals("Li")) return 'Р';
if (in(cs, "Al", "Cr") || (cs.equals("Fe") && trivalent(c))) return '—';
if (cs.equals("Mg")) return 'М';
return 'Н';
case "CO3":
if (alk(c)) return 'Р';
if (in(cs, "Li", "Mg")) return 'М';
if (in(cs, "Al", "Cr") || (cs.equals("Fe") && trivalent(c))) return '—';
return 'Н';
case "SiO3":
if (alk(c)) return 'Р';
if (in(cs, "Al", "Cr") || (cs.equals("Fe") && trivalent(c))) return '—';
return 'Н';
case "PO4":
return alk(c) ? 'Р' : 'Н';
default:
return 'Р';
}
}
private static boolean strongAnion(Ion a) {
return in(a.sym, "Cl", "Br", "I", "NO3", "SO4", "ClO4", "ClO3");
}
/** Распадается ли вещество на ионы. asReagent: малорастворимые как исходные считаем растворёнными. */
static boolean dissociates(Sp s, boolean asReagent) {
if (!s.ionic || s.water) return false;
if (s.c.sym.equals("H")) return strongAnion(s.a);
if (s.c.sym.equals("NH4") && s.a.sym.equals("OH")) return false;
char x = sol(s.c, s.a);
if (x == 'Р') return true;
if (x == 'М') return asReagent;
return false;
}
// ------------------------------------------------------------------- разбор
private static final String CYR = "АВЕКМНОРСТХавекмнорсх";
private static final String LAT = "ABEKMHOPCTXabekmhopcx";
private static String normalize(String tok) {
String f = tok.trim().replace(" ", "");
f = f.replace('₀', '0').replace('₁', '1').replace('₂', '2').replace('₃', '3').replace('₄', '4')
.replace('₅', '5').replace('₆', '6').replace('₇', '7').replace('₈', '8').replace('₉', '9');
boolean onlyMapped = true;
for (int i = 0; i < f.length(); i++) {
char ch = f.charAt(i);
if (Character.UnicodeBlock.of(ch) == Character.UnicodeBlock.CYRILLIC && CYR.indexOf(ch) < 0) onlyMapped = false;
}
if (onlyMapped) {
StringBuilder sb = new StringBuilder();
for (int i = 0; i < f.length(); i++) {
int k = CYR.indexOf(f.charAt(i));
sb.append(k >= 0 ? LAT.charAt(k) : f.charAt(i));
}
f = sb.toString();
}
return f;
}
private static String stripCoef(String t) {
t = t.trim();
int k = 0;
while (k < t.length() && Character.isDigit(t.charAt(k))) k++;
if (k > 0 && k < t.length()) t = t.substring(k);
return t.trim();
}
private static Sp copyOf(Sp o) {
Sp s = new Sp();
s.f = o.f;
s.c = o.c;
s.a = o.a;
s.nc = o.nc;
s.na = o.na;
s.ionic = o.ionic;
s.water = o.water;
return s;
}
/** Вещество по формуле: ионное соединение, вода или известный газ; иначе null. */
private static Sp species(String tok) {
String f = normalize(stripCoef(tok));
if (f.isEmpty()) return null;
Sp t = TABLE.get(f);
if (t != null) return copyOf(t);
if (f.equals("H2O")) {
Sp w = new Sp();
w.f = "H2O";
w.water = true;
return w;
}
if (GASES.contains(f)) {
Sp g = new Sp();
g.f = f;
return g;
}
return null;
}
private static Sp make(Ion c, Ion a) {
int l = c.q * a.q / gcd(c.q, a.q);
Sp s = copyOf(TABLE.get(formula(c, l / c.q, a, l / a.q)));
return s;
}
private static Sp molecule(String f, int state) {
Sp s = new Sp();
s.f = f;
s.state = state;
s.water = f.equals("H2O");
return s;
}
// ------------------------------------------------------------- предсказание
private static final class Pred {
List<Sp> products = new ArrayList<>();
List<String> reasons = new ArrayList<>();
boolean goes;
boolean needWater;
}
private static Ion ion(Ion[] arr, String sym, int q) {
for (Ion i : arr) if (i.sym.equals(sym) && (q == 0 || i.q == q)) return i;
return null;
}
/** Продукты пары (катион + анион) при обмене: добавляет вещества и причины. */
private static void pairProducts(Ion c, Ion a, Pred p, boolean reagentsAreAcidBase) {
String cs = c.sym;
String as = a.sym;
if (cs.equals("H") && as.equals("OH")) {
p.products.add(molecule("H2O", 0));
p.reasons.add("образуется вода (слабый электролит)");
p.goes = true;
return;
}
if (cs.equals("NH4") && as.equals("OH")) {
p.products.add(molecule("NH3", 2));
p.products.add(molecule("H2O", 0));
p.reasons.add("образуется аммиак NH₃ (газ) и вода");
p.goes = true;
return;
}
if (cs.equals("H")) {
switch (as) {
case "CO3":
p.products.add(molecule("CO2", 2));
p.products.add(molecule("H2O", 0));
p.reasons.add("угольная кислота H₂CO₃ неустойчива и распадается на CO₂↑ и H₂O");
p.goes = true;
return;
case "SO3":
p.products.add(molecule("SO2", 2));
p.products.add(molecule("H2O", 0));
p.reasons.add("сернистая кислота H₂SO₃ неустойчива и распадается на SO₂↑ и H₂O");
p.goes = true;
return;
case "S":
p.products.add(molecule("H2S", 2));
p.reasons.add("выделяется сероводород H₂S (газ)");
p.goes = true;
return;
case "SiO3":
p.products.add(molecule("H2SiO3", 1));
p.reasons.add("образуется осадок кремниевой кислоты H₂SiO₃");
p.goes = true;
return;
case "F":
case "NO2":
case "CH3COO":
case "PO4": {
Sp s = make(c, a);
s.state = 0;
p.products.add(s);
p.reasons.add("образуется слабая кислота " + Chem.pretty(s.f));
p.goes = true;
return;
}
default: {
Sp s = make(c, a);
s.diss = true;
p.products.add(s);
return;
}
}
}
char x = sol(c, a);
Sp s = make(c, a);
if (x == 'Р') {
s.diss = true;
p.products.add(s);
} else if (x == '—') {
// полный гидролиз: гидроксид + продукты разложения кислоты
Ion oh = ion(ANS, "OH", 1);
Sp h = make(c, oh);
h.state = 1;
p.products.add(h);
if (as.equals("CO3")) {
p.products.add(molecule("CO2", 2));
} else if (as.equals("SO3")) {
p.products.add(molecule("SO2", 2));
} else if (as.equals("S")) {
p.products.add(molecule("H2S", 2));
} else {
Sp acid = make(ion(CATS, "H", 1), a);
acid.state = 1;
p.products.add(acid);
}
p.needWater = true;
p.reasons.add("соль " + Chem.pretty(s.f) + " необратимо гидролизуется: " + Chem.pretty(h.f) + "↓ и "
+ (as.equals("S") ? "H₂S↑" : as.equals("CO3") ? "CO₂↑" : as.equals("SO3") ? "SO₂↑" : "кислота"));
p.goes = true;
} else {
s.state = 1;
p.products.add(s);
p.reasons.add("образуется осадок " + Chem.pretty(s.f) + (x == 'М' ? " (малорастворимое вещество)" : " (нерастворимое вещество)"));
p.goes = true;
}
}
private static Pred predict(Sp a, Sp b) {
Pred p = new Pred();
// реагент должен быть растворим, кроме случая с кислотой
char xa = a.water ? 'Н' : sol(a.c, a.a);
char xb = b.water ? 'Н' : sol(b.c, b.a);
boolean acidA = a.c.sym.equals("H");
boolean acidB = b.c.sym.equals("H");
if (a.c.sym.equals("NH4") && a.a.sym.equals("OH")) xa = 'Р';
if (b.c.sym.equals("NH4") && b.a.sym.equals("OH")) xb = 'Р';
if (acidA && acidB) {
p.reasons.add("две кислоты между собой не реагируют");
return p;
}
boolean solA = xa == 'Р' || xa == 'М';
boolean solB = xb == 'Р' || xb == 'М';
if ((!solA && !acidB) || (!solB && !acidA)) {
p.reasons.add("одно из веществ нерастворимо, а обменные реакции идут в растворе (если это не реакция с кислотой)");
return p;
}
Ion c1 = a.c, a1 = b.a, c2 = b.c, a2 = a.a;
if (c1 == c2 || a1 == a2) {
p.reasons.add("у веществ общий ион, обмена не происходит");
return p;
}
Pred q = new Pred();
pairProducts(c1, a1, q, false);
pairProducts(c2, a2, q, false);
if (!q.goes) {
q.reasons.add("продукты " + Chem.pretty(make(c1, a1).f) + " и " + Chem.pretty(make(c2, a2).f)
+ " растворимы и остаются в растворе в виде ионов — признаков реакции (осадок, газ, вода) нет");
}
return q;
}
// ---------------------------------------------------------------- вывод
private static String arrow(Sp s) {
return s.state == 1 ? "↓" : s.state == 2 ? "↑" : "";
}
private static String coefStr(BigInteger k) {
return k.equals(BigInteger.ONE) ? "" : k.toString();
}
private static String coefStr(long k) {
return k == 1 ? "" : Long.toString(k);
}
private static final class Term {
final String key; // для ионов: show(), для молекул: f
final boolean isIon;
final String text;
long n;
Term(String key, boolean isIon, String text, long n) {
this.key = key;
this.isIon = isIon;
this.text = text;
this.n = n;
}
}
private static void addTerm(List<Term> list, String key, boolean isIon, String text, long n) {
for (Term t : list) {
if (t.isIon && isIon && t.key.equals(key)) {
t.n += n;
return;
}
}
list.add(new Term(key, isIon, text, n));
}
private static void expand(List<Term> out, Sp s, long k) {
if (s.diss) {
addTerm(out, s.c.show(), true, s.c.show(), k * s.nc);
addTerm(out, s.a.show(), true, s.a.show(), k * s.na);
} else {
out.add(new Term(s.f + arrow(s), false, Chem.pretty(s.f) + arrow(s), k));
}
}
private static String join(List<Term> list) {
StringBuilder sb = new StringBuilder();
for (Term t : list) {
if (t.n <= 0) continue;
if (sb.length() > 0) sb.append(" + ");
sb.append(coefStr(t.n)).append(t.text);
}
return sb.toString();
}
/** Строит решение для списков веществ слева и справа. */
private static Result build(List<Sp> left, List<Sp> right, List<String> reasons, boolean predicted) {
List<String> forms = new ArrayList<>();
for (Sp s : left) forms.add(s.f);
for (Sp s : right) forms.add(s.f);
BigInteger[] k;
try {
k = Chem.coefficients(forms, left.size());
} catch (IllegalArgumentException e) {
return Result.err("Не удалось уравнять реакцию: " + e.getMessage());
}
Result r = new Result("chem");
StringBuilder mu = new StringBuilder();
for (int i = 0; i < forms.size(); i++) {
Sp s = i < left.size() ? left.get(i) : right.get(i - left.size());
if (i == left.size()) mu.append(" → ");
else if (i > 0) mu.append(" + ");
mu.append(coefStr(k[i])).append(Chem.pretty(s.f)).append(i >= left.size() ? arrow(s) : "");
}
r.step("1) Молекулярное уравнение (МУ):");
r.step("   " + mu);
for (String why : reasons) r.step("   Реакция идёт: " + why + ".");
List<Term> pl = new ArrayList<>();
List<Term> pr = new ArrayList<>();
for (int i = 0; i < left.size(); i++) expand(pl, left.get(i), k[i].longValue());
for (int i = 0; i < right.size(); i++) expand(pr, right.get(i), k[left.size() + i].longValue());
r.step("2) Полное ионное уравнение (ПИУ) — сильные электролиты записываем ионами, осадки, газы и воду — молекулами:");
r.step("   " + join(pl) + " → " + join(pr));
// сокращение одинаковых ионов
List<String> spectators = new ArrayList<>();
for (Term a : pl) {
if (!a.isIon) continue;
for (Term b : pr) {
if (b.isIon && a.key.equals(b.key)) {
long m = Math.min(a.n, b.n);
if (m > 0) {
a.n -= m;
b.n -= m;
if (!spectators.contains(a.key)) spectators.add(a.key);
}
}
}
}
// одинаковые молекулы тоже сокращаем (например вода справа и слева)
for (Term a : pl) {
if (a.isIon) continue;
for (Term b : pr) {
if (!b.isIon && a.key.equals(b.key) && a.n > 0 && b.n > 0) {
long m = Math.min(a.n, b.n);
a.n -= m;
b.n -= m;
}
}
}
long g = 0;
for (Term t : pl) if (t.n > 0) g = g == 0 ? t.n : BigInteger.valueOf(g).gcd(BigInteger.valueOf(t.n)).longValue();
for (Term t : pr) if (t.n > 0) g = g == 0 ? t.n : BigInteger.valueOf(g).gcd(BigInteger.valueOf(t.n)).longValue();
boolean empty = g == 0;
if (!empty && g > 1) {
for (Term t : pl) t.n /= g;
for (Term t : pr) t.n /= g;
}
StringBuilder obs = new StringBuilder();
for (String s : spectators) {
if (obs.length() > 0) obs.append(", ");
obs.append(s);
}
if (empty) {
r.step("3) Все ионы одинаковы слева и справа — после сокращения ничего не остаётся: реакция фактически не идёт.");
return r.ans("реакция не идёт");
}
r.step("3) Сокращённое ионное уравнение (СИУ)" + (obs.length() > 0
? " — сокращаем ионы, которые не изменились (ионы-наблюдатели): " + obs + ":" : ":"));
String net = join(pl) + " → " + join(pr);
r.step("   " + net);
return r.ans(net);
}
// --------------------------------------------------------------- разбор ввода
private static boolean noMeaning(String t) {
return t == null || t.trim().isEmpty() || t.trim().equals("?");
}
/**
* Реакции ионного обмена. Принимает «BaCl2 + Na2SO4», «BaCl2 + Na2SO4 = ?» или полное уравнение.
* Возвращает null, если ввод не похож на реакцию ионного обмена.
*/
public static Result solve(String raw, String low) {
String t = raw.replace("→", "=").replace("->", "=").replace("=>", "=").replace("⟶", "=").replace("⇒", "=");
t = t.replaceAll("(?iu)(?<!\\p{L})(?:реакци\\S*|ионн\\S*|уравнени\\S*|молекулярн\\S*|полн\\S*|сокращ\\S*|"
+ "пиу|сиу|му|напиши\\S*|составь\\S*|запиши\\S*|дано|между|обмена?|и|для)(?!\\p{L})", " ");
t = t.replace(":", " ").replace(",", " ").replace(";", " ").trim();
t = t.replaceAll("\\s+", " ");
if (t.isEmpty()) return null;
String[] sides = t.split("=", -1);
if (sides.length > 2) return null;
String lhs = sides[0].trim();
String rhs = sides.length == 2 ? sides[1].trim() : "";
if (lhs.isEmpty()) return null;
String[] lt = lhs.split("\\s*\\+\\s*");
List<Sp> left = new ArrayList<>();
for (String tok : lt) {
Sp s = species(tok);
if (s == null) return null;
left.add(s);
}
if (left.size() < 2) return null;
boolean anyIon = false;
for (Sp s : left) if (s.ionic && !s.water) anyIon = true;
if (!anyIon) return null;
for (Sp s : left) s.diss = dissociates(s, true);
if (noMeaning(rhs)) {
// предсказание продуктов
if (left.size() != 2 || !left.get(0).ionic || !left.get(1).ionic || left.get(0).water || left.get(1).water)
return null;
Sp a = left.get(0);
Sp b = left.get(1);
Pred p = predict(a, b);
if (!p.goes) {
Result r = new Result("chem");
r.step("Пробуем обмен ионами: " + Chem.pretty(a.f) + " + " + Chem.pretty(b.f));
for (String why : p.reasons) r.step(why.substring(0, 1).toUpperCase() + why.substring(1) + ".");
return r.ans("реакция не идёт");
}
List<Sp> leftL = new ArrayList<>(left);
if (p.needWater) leftL.add(molecule("H2O", 0));
return build(leftL, p.products, p.reasons, true);
}
String[] rt = rhs.split("\\s*\\+\\s*");
List<Sp> right = new ArrayList<>();
List<String> reasons = new ArrayList<>();
for (String tok : rt) {
Sp s = species(tok);
if (s == null) return null;
if (s.ionic && !s.water) {
char x = sol(s.c, s.a);
if (s.c.sym.equals("H") && !s.diss) {
s.diss = strongAnion(s.a);
}
if (s.c.sym.equals("H")) {
s.state = s.a.sym.equals("SiO3") ? 1 : 0;
} else if (s.c.sym.equals("NH4") && s.a.sym.equals("OH")) {
s.state = 0;
} else if (x == 'Р') {
s.diss = true;
} else if (x == 'М' || x == 'Н') {
s.state = 1;
} else {
s.state = 0;
}
if (s.c.sym.equals("H") && strongAnion(s.a)) s.diss = true;
} else if (GASES.contains(s.f)) {
s.state = 2;
}
right.add(s);
}
if (!anyDissociates(left)) return null;
return build(left, right, reasons, false);
}
private static boolean anyDissociates(List<Sp> l) {
for (Sp s : l) if (s.diss) return true;
return false;
}
}
