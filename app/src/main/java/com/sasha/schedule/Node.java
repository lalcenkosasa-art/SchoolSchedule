package com.sasha.schedule;
import java.math.BigInteger;
import java.util.HashMap;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
public final class Node {
public static final int NUM = 0, VAR = 1, CST = 2, ADD = 3, SUB = 4, MUL = 5, DIV = 6, POW = 7,
NEG = 8, FUN = 9, FACT = 10;
public final int t;
public final Frac v;      // для NUM
public final String s;    // имя переменной, константы или функции
public final Node a;      // левый операнд или аргумент
public final Node b;      // правый операнд или второй аргумент
private Node(int t, Frac v, String s, Node a, Node b) {
this.t = t;
this.v = v;
this.s = s;
this.a = a;
this.b = b;
}
public static Node num(Frac f) {
return new Node(NUM, f, null, null, null);
}
public static Node num(long x) {
return num(Frac.of(x));
}
public static Node var(String s) {
return new Node(VAR, null, s, null, null);
}
public static Node cst(String s) {
return new Node(CST, null, s, null, null);
}
public static Node bin(int t, Node a, Node b) {
return new Node(t, null, null, a, b);
}
public static Node neg(Node a) {
return new Node(NEG, null, null, a, null);
}
public static Node fun(String name, Node a, Node b) {
return new Node(FUN, null, name, a, b);
}
public static Node fact(Node a) {
return new Node(FACT, null, null, a, null);
}
public boolean isNum() {
return t == NUM;
}
public static class ParseEx extends RuntimeException {
public ParseEx(String m) {
super(m);
}
}
public static class EvalEx extends RuntimeException {
public EvalEx(String m) {
super(m);
}
}
private static final String[] FUNCS = {
"arcsin", "arccos", "arctan", "arctg", "arcctg", "asin", "acos", "atan", "sqrt", "sin", "cos", "tan",
"tg", "ctg", "cot", "ln", "lg", "log", "abs", "exp", "gcd", "lcm", "max", "min", "mod", "sec",
"C", "A", "P"
};
public static String clean(String in) {
StringBuilder sb = new StringBuilder();
for (int i = 0; i < in.length(); i++) {
char c = in.charAt(i);
switch (c) {
case '−': case '–': case '—': sb.append('-'); break;
case '×': case '·': case '⋅': case '∙': sb.append('*'); break;
case '÷': case ':': sb.append('/'); break;
case '²': sb.append("^2"); break;
case '³': sb.append("^3"); break;
case '⁴': sb.append("^4"); break;
case '√': sb.append('√'); break;
case '{': case '[': sb.append('('); break;
case '}': case ']': sb.append(')'); break;
case 'х': case 'Х': sb.append('x'); break;
case 'у': case 'У': sb.append('y'); break;
case 'а': sb.append('a'); break;
case 'с': sb.append('c'); break;
case 'е': sb.append('e'); break;
case '＋': sb.append('+'); break;
case '\u00a0': case '\u2009': sb.append(' '); break;
default: sb.append(c);
}
}
String r = sb.toString().replace("**", "^");
return r;
}
public static Node parse(String text) {
P p = new P(clean(text));
Node n = p.expr();
p.ws();
if (p.i < p.s.length()) throw new ParseEx("лишнее: " + p.s.substring(p.i));
return n;
}
private static final class P {
final String s;
int i = 0;
int depth = 0;
boolean lastNum = false;
P(String s) {
this.s = s;
}
void ws() {
while (i < s.length() && (s.charAt(i) == ' ' || s.charAt(i) == '\t')) i++;
}
char peek() {
ws();
return i < s.length() ? s.charAt(i) : '\0';
}
Node expr() {
Node l = term();
while (true) {
char c = peek();
if (c == '+') {
i++;
l = bin(ADD, l, term());
} else if (c == '-') {
i++;
l = bin(SUB, l, term());
} else {
return l;
}
}
}
boolean startsPrimary() {
char c = peek();
if (c == '\0') return false;
return Character.isDigit(c) || Character.isLetter(c) || c == '(' || c == 'π' || c == '√' ||
(c == '.' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)));
}
Node term() {
Node l = unary();
while (true) {
char c = peek();
if (c == '*') {
i++;
l = bin(MUL, l, unary());
} else if (c == '/') {
i++;
l = bin(DIV, l, unary());
} else if (startsPrimary()) {
if (lastNum && Character.isDigit(c)) return l; // «2 3» — не умножение
l = bin(MUL, l, unary());
} else {
return l;
}
}
}
Node unary() {
char c = peek();
if (c == '-') {
i++;
return neg(unary());
}
if (c == '+') {
i++;
return unary();
}
return power();
}
Node power() {
Node base = postfix();
if (peek() == '^') {
i++;
Node e = unary();
return bin(POW, base, e);
}
return base;
}
Node postfix() {
Node n = primary();
while (true) {
if (i < s.length() && s.charAt(i) == '!') {
i++;
n = fact(n);
lastNum = false;
} else if (i < s.length() && s.charAt(i) == '°') {
i++;
n = fun("deg", n, null);
lastNum = false;
} else if (i < s.length() && s.charAt(i) == '%') {
i++;
n = bin(DIV, n, num(100));
lastNum = false;
} else {
return n;
}
}
}
Node primary() {
char c = peek();
if (c == '(') {
i++;
depth++;
Node n = expr();
if (peek() != ')') throw new ParseEx("нет закрывающей скобки");
i++;
depth--;
lastNum = false;
return n;
}
if (c == '√') {
i++;
Node arg = postfixNoPow();
lastNum = false;
return fun("sqrt", arg, null);
}
if (c == 'π') {
i++;
lastNum = false;
return cst("π");
}
if (Character.isDigit(c) || (c == '.' && i + 1 < s.length() && Character.isDigit(s.charAt(i + 1)))) {
return number();
}
if (Character.isLetter(c)) return ident();
throw new ParseEx("не понял символ «" + (c == '\0' ? "конец" : String.valueOf(c)) + "»");
}
Node postfixNoPow() {
Node n = primary();
while (i < s.length() && s.charAt(i) == '!') {
i++;
n = fact(n);
}
return n;
}
Node number() {
int st = i;
while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
if (i < s.length() && (s.charAt(i) == '.' || (s.charAt(i) == ',' && depth == 0)) &&
i + 1 < s.length() && Character.isDigit(s.charAt(i + 1))) {
i++;
while (i < s.length() && Character.isDigit(s.charAt(i))) i++;
}
String t = s.substring(st, i);
lastNum = true;
Node n = num(Frac.parse(t));
return n;
}
Node ident() {
int st = i;
String rest = s.substring(i);
String found = null;
for (String f : FUNCS) {
if (rest.startsWith(f) && (found == null || f.length() > found.length())) {
if (f.length() == 1) {
if (rest.length() > 1 && rest.charAt(1) == '(') found = f;
} else {
found = f;
}
}
}
if (found != null) {
i += found.length();
lastNum = false;
return funcCall(found);
}
char c = s.charAt(i);
i++;
lastNum = false;
if (c == 'e' && i < s.length() && s.charAt(i) == '^') return cst("e");
if (c == 'p' && i < s.length() && s.charAt(i) == 'i') {
i++;
return cst("π");
}
return var(String.valueOf(c));
}
Node funcCall(String name) {
Node expo = null;
if (peekRaw() == '^') {
i++;
expo = primary();
}
Node base = null;
if (name.equals("log")) {
if (peekRaw() == '_') {
i++;
base = primary();
}
}
Node arg;
Node second = base;
if (peek() == '(') {
i++;
depth++;
arg = expr();
if (peek() == ',') {
i++;
second = expr();
}
if (peek() != ')') throw new ParseEx("нет закрывающей скобки");
i++;
depth--;
} else {
if (!startsPrimary()) throw new ParseEx("после «" + name + "» нет аргумента");
int save = i;
arg = unaryFunArg();
if (save == i) throw new ParseEx("после «" + name + "» нет аргумента");
}
lastNum = false;
Node f = fun(canon(name), arg, second);
if (expo != null) return bin(POW, f, expo);
return f;
}
Node unaryFunArg() {
Node base = postfixNoPow();
if (peek() == '^') {
i++;
Node e = unary();
return bin(POW, base, e);
}
return base;
}
char peekRaw() {
return i < s.length() ? s.charAt(i) : '\0';
}
}
private static String canon(String f) {
switch (f) {
case "tg": return "tan";
case "cot": case "ctg": return "ctg";
case "arctg": case "arctan": case "atan": return "atan";
case "arcsin": case "asin": return "asin";
case "arccos": case "acos": return "acos";
default: return f;
}
}
public static final class V {
public final Frac f;
public final double d;
V(Frac f) {
this.f = f;
this.d = 0;
}
V(double d) {
this.f = null;
this.d = d;
}
public boolean exact() {
return f != null;
}
public double dbl() {
return f != null ? f.toDouble() : d;
}
}
public static V eval(Node n, Map<String, V> env) {
switch (n.t) {
case NUM:
return new V(n.v);
case VAR: {
V x = env == null ? null : env.get(n.s);
if (x == null) throw new EvalEx("неизвестная буква «" + n.s + "»");
return x;
}
case CST:
return new V(n.s.equals("e") ? Math.E : Math.PI);
case NEG: {
V x = eval(n.a, env);
return x.exact() ? new V(x.f.neg()) : new V(-x.d);
}
case ADD: case SUB: case MUL: case DIV: {
V x = eval(n.a, env);
V y = eval(n.b, env);
if (x.exact() && y.exact()) {
switch (n.t) {
case ADD: return new V(x.f.add(y.f));
case SUB: return new V(x.f.sub(y.f));
case MUL: return new V(x.f.mul(y.f));
default:
if (y.f.isZero()) throw new EvalEx("делить на ноль нельзя");
return new V(x.f.div(y.f));
}
}
double p = x.dbl(), q = y.dbl();
switch (n.t) {
case ADD: return new V(p + q);
case SUB: return new V(p - q);
case MUL: return new V(p * q);
default:
if (q == 0) throw new EvalEx("делить на ноль нельзя");
return new V(p / q);
}
}
case POW:
return pow(eval(n.a, env), eval(n.b, env));
case FACT: {
V x = eval(n.a, env);
if (!x.exact() || !x.f.isInt() || x.f.signum() < 0 || x.f.n.bitLength() > 12) {
throw new EvalEx("факториал есть только у целых неотрицательных чисел (до 4000)");
}
return new V(Frac.of(factorial(x.f.n.intValue())));
}
case FUN:
return call(n, env);
default:
throw new EvalEx("неизвестный узел");
}
}
public static BigInteger factorial(int n) {
BigInteger r = BigInteger.ONE;
for (int i = 2; i <= n; i++) r = r.multiply(BigInteger.valueOf(i));
return r;
}
private static V pow(V x, V y) {
if (x.exact() && y.exact()) {
Frac b = x.f, e = y.f;
if (e.isInt()) {
Integer ei = e.toIntOrNull();
if (ei == null || Math.abs(ei) > 5000) throw new EvalEx("слишком большая степень");
if (b.isZero() && ei < 0) throw new EvalEx("делить на ноль нельзя");
if ((long) b.n.bitLength() * Math.abs(ei) > 60000) throw new EvalEx("слишком большое число");
return new V(b.pow(ei));
}
Integer q = e.d.bitLength() < 20 ? e.d.intValue() : null;
Integer p = e.n.bitLength() < 20 ? e.n.intValue() : null;
if (q != null && p != null && b.signum() >= 0 && Math.abs(p) < 200) {
BigInteger rn = iroot(b.n, q);
BigInteger rd = iroot(b.d, q);
if (rn != null && rd != null) return new V(new Frac(rn, rd).pow(p));
}
if (b.signum() < 0) {
if (q != null && q % 2 == 1) {
double r = Math.pow(-b.toDouble(), e.toDouble());
return new V(-r);
}
throw new EvalEx("корень чётной степени из отрицательного числа не существует");
}
}
double p = x.dbl(), q = y.dbl();
if (p < 0 && q != Math.rint(q)) throw new EvalEx("отрицательное число в дробной степени");
if (p == 0 && q < 0) throw new EvalEx("делить на ноль нельзя");
double r = Math.pow(p, q);
if (Double.isNaN(r) || Double.isInfinite(r)) throw new EvalEx("результат слишком большой");
return new V(r);
}
public static BigInteger iroot(BigInteger x, int k) {
if (x.signum() == 0) return BigInteger.ZERO;
if (x.signum() < 0) return null;
if (k == 1) return x;
BigInteger lo = BigInteger.ONE, hi = BigInteger.ONE.shiftLeft(x.bitLength() / k + 1);
while (lo.compareTo(hi) < 0) {
BigInteger mid = lo.add(hi).shiftRight(1);
int c = mid.pow(k).compareTo(x);
if (c == 0) return mid;
if (c < 0) lo = mid.add(BigInteger.ONE);
else hi = mid;
}
return lo.pow(k).equals(x) ? lo : null;
}
private static V snap(double x) {
if (Double.isNaN(x) || Double.isInfinite(x)) throw new EvalEx("такого значения нет");
for (int q = 1; q <= 1000; q++) {
double p = x * q;
if (Math.abs(p - Math.rint(p)) < 1e-11 * Math.max(1, Math.abs(p)) && Math.abs(p) < 1e12) {
return new V(Frac.of((long) Math.rint(p), q));
}
}
return new V(x);
}
private static BigInteger needInt(V v, String what) {
if (!v.exact() || !v.f.isInt()) throw new EvalEx(what + ": нужны целые числа");
return v.f.n;
}
private static V call(Node n, Map<String, V> env) {
String f = n.s;
V x = eval(n.a, env);
V y = n.b == null ? null : eval(n.b, env);
double d = x.dbl();
switch (f) {
case "sqrt": {
if (x.exact()) {
if (x.f.signum() < 0) throw new EvalEx("корень из отрицательного числа не существует");
BigInteger rn = iroot(x.f.n, 2), rd = iroot(x.f.d, 2);
if (rn != null && rd != null) return new V(new Frac(rn, rd));
}
if (d < 0) throw new EvalEx("корень из отрицательного числа не существует");
return new V(Math.sqrt(d));
}
case "abs":
return x.exact() ? new V(x.f.abs()) : new V(Math.abs(d));
case "deg":
return new V(d * Math.PI / 180);
case "exp":
return snap(Math.exp(d));
case "sin": return snap(Math.sin(d));
case "cos": return snap(Math.cos(d));
case "tan": {
if (Math.abs(Math.cos(d)) < 1e-12) throw new EvalEx("тангенс здесь не определён");
return snap(Math.tan(d));
}
case "ctg": {
if (Math.abs(Math.sin(d)) < 1e-12) throw new EvalEx("котангенс здесь не определён");
return snap(Math.cos(d) / Math.sin(d));
}
case "sec": return snap(1 / Math.cos(d));
case "asin":
if (d < -1 || d > 1) throw new EvalEx("арксинус определён только на [-1; 1]");
return snap(Math.asin(d));
case "acos":
if (d < -1 || d > 1) throw new EvalEx("арккосинус определён только на [-1; 1]");
return snap(Math.acos(d));
case "atan": return snap(Math.atan(d));
case "ln":
if (d <= 0) throw new EvalEx("логарифм определён только для положительных чисел");
return snap(Math.log(d));
case "lg":
if (d <= 0) throw new EvalEx("логарифм определён только для положительных чисел");
return snap(Math.log10(d));
case "log": {
if (d <= 0) throw new EvalEx("логарифм определён только для положительных чисел");
if (y == null) return snap(Math.log10(d));
double b = y.dbl();
if (b <= 0 || b == 1) throw new EvalEx("основание логарифма должно быть положительным и не равно 1");
return snap(Math.log(d) / Math.log(b));
}
case "C": case "A": {
if (y == null) throw new EvalEx(f + "(n, k): нужны два числа");
BigInteger nn = needInt(x, f), kk = needInt(y, f);
if (nn.signum() < 0 || kk.signum() < 0 || kk.compareTo(nn) > 0 || nn.bitLength() > 12) {
throw new EvalEx(f + "(n, k): нужно 0 ≤ k ≤ n ≤ 4000");
}
int ni = nn.intValue(), ki = kk.intValue();
BigInteger r = BigInteger.ONE;
for (int i = 0; i < ki; i++) r = r.multiply(BigInteger.valueOf(ni - i));
if (f.equals("C")) r = r.divide(factorial(ki));
return new V(Frac.of(r));
}
case "P": {
BigInteger nn = needInt(x, f);
if (nn.signum() < 0 || nn.bitLength() > 12) throw new EvalEx("P(n): нужно 0 ≤ n ≤ 4000");
return new V(Frac.of(factorial(nn.intValue())));
}
case "gcd": case "lcm": case "max": case "min": case "mod": {
if (y == null) throw new EvalEx(f + ": нужны два числа");
if (f.equals("max")) return x.dbl() >= y.dbl() ? x : y;
if (f.equals("min")) return x.dbl() <= y.dbl() ? x : y;
BigInteger p = needInt(x, f), q = needInt(y, f);
if (f.equals("gcd")) return new V(Frac.of(p.gcd(q)));
if (f.equals("lcm")) {
if (p.signum() == 0 || q.signum() == 0) return new V(Frac.ZERO);
return new V(Frac.of(p.multiply(q).abs().divide(p.gcd(q))));
}
if (q.signum() == 0) throw new EvalEx("делить на ноль нельзя");
return new V(Frac.of(p.mod(q.abs())));
}
default:
throw new EvalEx("не знаю функцию «" + f + "»");
}
}
public static Set<String> vars(Node n) {
Set<String> r = new LinkedHashSet<>();
collect(n, r);
return r;
}
private static void collect(Node n, Set<String> r) {
if (n == null) return;
if (n.t == VAR) r.add(n.s);
collect(n.a, r);
collect(n.b, r);
}
public static boolean has(Node n, String var) {
return vars(n).contains(var);
}
public static Node subst(Node n, String var, Node repl) {
if (n == null) return null;
if (n.t == VAR) return n.s.equals(var) ? repl : n;
if (n.a == null && n.b == null) return n;
return new Node(n.t, n.v, n.s, subst(n.a, var, repl), subst(n.b, var, repl));
}
public static boolean same(Node x, Node y) {
if (x == y) return true;
if (x == null || y == null || x.t != y.t) return false;
if (x.t == NUM) return x.v.equals(y.v);
if ((x.s == null) != (y.s == null) || (x.s != null && !x.s.equals(y.s))) return false;
return same(x.a, y.a) && same(x.b, y.b);
}
public static Node simp(Node n) {
Node prev = n;
for (int k = 0; k < 6; k++) {
Node next = simp1(prev);
if (same(next, prev)) return next;
prev = next;
}
return prev;
}
private static boolean isN(Node n, long v) {
return n.t == NUM && n.v.equals(Frac.of(v));
}
private static Node simp1(Node n) {
if (n.a == null && n.b == null) return n;
Node a = n.a == null ? null : simp1(n.a);
Node b = n.b == null ? null : simp1(n.b);
switch (n.t) {
case NEG:
if (a.t == NUM) return num(a.v.neg());
if (a.t == NEG) return a.a;
return neg(a);
case ADD:
if (isN(a, 0)) return b;
if (isN(b, 0)) return a;
if (a.t == NUM && b.t == NUM) return num(a.v.add(b.v));
if (b.t == NEG) return bin(SUB, a, b.a);
if (b.t == NUM && b.v.signum() < 0) return bin(SUB, a, num(b.v.neg()));
if (a.t == NEG) return bin(SUB, b, a.a);
return bin(ADD, a, b);
case SUB:
if (isN(b, 0)) return a;
if (isN(a, 0)) return neg(b);
if (a.t == NUM && b.t == NUM) return num(a.v.sub(b.v));
if (b.t == NEG) return bin(ADD, a, b.a);
if (b.t == NUM && b.v.signum() < 0) return bin(ADD, a, num(b.v.neg()));
if (same(a, b)) return num(0);
return bin(SUB, a, b);
case MUL: {
Node pr = prodNorm(bin(MUL, a, b));
if (pr != null) return pr;
if (isN(a, 0) || isN(b, 0)) return num(0);
if (isN(a, 1)) return b;
if (isN(b, 1)) return a;
if (isN(a, -1)) return neg(b);
if (isN(b, -1)) return neg(a);
if (a.t == NUM && b.t == NUM) return num(a.v.mul(b.v));
if (a.t == NEG) return neg(bin(MUL, a.a, b));
if (b.t == NEG) return neg(bin(MUL, a, b.a));
if (b.t == NUM) return bin(MUL, b, a);
if (a.t == NUM && b.t == MUL && b.a.t == NUM) return bin(MUL, num(a.v.mul(b.a.v)), b.b);
if (a.t == MUL && a.a.t == NUM && b.t == NUM) return bin(MUL, num(a.a.v.mul(b.v)), a.b);
if (same(a, b)) return bin(POW, a, num(2));
return bin(MUL, a, b);
}
case DIV: {
Node pr = prodNorm(bin(DIV, a, b));
if (pr != null) return pr;
if (isN(b, 1)) return a;
if (isN(a, 0)) return num(0);
if (a.t == NUM && b.t == NUM && !b.v.isZero()) return num(a.v.div(b.v));
if (b.t == NUM && !b.v.isZero() && a.t == MUL && a.a.t == NUM) {
return bin(MUL, num(a.a.v.div(b.v)), a.b);
}
if (a.t == NEG) return neg(bin(DIV, a.a, b));
return bin(DIV, a, b);
}
case POW:
if (isN(b, 0)) return num(1);
if (isN(b, 1)) return a;
if (isN(a, 1)) return num(1);
if (a.t == NUM && b.t == NUM && b.v.isInt() && b.v.toIntOrNull() != null &&
Math.abs(b.v.toIntOrNull()) <= 64 && !(a.v.isZero() && b.v.signum() < 0)) {
return num(a.v.pow(b.v.toIntOrNull()));
}
return bin(POW, a, b);
case FUN:
return fun(n.s, a, b);
case FACT:
return fact(a);
default:
return n;
}
}
private static boolean prodFlatten(Node n, Frac sign, Frac[] coef, List<Node> bases, List<Frac> exps) {
switch (n.t) {
case MUL:
return prodFlatten(n.a, sign, coef, bases, exps) && prodFlatten(n.b, sign, coef, bases, exps);
case DIV:
return prodFlatten(n.a, sign, coef, bases, exps) &&
prodFlatten(n.b, sign.neg(), coef, bases, exps);
case NEG:
coef[0] = coef[0].neg();
return prodFlatten(n.a, sign, coef, bases, exps);
case NUM:
if (n.v.isZero() && sign.signum() < 0) return false;
coef[0] = sign.signum() > 0 ? coef[0].mul(n.v) : coef[0].div(n.v);
return true;
case POW:
if (n.b.t == NUM && n.a.t != NUM) {
addBase(n.a, n.b.v.mul(sign), bases, exps);
return true;
}
addBase(n, sign, bases, exps);
return true;
default:
addBase(n, sign, bases, exps);
return true;
}
}
private static void addBase(Node b, Frac e, List<Node> bases, List<Frac> exps) {
for (int i = 0; i < bases.size(); i++) {
if (same(bases.get(i), b)) {
exps.set(i, exps.get(i).add(e));
return;
}
}
bases.add(b);
exps.add(e);
}
private static Node prodNorm(Node n) {
Frac[] coef = {Frac.ONE};
List<Node> bases = new ArrayList<>();
List<Frac> exps = new ArrayList<>();
if (!prodFlatten(n, Frac.ONE, coef, bases, exps)) return null;
if (coef[0].isZero()) return num(0);
Node top = null, bot = null;
BigInteger cn = coef[0].n.abs(), cd = coef[0].d;
boolean neg = coef[0].signum() < 0;
if (!cn.equals(BigInteger.ONE)) top = num(Frac.of(cn));
if (!cd.equals(BigInteger.ONE)) bot = num(Frac.of(cd));
for (int pass = 0; pass < 2; pass++) {
for (int i = 0; i < bases.size(); i++) {
Frac e = exps.get(i);
boolean simple = bases.get(i).t == VAR || bases.get(i).t == CST;
if (e.isZero() || (pass == 0) != simple) continue;
Frac ae = e.abs();
Node f = ae.isOne() ? bases.get(i) : bin(POW, bases.get(i), num(ae));
if (e.signum() > 0) top = top == null ? f : bin(MUL, top, f);
else bot = bot == null ? f : bin(MUL, bot, f);
}
}
if (top == null) top = num(1);
Node res = bot == null ? top : bin(DIV, top, bot);
return neg ? neg(res) : res;
}
public static Node deriv(Node n, String x) {
if (!has(n, x)) return num(0);
switch (n.t) {
case VAR:
return num(1);
case NEG:
return neg(deriv(n.a, x));
case ADD:
return bin(ADD, deriv(n.a, x), deriv(n.b, x));
case SUB:
return bin(SUB, deriv(n.a, x), deriv(n.b, x));
case MUL:
return bin(ADD, bin(MUL, deriv(n.a, x), n.b), bin(MUL, n.a, deriv(n.b, x)));
case DIV:
if (!has(n.b, x)) return bin(DIV, deriv(n.a, x), n.b);
return bin(DIV,
bin(SUB, bin(MUL, deriv(n.a, x), n.b), bin(MUL, n.a, deriv(n.b, x))),
bin(POW, n.b, num(2)));
case POW: {
if (!has(n.b, x)) {
return bin(MUL, bin(MUL, n.b, bin(POW, n.a, bin(SUB, n.b, num(1)))), deriv(n.a, x));
}
if (!has(n.a, x)) {
Node lnA = n.a.t == CST && n.a.s.equals("e") ? null : fun("ln", n.a, null);
Node core = bin(MUL, n, deriv(n.b, x));
return lnA == null ? core : bin(MUL, core, lnA);
}
return bin(MUL, n, bin(ADD,
bin(MUL, deriv(n.b, x), fun("ln", n.a, null)),
bin(DIV, bin(MUL, n.b, deriv(n.a, x)), n.a)));
}
case FUN: {
Node u = n.a;
Node du = deriv(u, x);
switch (n.s) {
case "sin": return bin(MUL, fun("cos", u, null), du);
case "cos": return neg(bin(MUL, fun("sin", u, null), du));
case "tan": return bin(DIV, du, bin(POW, fun("cos", u, null), num(2)));
case "ctg": return neg(bin(DIV, du, bin(POW, fun("sin", u, null), num(2))));
case "ln": return bin(DIV, du, u);
case "lg": return bin(DIV, du, bin(MUL, u, fun("ln", num(10), null)));
case "exp": return bin(MUL, n, du);
case "sqrt": return bin(DIV, du, bin(MUL, num(2), n));
case "atan": return bin(DIV, du, bin(ADD, num(1), bin(POW, u, num(2))));
case "asin": return bin(DIV, du, fun("sqrt", bin(SUB, num(1), bin(POW, u, num(2))), null));
case "acos": return neg(bin(DIV, du, fun("sqrt", bin(SUB, num(1), bin(POW, u, num(2))), null)));
case "abs": return bin(MUL, bin(DIV, u, n), du);
case "log": {
if (n.b != null && has(n.b, x)) break;
Node base = n.b == null ? num(10) : n.b;
return bin(DIV, du, bin(MUL, u, fun("ln", base, null)));
}
default: break;
}
throw new EvalEx("производную функции «" + n.s + "» я не умею");
}
default:
throw new EvalEx("не смог найти производную");
}
}
static int prec(Node n) {
switch (n.t) {
case ADD: case SUB: return 1;
case MUL: case DIV: return 2;
case NEG: return 2;
case POW: return 4;
case NUM: return n.v.signum() < 0 || !n.v.isInt() ? 1 : 6;
default: return 6;
}
}
private static final String SUP = "⁰¹²³⁴⁵⁶⁷⁸⁹";
private static String wrapSigned(Node n, int min) {
if (n.t == NEG || (n.t == NUM && n.v.signum() < 0)) return "(" + str(n) + ")";
return wrap(n, min);
}
public static Node replace(Node n, Node target, Node repl) {
if (n == null) return null;
if (n == target) return repl;
if (n.a == null && n.b == null) return n;
Node na = replace(n.a, target, repl), nb = replace(n.b, target, repl);
if (na == n.a && nb == n.b) return n;
return new Node(n.t, n.v, n.s, na, nb);
}
private static String wrap(Node n, int min) {
String s = str(n);
return prec(n) < min ? "(" + s + ")" : s;
}
public static String str(Node n) {
switch (n.t) {
case NUM:
return n.v.toString().replace('-', '−');
case VAR:
return n.s;
case CST:
return n.s;
case NEG:
return "−" + wrap(n.a, 2);
case ADD:
return str(n.a) + " + " + wrapSigned(n.b, 1);
case SUB:
return str(n.a) + " − " + wrapSigned(n.b, 2);
case MUL: {
String l = wrap(n.a, 2);
String r = wrap(n.b, 3);
if (n.a.t == NUM && n.a.v.isInt() && n.a.v.signum() >= 0 && startsWithLetter(n.b)) return l + r;
return l + "·" + r;
}
case DIV:
return wrap(n.a, 2) + "/" + wrap(n.b, 3);
case POW: {
String base = wrap(n.a, 5);
if (n.a.t == NUM && n.a.v.isInt() && n.a.v.signum() >= 0) base = n.a.v.toString();
if (n.b.t == NUM && n.b.v.isInt() && n.b.v.signum() >= 0 && n.b.v.compareTo(Frac.of(9)) <= 0) {
return base + SUP.charAt(n.b.v.n.intValue());
}
return base + "^" + wrap(n.b, 6);
}
case FUN: {
String name = n.s.equals("tan") ? "tg" : n.s.equals("atan") ? "arctg" :
n.s.equals("asin") ? "arcsin" : n.s.equals("acos") ? "arccos" : n.s;
if (n.s.equals("abs")) return "|" + str(n.a) + "|";
if (n.s.equals("deg")) return wrap(n.a, 6) + "°";
if (n.s.equals("sqrt")) return "√" + (prec(n.a) >= 6 && n.a.t != NUM ? str(n.a) : "(" + str(n.a) + ")");
if (n.b != null) return name + "(" + str(n.a) + ", " + str(n.b) + ")";
return name + "(" + str(n.a) + ")";
}
case FACT:
return wrap(n.a, 6) + "!";
default:
return "?";
}
}
private static boolean startsWithLetter(Node n) {
switch (n.t) {
case VAR: case CST: return n.s.length() > 0 && Character.isLetter(n.s.charAt(0));
            case FUN: return true;
case POW: return startsWithLetter(n.a);
case MUL: return startsWithLetter(n.a);
default: return false;
}
}
public static boolean isConstant(Node n) {
return vars(n).isEmpty();
}
public static Map<String, V> env(Object... kv) {
Map<String, V> m = new HashMap<>();
for (int i = 0; i < kv.length; i += 2) {
Object o = kv[i + 1];
m.put((String) kv[i], o instanceof Frac ? new V((Frac) o) : new V(((Number) o).doubleValue()));
}
return m;
}
}

