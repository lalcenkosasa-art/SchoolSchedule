package com.sasha.schedule;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
public final class Geo {
private Geo() {}
public static final class Out {
public String task = "";
public final List<String> dado = new ArrayList<>();
public String find = "";
public final List<String> steps = new ArrayList<>();
public String answer = "";
public String fig = "";
public boolean error = false;
}
private static final double EPS = 1e-9;
private static final class St {
double[] s = {Double.NaN, Double.NaN, Double.NaN};
double[] a = {Double.NaN, Double.NaN, Double.NaN};
final List<String> steps = new ArrayList<>();
String err = null;
String note = "";
St copy() {
St c = new St();
c.s = s.clone();
c.a = a.clone();
c.steps.addAll(steps);
return c;
}
}
private static String[] N = {"A", "B", "C"};
private static int right = -1;
private static String f(double x) {
if (Math.abs(x - Math.rint(x)) < 5e-10) return String.valueOf((long) Math.rint(x));
String t = String.format(Locale.US, "%.2f", x);
if (t.indexOf('.') >= 0) {
while (t.endsWith("0")) t = t.substring(0, t.length() - 1);
if (t.endsWith(".")) t = t.substring(0, t.length() - 1);
}
if (t.equals("0") || t.equals("-0")) t = String.format(Locale.US, "%.3f", x);
return t.replace('.', ',');
}
private static String f4(double x) {
String t = String.format(Locale.US, "%.4f", x);
while (t.endsWith("0")) t = t.substring(0, t.length() - 1);
if (t.endsWith(".")) t = t.substring(0, t.length() - 1);
return t.replace('.', ',');
}
private static String deg(double x) {
return f(x) + "°";
}
private static String side(int i) {
int j = (i + 1) % 3, k = (i + 2) % 3;
return j < k ? N[j] + N[k] : N[k] + N[j];
}
private static boolean known(double x) {
return !Double.isNaN(x);
}
private static double rad(double d) {
return Math.toRadians(d);
}
private static final String HOMO = "АВСЕКМНОРТХ";
private static final String LAT = "ABCEKMHOPTX";
private static String latin(String t) {
StringBuilder sb = new StringBuilder();
for (char ch : t.toCharArray()) {
int k = HOMO.indexOf(ch);
sb.append(k >= 0 ? LAT.charAt(k) : ch);
}
return sb.toString();
}
private static String normalize(String raw) {
String t = raw.replace('\n', ' ').replace(' ', ' ');
t = t.replace("△", " треугольник ").replace("∆", " треугольник ").replace("Δ", " треугольник ");
t = t.replace('−', '-').replace('–', '-').replace('—', '-');
Matcher m = Pattern.compile("(?<![\\p{L}])([АВСЕКМНОРТХ]{2,3})(?![\\p{L}])").matcher(t);
StringBuffer sb = new StringBuffer();
while (m.find()) m.appendReplacement(sb, latin(m.group(1)));
m.appendTail(sb);
t = sb.toString();
m = Pattern.compile("(?<![\\p{L}])([АВСЕКМНОРТХ])(?=\\s*(?:=|°|" + ci("равен|равна") + "))").matcher(t);
sb = new StringBuffer();
while (m.find()) m.appendReplacement(sb, latin(m.group(1)));
m.appendTail(sb);
t = sb.toString();
m = Pattern.compile("(" + ci("угол|∠|вершин[а-я]*|углы") + "\\s*)([АВСЕКМНОРТХ])(?![\\p{L}])").matcher(t);
sb = new StringBuffer();
while (m.find()) m.appendReplacement(sb, Matcher.quoteReplacement(m.group(1) + latin(m.group(2))));
m.appendTail(sb);
return sb.toString();
}
private static String ci(String w) {
StringBuilder sb = new StringBuilder("(?:");
boolean br = false;
for (char ch : w.toCharArray()) {
if (ch == '[') br = true;
if (br || !Character.isLetter(ch)) {
sb.append(ch);
if (ch == ']') br = false;
continue;
}
char lo = Character.toLowerCase(ch), up = Character.toUpperCase(ch);
sb.append('[').append(lo).append(up).append(']');
}
return sb.append(')').toString();
}
private static double num(String s) {
return Double.parseDouble(s.replace(',', '.'));
}
private static final String NUM = "([0-9]+(?:[.,][0-9]+)?)";
private static int idx(char ch) {
for (int i = 0; i < 3; i++) if (N[i].charAt(0) == ch) return i;
return -1;
}
private static int sideIdx(String xy) {
if (xy.length() != 2) return -1;
int p = idx(xy.charAt(0)), q = idx(xy.charAt(1));
if (p < 0 || q < 0 || p == q) return -1;
return 3 - p - q;
}
public static Out solve(String raw) {
String t = normalize(raw);
String low = t.toLowerCase(Locale.ROOT);
if (!low.contains("треугольник") && !Pattern.compile("(?<![A-Za-z])[A-Z]{2}\\s*=").matcher(t).find()
&& !low.contains("катет") && !low.contains("гипотенуз")) return null;
N = new String[]{"A", "B", "C"};
Matcher nm = Pattern.compile("" + ci("треугольник[а-я]*") + "\\s*([A-Z])([A-Z])([A-Z])").matcher(t);
if (nm.find()) {
N = new String[]{nm.group(1), nm.group(2), nm.group(3)};
} else {
java.util.TreeSet<Character> set = new java.util.TreeSet<>();
Matcher mm = Pattern.compile("(?<![A-Za-z])([A-Z]{2,3})(?![A-Za-z])").matcher(t);
while (mm.find()) for (char ch : mm.group(1).toCharArray()) set.add(ch);
if (set.size() == 3) {
int k = 0;
for (char ch : set) N[k++] = String.valueOf(ch);
}
}
if (N[0].equals(N[1]) || N[1].equals(N[2]) || N[0].equals(N[2])) N = new String[]{"A", "B", "C"};
St st = new St();
right = -1;
double legs1 = Double.NaN, legs2 = Double.NaN, hyp = Double.NaN;
Matcher rm = Pattern.compile("" + ci("прямой угол") + "\\s*(?:" + ci("при вершине|в вершине") + ")?\\s*([A-Z])?").matcher(t);
if (rm.find() && rm.group(1) != null && idx(rm.group(1).charAt(0)) >= 0) right = idx(rm.group(1).charAt(0));
boolean rectWord = low.contains("прямоугольн");
Matcher sm = Pattern.compile("((?:[A-Z]{2}\\s*(?:=|" + ci("равн[а-я]*") + ")\\s*)+)" + NUM + "(?![0-9]*\\s*(?:°|" + ci("град") + "))").matcher(t);
while (sm.find()) {
double v = num(sm.group(2));
Matcher one = Pattern.compile("([A-Z]{2})").matcher(sm.group(1));
while (one.find()) {
int i = sideIdx(one.group(1));
if (i >= 0) st.s[i] = v;
}
}
Matcher am = Pattern.compile("(?:" + ci("угол|∠") + "\\s*)([A-Z]{1,3})\\s*(?:=|" + ci("равен|равна") + ")?\\s*" + NUM + "\\s*(?:°|" + ci("град") + ")?").matcher(t);
while (am.find()) {
String v = am.group(1);
int i = v.length() == 1 ? idx(v.charAt(0)) : (v.length() == 3 ? idx(v.charAt(1)) : -1);
if (i >= 0) st.a[i] = num(am.group(2));
}
Matcher am2 = Pattern.compile("(?<![A-Za-z])([A-Z])\\s*=\\s*" + NUM + "\\s*°").matcher(t);
while (am2.find()) {
int i = idx(am2.group(1).charAt(0));
if (i >= 0) st.a[i] = num(am2.group(2));
}
Matcher km = Pattern.compile("" + ci("катет[а-я]*") + "\\s*" + NUM + "\\s*(?:" + ci("и|,|на") + ")\\s*" + NUM).matcher(t);
if (km.find()) { legs1 = num(km.group(1)); legs2 = num(km.group(2)); rectWord = true; }
Matcher hm = Pattern.compile("" + ci("гипотенуз[а-я]*") + "\\s*(?:=|" + ci("равн[а-я]*") + ")?\\s*" + NUM).matcher(t);
if (hm.find()) { hyp = num(hm.group(1)); rectWord = true; }
Matcher km1 = Pattern.compile("" + ci("катет") + "\\s*(?:=|" + ci("равен|равна") + ")?\\s*" + NUM).matcher(t);
if (Double.isNaN(legs1) && km1.find()) { legs1 = num(km1.group(1)); rectWord = true; }
if (low.contains("равносторонн")) {
Matcher e = Pattern.compile("" + ci("сторон[а-я]*") + "\\s*(?:=|" + ci("равн[а-я]*") + ")?\\s*" + NUM).matcher(t);
double v = Double.NaN;
if (e.find()) v = num(e.group(1));
else {
for (int i = 0; i < 3; i++) if (known(st.s[i])) v = st.s[i];
}
if (known(v)) { for (int i = 0; i < 3; i++) { st.s[i] = v; st.a[i] = 60; } }
}
if (right < 0 && (rectWord)) {
for (int i = 0; i < 3; i++) if (known(st.a[i]) && Math.abs(st.a[i] - 90) < EPS) right = i;
if (right < 0) right = 2;
}
if (right < 0) for (int i = 0; i < 3; i++) if (known(st.a[i]) && Math.abs(st.a[i] - 90) < EPS) right = i;
if (right >= 0) st.a[right] = 90;
if (right >= 0) {
int o1 = (right + 1) % 3, o2 = (right + 2) % 3;
if (known(hyp)) st.s[right] = hyp;
if (known(legs1)) {
int lo = Math.min(o1, o2), hi = Math.max(o1, o2);
if (!known(st.s[lo])) st.s[lo] = legs1;
if (known(legs2) && !known(st.s[hi])) st.s[hi] = legs2;
if (!known(legs2) && known(st.s[lo]) && st.s[lo] != legs1 && !known(st.s[hi])) st.s[hi] = legs1;
}
}
String target = "all";
Matcher fm = Pattern.compile("" + ci("найти|найдите|найди|вычислите|определите|чему равн[а-я]*|найти") + "\\s*(.*)$").matcher(t);
String rest = "";
if (fm.find()) rest = fm.group(1);
String rl = rest.toLowerCase(Locale.ROOT);
int tIdx = -1;
if (rl.contains("площад")) target = "area";
else if (rl.contains("периметр")) target = "perim";
else if (rl.contains("описанн")) target = "R";
else if (rl.contains("вписанн")) target = "r";
else if (rl.contains("высот") || rl.contains("медиан") || rl.contains("биссектрис")) {
Out e = new Out();
e.error = true;
e.answer = "Высоты, медианы и биссектрисы пока не умею. Могу найти стороны, углы, площадь, периметр, радиусы окружностей.";
return e;
} else if (rl.contains("гипотенуз") && right >= 0) { target = "side"; tIdx = right; }
else if (rl.contains("катет") && right >= 0) {
target = "side";
int o1 = (right + 1) % 3, o2 = (right + 2) % 3;
tIdx = !known(st.s[o1]) ? o1 : o2;
} else {
Matcher am3 = Pattern.compile("(?:" + ci("угол|∠") + "\\s*)([A-Z]{1,3})").matcher(rest);
Matcher sm3 = Pattern.compile("(?<![A-Za-z])([A-Z]{2})(?![A-Za-z])").matcher(rest);
if (am3.find()) {
String v = am3.group(1);
int i = v.length() == 1 ? idx(v.charAt(0)) : (v.length() == 3 ? idx(v.charAt(1)) : -1);
if (i >= 0) { target = "angle"; tIdx = i; }
} else if (sm3.find()) {
int i = sideIdx(sm3.group(1));
if (i >= 0) { target = "side"; tIdx = i; }
}
}
return finish(raw.trim(), st, target, tIdx);
}
public static Out solveData(String[] names, double[] sides, double[] angles, int rightIdx, String target, int tIdx, String task) {
N = new String[]{names[0], names[1], names[2]};
right = rightIdx;
St st = new St();
for (int i = 0; i < 3; i++) { st.s[i] = sides[i]; st.a[i] = angles[i]; }
if (right >= 0) st.a[right] = 90;
return finish(task, st, target, tIdx);
}
private static Out finish(String task, St st, String target, int tIdx) {
Out out = new Out();
out.task = task;
out.dado.add("△" + N[0] + N[1] + N[2]);
if (right >= 0) out.dado.add("∠" + N[right] + " = 90°");
for (int i = 0; i < 3; i++) if (known(st.s[i])) out.dado.add(side(i) + " = " + f(st.s[i]));
for (int i = 0; i < 3; i++) if (known(st.a[i]) && i != right) out.dado.add("∠" + N[i] + " = " + deg(st.a[i]));
boolean knownTarget = false;
if (target.equals("side")) knownTarget = known(st.s[tIdx]);
if (target.equals("angle")) knownTarget = known(st.a[tIdx]);
boolean[] given = new boolean[6];
for (int i = 0; i < 3; i++) { given[i] = known(st.s[i]); given[3 + i] = known(st.a[i]); }
List<St> sols = new ArrayList<>();
St start = st.copy();
if (right >= 0) solveRight(start, sols); else solveGeneral(start, sols);
if (sols.isEmpty()) {
out.error = true;
out.find = findText(target, tIdx);
out.answer = start.err != null ? start.err : "Данных не хватает: нужно знать три величины (хотя бы одну сторону), например две стороны и угол.";
return out;
}
St main = sols.get(0);
for (int i = 0; i < 3; i++) if (!known(main.s[i]) || !known(main.a[i])) {
out.error = true;
out.find = findText(target, tIdx);
out.answer = "Данных не хватает: нужно знать три величины (хотя бы одну сторону), например две стороны и угол.";
return out;
}
out.find = findText(target, tIdx);
boolean direct = (target.equals("perim") && given[0] && given[1] && given[2])
|| (target.equals("area") && right < 0 && given[0] && given[1] && given[2])
|| (target.equals("area") && right >= 0 && given[(right + 1) % 3] && given[(right + 2) % 3]);
if (!direct) out.steps.addAll(main.steps);
out.answer = answer(main, target, tIdx, out.steps);
if (sols.size() > 1) {
St alt = sols.get(1);
out.steps.add("Есть и второй треугольник (тот же синус даёт и тупой угол): " + alt.note + ".");
List<String> tmp = new ArrayList<>();
out.answer += "  (или " + answer(alt, target, tIdx, tmp) + " во втором случае)";
}
String[] sl = new String[3], al = new String[3];
for (int i = 0; i < 3; i++) {
sl[i] = given[i] ? f(st.s[i]) : "";
al[i] = (given[3 + i] && i != right) ? deg(st.a[i]) : "";
}
if (target.equals("side") && !given[tIdx]) sl[tIdx] = "?";
if (target.equals("angle") && !given[3 + tIdx]) al[tIdx] = "?";
out.fig = figure(main, sl, al);
if (target.equals("h") || target.equals("m") || target.equals("l")) out.fig += "|" + target + "," + tIdx + "," + footName(tIdx, target) + "," + ((target.equals("h") ? "h" : target.equals("m") ? "m" : "l") + N[tIdx]);
return out;
}
private static String findText(String target, int i) {
switch (target) {
case "area": return "S△" + N[0] + N[1] + N[2] + " — ?";
case "perim": return "P△" + N[0] + N[1] + N[2] + " — ?";
case "R": return "R (описанной окружности) — ?";
case "r": return "r (вписанной окружности) — ?";
case "side": return side(i) + " — ?";
case "angle": return "∠" + N[i] + " — ?";
case "h": return "высота " + N[i] + cevFoot(i, target) + " — ?";
case "m": return "медиана " + N[i] + cevFoot(i, target) + " — ?";
case "l": return "биссектриса " + N[i] + cevFoot(i, target) + " — ?";
default: return "неизвестные стороны и углы";
}
}
private static String cevFoot(int i, String t) {
return String.valueOf(footName(i, t));
}
private static String footName(int i, String t) {
String c = t.equals("h") ? "H" : t.equals("m") ? "M" : "L";
for (int k = 0; k < 3; k++) if (N[k].equals(c)) c = "D";
return c;
}
private static String cevian(St s, String t, int i, List<String> steps) {
int j = (i + 1) % 3, k = (i + 2) % 3;
double a = s.s[i], b = s.s[j], c = s.s[k];
String foot = footName(i, t);
String nm = (t.equals("h") ? "h" : t.equals("m") ? "m" : "l") + N[i];
String nl = N[i] + foot;
double v;
if (t.equals("h")) {
double sq = 0.5 * b * c * Math.sin(rad(s.a[i]));
steps.add("Площадь: S = ½·" + side(k) + "·" + side(j) + "·sin " + N[i] + " = ½·" + f(c) + "·" + f(b) + "·" + f4(Math.sin(rad(s.a[i]))) + " = " + f(sq));
v = 2 * sq / a;
steps.add("Высота к стороне " + side(i) + ": " + nm + " = 2S : " + side(i) + " = 2·" + f(sq) + " : " + f(a) + " = " + f(v));
} else if (t.equals("m")) {
double q = 2 * b * b + 2 * c * c - a * a;
v = 0.5 * Math.sqrt(q);
steps.add("Формула медианы: " + nm + " = ½·√(2·" + side(j) + "² + 2·" + side(k) + "² − " + side(i) + "²)");
steps.add(nm + " = ½·√(2·" + f(b) + "² + 2·" + f(c) + "² − " + f(a) + "²) = ½·√" + f(q) + " = " + f(v));
} else {
double q = b * c * (1 - a * a / ((b + c) * (b + c)));
v = Math.sqrt(q);
steps.add("Формула биссектрисы: " + nm + " = √(" + side(j) + "·" + side(k) + "·(1 − " + side(i) + "²:(" + side(j) + "+" + side(k) + ")²))");
steps.add(nm + " = √(" + f(b) + "·" + f(c) + "·(1 − " + f(a) + "²:(" + f(b) + "+" + f(c) + ")²)) = √" + f(q) + " = " + f(v));
}
return nm + " = " + f(v);
}
private static String answer(St s, String target, int i, List<String> steps) {
double a = s.s[0], b = s.s[1], c = s.s[2];
switch (target) {
case "side": return side(i) + " = " + f(s.s[i]);
case "angle": return "∠" + N[i] + " = " + deg(s.a[i]);
case "perim": {
double p = a + b + c;
steps.add("P = " + side(0) + " + " + side(1) + " + " + side(2) + " = " + f(a) + " + " + f(b) + " + " + f(c) + " = " + f(p));
return "P = " + f(p);
}
case "h": case "m": case "l": return cevian(s, target, i, steps);
case "area": return areaStep(s, steps);
case "R": {
double r = a / (2 * Math.sin(rad(s.a[0])));
steps.add("R = " + side(0) + " : (2·sin " + N[0] + ") = " + f(a) + " : (2·" + f4(Math.sin(rad(s.a[0]))) + ") = " + f(r));
return "R = " + f(r);
}
case "r": {
double p = (a + b + c) / 2;
double sq = area(s);
steps.add("S = " + f(sq) + "; p = (" + f(a) + " + " + f(b) + " + " + f(c) + ") : 2 = " + f(p));
double r = sq / p;
steps.add("r = S : p = " + f(sq) + " : " + f(p) + " = " + f(r));
return "r = " + f(r);
}
default: {
StringBuilder sb = new StringBuilder();
for (int k = 0; k < 3; k++) sb.append(side(k)).append(" = ").append(f(s.s[k])).append("; ");
for (int k = 0; k < 3; k++) sb.append("∠").append(N[k]).append(" = ").append(deg(s.a[k])).append(k < 2 ? "; " : "");
return sb.toString();
}
}
}
private static double area(St s) {
return 0.5 * s.s[1] * s.s[2] * Math.sin(rad(s.a[0]));
}
private static String areaStep(St s, List<String> steps) {
double v;
if (right >= 0) {
int o1 = (right + 1) % 3, o2 = (right + 2) % 3;
v = 0.5 * s.s[o1] * s.s[o2];
steps.add("Площадь прямоугольного треугольника: S = ½·" + side(o1) + "·" + side(o2) + " = ½·" + f(s.s[o1]) + "·" + f(s.s[o2]) + " = " + f(v));
} else {
double a = s.s[0], b = s.s[1], c = s.s[2];
double p = (a + b + c) / 2;
v = Math.sqrt(Math.max(0, p * (p - a) * (p - b) * (p - c)));
steps.add("Формула Герона: S = √(p(p−a)(p−b)(p−c)), где a, b, c — стороны, p — полупериметр: p = (" + f(a) + " + " + f(b) + " + " + f(c) + ") : 2 = " + f(p));
steps.add("S = √(" + f(p) + "·" + f(p - a) + "·" + f(p - b) + "·" + f(p - c) + ") = " + f(v));
}
return "S = " + f(v);
}
private static void solveRight(St st, List<St> out) {
int r = right;
int p = (r + 1) % 3, q = (r + 2) % 3; // p, q — острые углы; side(p) — катет против p
double[] s = st.s, a = st.a;
int sides = 0;
for (int i = 0; i < 3; i++) if (known(s[i])) sides++;
if (known(a[p]) && !known(a[q])) {
a[q] = 90 - a[p];
st.steps.add("∠" + N[q] + " = 90° − ∠" + N[p] + " = 90° − " + deg(a[p]) + " = " + deg(a[q]));
} else if (known(a[q]) && !known(a[p])) {
a[p] = 90 - a[q];
st.steps.add("∠" + N[p] + " = 90° − ∠" + N[q] + " = 90° − " + deg(a[q]) + " = " + deg(a[p]));
}
if (known(a[p]) && (a[p] <= 0 || a[p] >= 90)) { st.err = "Острый угол должен быть больше 0° и меньше 90°."; return; }
if (sides >= 2) {
if (!known(s[r])) {
s[r] = Math.hypot(s[p], s[q]);
st.steps.add("По теореме Пифагора: " + side(r) + "² = " + side(p) + "² + " + side(q) + "² = " + f(s[p]) + "² + " + f(s[q]) + "² = " + f(s[p] * s[p] + s[q] * s[q]));
st.steps.add(side(r) + " = √" + f(s[p] * s[p] + s[q] * s[q]) + " = " + f(s[r]));
} else {
int u = known(s[p]) ? q : p, k = known(s[p]) ? p : q;
if (s[k] >= s[r]) { st.err = "Катет не может быть больше или равен гипотенузе (" + side(k) + " = " + f(s[k]) + ", " + side(r) + " = " + f(s[r]) + ")."; return; }
s[u] = Math.sqrt(s[r] * s[r] - s[k] * s[k]);
st.steps.add("По теореме Пифагора: " + side(u) + "² = " + side(r) + "² − " + side(k) + "² = " + f(s[r]) + "² − " + f(s[k]) + "² = " + f(s[r] * s[r] - s[k] * s[k]));
st.steps.add(side(u) + " = √" + f(s[r] * s[r] - s[k] * s[k]) + " = " + f(s[u]));
}
if (!known(a[p])) {
double v = s[p] / s[r];
a[p] = Math.toDegrees(Math.asin(v));
st.steps.add("sin " + N[p] + " = " + side(p) + " : " + side(r) + " = " + f(s[p]) + " : " + f(s[r]) + " = " + f4(v) + ", поэтому ∠" + N[p] + " ≈ " + deg(a[p]));
}
if (!known(a[q])) {
a[q] = 90 - a[p];
st.steps.add("∠" + N[q] + " = 90° − " + deg(a[p]) + " = " + deg(a[q]));
}
out.add(st);
return;
}
if (sides == 1 && known(a[p])) {
double A = a[p];
if (known(s[p])) {
s[r] = s[p] / Math.sin(rad(A));
st.steps.add("sin " + N[p] + " = " + side(p) + " : " + side(r) + ", отсюда " + side(r) + " = " + side(p) + " : sin " + N[p] + " = " + f(s[p]) + " : " + f4(Math.sin(rad(A))) + " = " + f(s[r]));
s[q] = s[p] / Math.tan(rad(A));
st.steps.add("tg " + N[p] + " = " + side(p) + " : " + side(q) + ", отсюда " + side(q) + " = " + side(p) + " : tg " + N[p] + " = " + f(s[p]) + " : " + f4(Math.tan(rad(A))) + " = " + f(s[q]));
} else if (known(s[q])) {
s[r] = s[q] / Math.cos(rad(A));
st.steps.add("cos " + N[p] + " = " + side(q) + " : " + side(r) + ", отсюда " + side(r) + " = " + side(q) + " : cos " + N[p] + " = " + f(s[q]) + " : " + f4(Math.cos(rad(A))) + " = " + f(s[r]));
s[p] = s[q] * Math.tan(rad(A));
st.steps.add("tg " + N[p] + " = " + side(p) + " : " + side(q) + ", отсюда " + side(p) + " = " + side(q) + "·tg " + N[p] + " = " + f(s[q]) + "·" + f4(Math.tan(rad(A))) + " = " + f(s[p]));
} else {
s[p] = s[r] * Math.sin(rad(A));
st.steps.add("sin " + N[p] + " = " + side(p) + " : " + side(r) + ", отсюда " + side(p) + " = " + side(r) + "·sin " + N[p] + " = " + f(s[r]) + "·" + f4(Math.sin(rad(A))) + " = " + f(s[p]));
s[q] = s[r] * Math.cos(rad(A));
st.steps.add("cos " + N[p] + " = " + side(q) + " : " + side(r) + ", отсюда " + side(q) + " = " + side(r) + "·cos " + N[p] + " = " + f(s[r]) + "·" + f4(Math.cos(rad(A))) + " = " + f(s[q]));
}
out.add(st);
}
}
private static void solveGeneral(St st, List<St> out) {
double[] s = st.s, a = st.a;
for (int i = 0; i < 3; i++) {
if (known(a[i]) && (a[i] <= 0 || a[i] >= 180)) { st.err = "Угол треугольника должен быть больше 0° и меньше 180°."; return; }
}
int nA = 0, nS = 0;
for (int i = 0; i < 3; i++) { if (known(a[i])) nA++; if (known(s[i])) nS++; }
if (nA == 2) {
int u = !known(a[0]) ? 0 : (!known(a[1]) ? 1 : 2);
int x = (u + 1) % 3, y = (u + 2) % 3;
a[u] = 180 - a[x] - a[y];
st.steps.add("Сумма углов треугольника 180°: ∠" + N[u] + " = 180° − ∠" + N[x] + " − ∠" + N[y] + " = 180° − " + deg(a[x]) + " − " + deg(a[y]) + " = " + deg(a[u]));
if (a[u] <= 0) { st.err = "Сумма двух углов уже не меньше 180°, такого треугольника нет."; return; }
nA = 3;
}
if (nS == 0) { st.err = "Нужна хотя бы одна сторона."; return; }
if (nA == 3) {
if (Math.abs(a[0] + a[1] + a[2] - 180) > 1e-6) { st.err = "Сумма углов должна быть 180°, а тут " + deg(a[0] + a[1] + a[2]) + "."; return; }
int k = -1;
for (int i = 0; i < 3; i++) if (known(s[i])) k = i;
for (int i = 0; i < 3; i++) {
if (known(s[i])) continue;
s[i] = s[k] * Math.sin(rad(a[i])) / Math.sin(rad(a[k]));
st.steps.add("По теореме синусов: " + side(i) + " : sin " + N[i] + " = " + side(k) + " : sin " + N[k] + ", отсюда " + side(i) + " = " + f(s[k]) + "·" + f4(Math.sin(rad(a[i]))) + " : " + f4(Math.sin(rad(a[k]))) + " = " + f(s[i]));
}
out.add(st);
return;
}
if (nS == 3) {
if (s[0] + s[1] >= s[2] + 1e-12 && s[0] + s[2] >= s[1] + 1e-12 && s[1] + s[2] >= s[0] + 1e-12) {
if (!(s[0] + s[1] > s[2] && s[0] + s[2] > s[1] && s[1] + s[2] > s[0])) { st.err = "Такого треугольника нет: сумма двух сторон должна быть больше третьей."; return; }
} else { st.err = "Такого треугольника нет: сумма двух сторон должна быть больше третьей (" + f(s[0]) + ", " + f(s[1]) + ", " + f(s[2]) + ")."; return; }
for (int i = 0; i < 3; i++) {
if (known(a[i])) continue;
int j = (i + 1) % 3, k = (i + 2) % 3;
double c = (s[j] * s[j] + s[k] * s[k] - s[i] * s[i]) / (2 * s[j] * s[k]);
a[i] = Math.toDegrees(Math.acos(c));
st.steps.add("По теореме косинусов: cos " + N[i] + " = (" + side(j) + "² + " + side(k) + "² − " + side(i) + "²) : (2·" + side(j) + "·" + side(k) + ") = (" + f(s[j] * s[j]) + " + " + f(s[k] * s[k]) + " − " + f(s[i] * s[i]) + ") : " + f(2 * s[j] * s[k]) + " = " + f4(c));
st.steps.add("∠" + N[i] + " ≈ " + deg(a[i]));
break;
}
finishAngles(st);
out.add(st);
return;
}
if (nS == 2 && nA == 1) {
int i = known(a[0]) ? 0 : (known(a[1]) ? 1 : 2);
int j = (i + 1) % 3, k = (i + 2) % 3;
if (known(s[j]) && known(s[k]) && !known(s[i])) {
double v = s[j] * s[j] + s[k] * s[k] - 2 * s[j] * s[k] * Math.cos(rad(a[i]));
s[i] = Math.sqrt(v);
st.steps.add("По теореме косинусов: " + side(i) + "² = " + side(j) + "² + " + side(k) + "² − 2·" + side(j) + "·" + side(k) + "·cos " + N[i] + " = " + f(s[j] * s[j]) + " + " + f(s[k] * s[k]) + " − " + f(2 * s[j] * s[k]) + "·" + f4(Math.cos(rad(a[i]))) + " = " + f(v));
st.steps.add(side(i) + " = √" + f(v) + " ≈ " + f(s[i]));
for (int m = 0; m < 3; m++) {
if (known(a[m])) continue;
int mj = (m + 1) % 3, mk = (m + 2) % 3;
double c = (s[mj] * s[mj] + s[mk] * s[mk] - s[m] * s[m]) / (2 * s[mj] * s[mk]);
a[m] = Math.toDegrees(Math.acos(c));
st.steps.add("cos " + N[m] + " = (" + side(mj) + "² + " + side(mk) + "² − " + side(m) + "²) : (2·" + side(mj) + "·" + side(mk) + ") = (" + f(s[mj] * s[mj]) + " + " + f(s[mk] * s[mk]) + " − " + f(s[m] * s[m]) + ") : " + f(2 * s[mj] * s[mk]) + " = " + f4(c) + ", ∠" + N[m] + " ≈ " + deg(a[m]));
break;
}
finishAngles(st);
out.add(st);
return;
}
int ks = known(s[i]) ? i : -1;
if (ks < 0) { st.err = "Не хватает данных."; return; }
int other = known(s[j]) ? j : k;
int third = other == j ? k : j;
double x = s[other] * Math.sin(rad(a[i])) / s[i];
if (x > 1 + 1e-9) {
st.err = "Такого треугольника нет: sin " + N[other] + " = " + f(s[other]) + "·sin " + N[i] + " : " + f(s[i]) + " = " + f4(x) + " — это больше 1.";
return;
}
double x1 = Math.toDegrees(Math.asin(Math.min(1.0, x)));
double[] cand = {x1, 180 - x1};
for (int ci = 0; ci < 2; ci++) {
double ang = cand[ci];
if (ci == 1 && Math.abs(x1 - 90) < 1e-9) continue;
if (a[i] + ang >= 180 - 1e-9) continue;
if (ci == 1 && s[i] >= s[other]) continue;
St b = st.copy();
b.a[other] = ang;
b.steps.add("По теореме синусов: sin " + N[other] + " = " + side(other) + "·sin " + N[i] + " : " + side(i) + " = " + f(s[other]) + "·" + f4(Math.sin(rad(a[i]))) + " : " + f(s[i]) + " = " + f4(x));
b.steps.add("∠" + N[other] + (ci == 0 ? " ≈ " : " = 180° − " + deg(x1) + " ≈ ") + deg(ang));
b.a[third] = 180 - a[i] - ang;
b.steps.add("∠" + N[third] + " = 180° − " + deg(a[i]) + " − " + deg(ang) + " = " + deg(b.a[third]));
b.s[third] = b.s[i] * Math.sin(rad(b.a[third])) / Math.sin(rad(b.a[i]));
b.steps.add("По теореме синусов: " + side(third) + " = " + side(i) + "·sin " + N[third] + " : sin " + N[i] + " = " + f(b.s[i]) + "·" + f4(Math.sin(rad(b.a[third]))) + " : " + f4(Math.sin(rad(b.a[i]))) + " = " + f(b.s[third]));
b.note = "∠" + N[other] + " = " + deg(ang) + ", ∠" + N[third] + " = " + deg(b.a[third]) + ", " + side(third) + " = " + f(b.s[third]);
out.add(b);
}
if (out.isEmpty()) st.err = "Такого треугольника нет.";
return;
}
if (nS == 1 && nA == 1) st.err = "Данных не хватает: одна сторона и один угол — мало, нужно ещё одно число.";
else st.err = "Данных не хватает: нужно знать три величины (хотя бы одну сторону), например две стороны и угол.";
}
private static void finishAngles(St st) {
double[] s = st.s, a = st.a;
int unknown = 0;
for (int i = 0; i < 3; i++) if (!known(a[i])) unknown++;
if (unknown == 0) return;
if (unknown == 2) {
int k = known(a[0]) ? 0 : (known(a[1]) ? 1 : 2);
int m = -1;
for (int i = 0; i < 3; i++) if (i != k && (m < 0 || s[i] < s[m])) m = i;
double v = s[m] * Math.sin(rad(a[k])) / s[k];
a[m] = Math.toDegrees(Math.asin(Math.min(1.0, v)));
st.steps.add("По теореме синусов: sin " + N[m] + " = " + side(m) + "·sin " + N[k] + " : " + side(k) + " = " + f(s[m]) + "·" + f4(Math.sin(rad(a[k]))) + " : " + f(s[k]) + " = " + f4(v) + ", ∠" + N[m] + " ≈ " + deg(a[m]));
}
int u = !known(a[0]) ? 0 : (!known(a[1]) ? 1 : (!known(a[2]) ? 2 : -1));
if (u >= 0) {
int x = (u + 1) % 3, y = (u + 2) % 3;
a[u] = 180 - a[x] - a[y];
st.steps.add("∠" + N[u] + " = 180° − " + deg(a[x]) + " − " + deg(a[y]) + " = " + deg(a[u]));
}
}
private static String figure(St st, String[] sl, String[] al) {
double[] s = st.s, a = st.a;
double[] px = new double[3], py = new double[3];
if (right >= 0) {
int p = (right + 1) % 3, q = (right + 2) % 3;
px[right] = 0; py[right] = 0;
px[p] = s[q]; py[p] = 0;      // катет right—p имеет длину side(q)
px[q] = 0; py[q] = s[p];      // катет right—q имеет длину side(p)
} else {
int big = 0;
for (int i = 1; i < 3; i++) if (s[i] > s[big]) big = i;
int x = (big + 1) % 3, y = (big + 2) % 3;
px[x] = 0; py[x] = 0;
px[y] = s[big]; py[y] = 0;
double len = s[y]; // сторона против y — это x—big
px[big] = len * Math.cos(rad(a[x]));
py[big] = len * Math.sin(rad(a[x]));
}
StringBuilder sb = new StringBuilder("G|");
sb.append(N[0]).append(N[1]).append(N[2]).append('|');
for (int i = 0; i < 3; i++) sb.append(String.format(Locale.US, "%.4f;%.4f", px[i], py[i])).append(i < 2 ? ";" : "");
sb.append('|');
for (int i = 0; i < 3; i++) sb.append(sl[i]).append(i < 2 ? ";" : "");
sb.append('|');
for (int i = 0; i < 3; i++) sb.append(al[i]).append(i < 2 ? ";" : "");
sb.append('|').append(right);
return sb.toString();
}
}
