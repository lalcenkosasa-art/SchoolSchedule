package com.sasha.schedule;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
/** Химия: молярная масса и уравнивание реакций. */
public final class Chem {
private static final Map<String, Double> MASS = new HashMap<>();
static {
Object[] t = {
"H", 1.008, "He", 4.0026, "Li", 6.94, "Be", 9.0122, "B", 10.81, "C", 12.011, "N", 14.007,
"O", 15.999, "F", 18.998, "Ne", 20.180, "Na", 22.990, "Mg", 24.305, "Al", 26.982, "Si", 28.085,
"P", 30.974, "S", 32.06, "Cl", 35.45, "Ar", 39.948, "K", 39.098, "Ca", 40.078, "Sc", 44.956,
"Ti", 47.867, "V", 50.942, "Cr", 51.996, "Mn", 54.938, "Fe", 55.845, "Co", 58.933, "Ni", 58.693,
"Cu", 63.546, "Zn", 65.38, "Ga", 69.723, "Ge", 72.630, "As", 74.922, "Se", 78.971, "Br", 79.904,
"Kr", 83.798, "Rb", 85.468, "Sr", 87.62, "Zr", 91.224, "Mo", 95.95, "Ag", 107.87, "Cd", 112.41,
"Sn", 118.71, "Sb", 121.76, "I", 126.90, "Xe", 131.29, "Cs", 132.91, "Ba", 137.33, "W", 183.84,
"Pt", 195.08, "Au", 196.97, "Hg", 200.59, "Pb", 207.2, "Bi", 208.98, "U", 238.03, "Ra", 226.0
};
for (int i = 0; i < t.length; i += 2) MASS.put((String) t[i], (Double) t[i + 1]);
}
public static boolean isElement(String s) {
return MASS.containsKey(s);
}
private static final class Cur {
final String s;
int i = 0;
Cur(String s) {
this.s = s;
}
}
/** Состав формулы: «Ca(OH)2» → {Ca=1, O=2, H=2}. Бросает IllegalArgumentException. */
public static Map<String, Integer> parse(String formula) {
String f = formula.replace(" ", "").replace('₂', '2').replace('₃', '3').replace('₄', '4');
f = f.replace("₁", "1").replace("₅", "5").replace("₆", "6").replace("₇", "7").replace("₈", "8").replace("₉", "9");
Map<String, Integer> total = new LinkedHashMap<>();
String[] parts = f.split("[·*.]");
for (String part : parts) {
if (part.isEmpty()) continue;
int k = 0;
int mult = 1;
while (k < part.length() && Character.isDigit(part.charAt(k))) k++;
if (k > 0 && k < part.length()) {
mult = Integer.parseInt(part.substring(0, k));
part = part.substring(k);
}
Cur c = new Cur(part);
Map<String, Integer> m = group(c, false);
if (c.i != part.length()) throw new IllegalArgumentException("лишние символы в формуле");
for (Map.Entry<String, Integer> e : m.entrySet()) {
total.merge(e.getKey(), e.getValue() * mult, Integer::sum);
}
}
if (total.isEmpty()) throw new IllegalArgumentException("пустая формула");
return total;
}
private static Map<String, Integer> group(Cur c, boolean inner) {
Map<String, Integer> m = new LinkedHashMap<>();
while (c.i < c.s.length()) {
char ch = c.s.charAt(c.i);
if (ch == '(' || ch == '[') {
c.i++;
Map<String, Integer> sub = group(c, true);
int n = number(c);
for (Map.Entry<String, Integer> e : sub.entrySet()) m.merge(e.getKey(), e.getValue() * n, Integer::sum);
} else if (ch == ')' || ch == ']') {
if (!inner) throw new IllegalArgumentException("лишняя скобка");
c.i++;
return m;
} else if (Character.isUpperCase(ch)) {
String sym = String.valueOf(ch);
c.i++;
if (c.i < c.s.length() && Character.isLowerCase(c.s.charAt(c.i))) {
String two = sym + c.s.charAt(c.i);
if (MASS.containsKey(two)) {
sym = two;
c.i++;
}
}
if (!MASS.containsKey(sym)) throw new IllegalArgumentException("нет элемента " + sym);
int n = number(c);
m.merge(sym, n, Integer::sum);
} else {
throw new IllegalArgumentException("странный символ в формуле");
}
}
if (inner) throw new IllegalArgumentException("не закрыта скобка");
return m;
}
private static int number(Cur c) {
int st = c.i;
while (c.i < c.s.length() && Character.isDigit(c.s.charAt(c.i))) c.i++;
if (c.i == st) return 1;
return Integer.parseInt(c.s.substring(st, c.i));
}
public static double mass(Map<String, Integer> comp) {
double r = 0;
for (Map.Entry<String, Integer> e : comp.entrySet()) r += MASS.get(e.getKey()) * e.getValue();
return r;
}
/** Школьная масса: целые числа, только у хлора 35,5. */
public static double schoolMass(String el) {
if (el.equals("Cl")) return 35.5;
return Math.rint(MASS.get(el));
}
public static double schoolMass(Map<String, Integer> comp) {
double r = 0;
for (Map.Entry<String, Integer> e : comp.entrySet()) r += schoolMass(e.getKey()) * e.getValue();
return r;
}
private static final String SUB = "₀₁₂₃₄₅₆₇₈₉";
/** Формула с нижними индексами: H2SO4 → H₂SO₄. */
public static String pretty(String f) {
StringBuilder sb = new StringBuilder();
for (int i = 0; i < f.length(); i++) {
char ch = f.charAt(i);
boolean afterFormula = i > 0 && (Character.isLetter(f.charAt(i - 1)) || f.charAt(i - 1) == ')' ||
(Character.isDigit(f.charAt(i - 1)) && sb.length() > 0 && SUB.indexOf(sb.charAt(sb.length() - 1)) >= 0));
if (Character.isDigit(ch) && afterFormula) sb.append(SUB.charAt(ch - '0'));
else sb.append(ch);
}
return sb.toString();
}
private static String stripCoef(String t) {
t = t.trim();
int k = 0;
while (k < t.length() && Character.isDigit(t.charAt(k))) k++;
// «2H2O» → H2O, но «H2O» остаётся; число в начале всегда коэффициент
if (k > 0 && k < t.length()) t = t.substring(k);
return t.trim();
}
/** Может ли строка быть химической реакцией (все части — настоящие формулы). */
public static boolean looksLikeReaction(String eq) {
String[] sides = splitSides(eq);
if (sides == null) return false;
boolean digitOrMulti = false;
for (String side : sides) {
for (String tok : side.split("\\+")) {
String f = stripCoef(tok);
if (f.isEmpty() || !Character.isUpperCase(f.charAt(0))) return false;
try {
Map<String, Integer> m = parse(f);
if (m.size() > 1 || f.length() > 2 || f.chars().anyMatch(Character::isDigit)) digitOrMulti = true;
} catch (RuntimeException e) {
return false;
}
}
}
return digitOrMulti;
}
private static String[] splitSides(String eq) {
String e = eq.replace("→", "=").replace("->", "=").replace("=>", "=").replace("⟶", "=");
String[] p = e.split("=");
if (p.length != 2) return null;
return p;
}
/** Уравнивает реакцию, возвращает строку «2H₂ + O₂ → 2H₂O». Бросает IllegalArgumentException. */
public static String balance(String eq) {
String[] sides = splitSides(eq);
if (sides == null) throw new IllegalArgumentException("нужна запись вида A + B = C");
List<String> forms = new ArrayList<>();
List<Map<String, Integer>> comps = new ArrayList<>();
int nLeft = 0;
for (int s = 0; s < 2; s++) {
for (String tok : sides[s].split("\\+")) {
String f = stripCoef(tok);
if (f.isEmpty()) throw new IllegalArgumentException("пустое вещество");
forms.add(f);
comps.add(parse(f));
if (s == 0) nLeft++;
}
}
BigInteger[] ints = coefficients(forms, nLeft);
int cols = forms.size();
StringBuilder sb = new StringBuilder();
for (int c = 0; c < cols; c++) {
if (c == nLeft) sb.append(" → ");
else if (c > 0) sb.append(" + ");
if (!ints[c].equals(BigInteger.ONE)) sb.append(ints[c]);
sb.append(pretty(forms.get(c)));
}
return sb.toString();
}
/** Коэффициенты реакции: первые nLeft формул — левая часть. Бросает IllegalArgumentException. */
public static BigInteger[] coefficients(List<String> forms, int nLeft) {
List<Map<String, Integer>> comps = new ArrayList<>();
for (String f : forms) comps.add(parse(f));
List<String> els = new ArrayList<>();
for (Map<String, Integer> m : comps) for (String k : m.keySet()) if (!els.contains(k)) els.add(k);
int rows = els.size(), cols = forms.size();
Frac[][] a = new Frac[rows][cols];
for (int r = 0; r < rows; r++) {
for (int c = 0; c < cols; c++) {
Integer v = comps.get(c).get(els.get(r));
int x = v == null ? 0 : v;
a[r][c] = Frac.of(c < nLeft ? x : -x);
}
}
// приведение к ступенчатому виду
int[] pivotCol = new int[rows];
java.util.Arrays.fill(pivotCol, -1);
int row = 0;
boolean[] isPivot = new boolean[cols];
for (int c = 0; c < cols && row < rows; c++) {
int p = -1;
for (int r = row; r < rows; r++) if (!a[r][c].isZero()) { p = r; break; }
if (p < 0) continue;
Frac[] tmp = a[p]; a[p] = a[row]; a[row] = tmp;
Frac pv = a[row][c];
for (int k = 0; k < cols; k++) a[row][k] = a[row][k].div(pv);
for (int r = 0; r < rows; r++) {
if (r == row || a[r][c].isZero()) continue;
Frac f = a[r][c];
for (int k = 0; k < cols; k++) a[r][k] = a[r][k].sub(f.mul(a[row][k]));
}
pivotCol[row] = c;
isPivot[c] = true;
row++;
}
int free = -1, freeCount = 0;
for (int c = 0; c < cols; c++) if (!isPivot[c]) { free = c; freeCount++; }
if (freeCount != 1) throw new IllegalArgumentException(
freeCount == 0 ? "эту реакцию уравнять нельзя (проверь формулы)" : "реакцию можно уравнять многими способами");
Frac[] sol = new Frac[cols];
java.util.Arrays.fill(sol, Frac.ZERO);
sol[free] = Frac.ONE;
for (int r = 0; r < row; r++) sol[pivotCol[r]] = a[r][free].neg();
BigInteger l = BigInteger.ONE;
for (Frac f : sol) l = l.multiply(f.d).divide(l.gcd(f.d));
BigInteger[] ints = new BigInteger[cols];
BigInteger g = BigInteger.ZERO;
for (int c = 0; c < cols; c++) {
ints[c] = sol[c].mul(Frac.of(l)).n;
g = g.gcd(ints[c]);
}
for (int c = 0; c < cols; c++) {
ints[c] = ints[c].divide(g);
if (ints[c].signum() <= 0) throw new IllegalArgumentException("такую реакцию уравнять нельзя (проверь формулы)");
}
return ints;
}
}
package com.sasha.schedule;

import java.math.BigInteger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Химия: молярная масса и уравнивание реакций. */
public final class Chem {
    private static final Map<String, Double> MASS = new HashMap<>();

    static {
        Object[] t = {
            "H", 1.008, "He", 4.0026, "Li", 6.94, "Be", 9.0122, "B", 10.81, "C", 12.011, "N", 14.007,
            "O", 15.999, "F", 18.998, "Ne", 20.180, "Na", 22.990, "Mg", 24.305, "Al", 26.982, "Si", 28.085,
            "P", 30.974, "S", 32.06, "Cl", 35.45, "Ar", 39.948, "K", 39.098, "Ca", 40.078, "Sc", 44.956,
            "Ti", 47.867, "V", 50.942, "Cr", 51.996, "Mn", 54.938, "Fe", 55.845, "Co", 58.933, "Ni", 58.693,
            "Cu", 63.546, "Zn", 65.38, "Ga", 69.723, "Ge", 72.630, "As", 74.922, "Se", 78.971, "Br", 79.904,
            "Kr", 83.798, "Rb", 85.468, "Sr", 87.62, "Zr", 91.224, "Mo", 95.95, "Ag", 107.87, "Cd", 112.41,
            "Sn", 118.71, "Sb", 121.76, "I", 126.90, "Xe", 131.29, "Cs", 132.91, "Ba", 137.33, "W", 183.84,
            "Pt", 195.08, "Au", 196.97, "Hg", 200.59, "Pb", 207.2, "Bi", 208.98, "U", 238.03, "Ra", 226.0
        };
        for (int i = 0; i < t.length; i += 2) MASS.put((String) t[i], (Double) t[i + 1]);
    }

    public static boolean isElement(String s) {
        return MASS.containsKey(s);
    }

    private static final class Cur {
        final String s;
        int i = 0;

        Cur(String s) {
            this.s = s;
        }
    }

    /** Состав формулы: «Ca(OH)2» → {Ca=1, O=2, H=2}. Бросает IllegalArgumentException. */
    public static Map<String, Integer> parse(String formula) {
        String f = formula.replace(" ", "").replace('₂', '2').replace('₃', '3').replace('₄', '4');
        f = f.replace("₁", "1").replace("₅", "5").replace("₆", "6").replace("₇", "7").replace("₈", "8").replace("₉", "9");
        Map<String, Integer> total = new LinkedHashMap<>();
        String[] parts = f.split("[·*.]");
        for (String part : parts) {
            if (part.isEmpty()) continue;
            int k = 0;
            int mult = 1;
            while (k < part.length() && Character.isDigit(part.charAt(k))) k++;
            if (k > 0 && k < part.length()) {
                mult = Integer.parseInt(part.substring(0, k));
                part = part.substring(k);
            }
            Cur c = new Cur(part);
            Map<String, Integer> m = group(c, false);
            if (c.i != part.length()) throw new IllegalArgumentException("лишние символы в формуле");
            for (Map.Entry<String, Integer> e : m.entrySet()) {
                total.merge(e.getKey(), e.getValue() * mult, Integer::sum);
            }
        }
        if (total.isEmpty()) throw new IllegalArgumentException("пустая формула");
        return total;
    }

    private static Map<String, Integer> group(Cur c, boolean inner) {
        Map<String, Integer> m = new LinkedHashMap<>();
        while (c.i < c.s.length()) {
            char ch = c.s.charAt(c.i);
            if (ch == '(' || ch == '[') {
                c.i++;
                Map<String, Integer> sub = group(c, true);
                int n = number(c);
                for (Map.Entry<String, Integer> e : sub.entrySet()) m.merge(e.getKey(), e.getValue() * n, Integer::sum);
            } else if (ch == ')' || ch == ']') {
                if (!inner) throw new IllegalArgumentException("лишняя скобка");
                c.i++;
                return m;
            } else if (Character.isUpperCase(ch)) {
                String sym = String.valueOf(ch);
                c.i++;
                if (c.i < c.s.length() && Character.isLowerCase(c.s.charAt(c.i))) {
                    String two = sym + c.s.charAt(c.i);
                    if (MASS.containsKey(two)) {
                        sym = two;
                        c.i++;
                    }
                }
                if (!MASS.containsKey(sym)) throw new IllegalArgumentException("нет элемента " + sym);
                int n = number(c);
                m.merge(sym, n, Integer::sum);
            } else {
                throw new IllegalArgumentException("странный символ в формуле");
            }
        }
        if (inner) throw new IllegalArgumentException("не закрыта скобка");
        return m;
    }

    private static int number(Cur c) {
        int st = c.i;
        while (c.i < c.s.length() && Character.isDigit(c.s.charAt(c.i))) c.i++;
        if (c.i == st) return 1;
        return Integer.parseInt(c.s.substring(st, c.i));
    }

    public static double mass(Map<String, Integer> comp) {
        double r = 0;
        for (Map.Entry<String, Integer> e : comp.entrySet()) r += MASS.get(e.getKey()) * e.getValue();
        return r;
    }

    /** Школьная масса: целые числа, только у хлора 35,5. */
    public static double schoolMass(String el) {
        if (el.equals("Cl")) return 35.5;
        return Math.rint(MASS.get(el));
    }

    public static double schoolMass(Map<String, Integer> comp) {
        double r = 0;
        for (Map.Entry<String, Integer> e : comp.entrySet()) r += schoolMass(e.getKey()) * e.getValue();
        return r;
    }

    private static final String SUB = "₀₁₂₃₄₅₆₇₈₉";

    /** Формула с нижними индексами: H2SO4 → H₂SO₄. */
    public static String pretty(String f) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < f.length(); i++) {
            char ch = f.charAt(i);
            boolean afterFormula = i > 0 && (Character.isLetter(f.charAt(i - 1)) || f.charAt(i - 1) == ')' ||
                (Character.isDigit(f.charAt(i - 1)) && sb.length() > 0 && SUB.indexOf(sb.charAt(sb.length() - 1)) >= 0));
            if (Character.isDigit(ch) && afterFormula) sb.append(SUB.charAt(ch - '0'));
            else sb.append(ch);
        }
        return sb.toString();
    }

    private static String stripCoef(String t) {
        t = t.trim();
        int k = 0;
        while (k < t.length() && Character.isDigit(t.charAt(k))) k++;
        // «2H2O» → H2O, но «H2O» остаётся; число в начале всегда коэффициент
        if (k > 0 && k < t.length()) t = t.substring(k);
        return t.trim();
    }

    /** Может ли строка быть химической реакцией (все части — настоящие формулы). */
    public static boolean looksLikeReaction(String eq) {
        String[] sides = splitSides(eq);
        if (sides == null) return false;
        boolean digitOrMulti = false;
        for (String side : sides) {
            for (String tok : side.split("\\+")) {
                String f = stripCoef(tok);
                if (f.isEmpty() || !Character.isUpperCase(f.charAt(0))) return false;
                try {
                    Map<String, Integer> m = parse(f);
                    if (m.size() > 1 || f.length() > 2 || f.chars().anyMatch(Character::isDigit)) digitOrMulti = true;
                } catch (RuntimeException e) {
                    return false;
                }
            }
        }
        return digitOrMulti;
    }

    private static String[] splitSides(String eq) {
        String e = eq.replace("→", "=").replace("->", "=").replace("=>", "=").replace("⟶", "=");
        String[] p = e.split("=");
        if (p.length != 2) return null;
        return p;
    }

    /** Уравнивает реакцию, возвращает строку «2H₂ + O₂ → 2H₂O». Бросает IllegalArgumentException. */
    public static String balance(String eq) {
        String[] sides = splitSides(eq);
        if (sides == null) throw new IllegalArgumentException("нужна запись вида A + B = C");
        List<String> forms = new ArrayList<>();
        List<Map<String, Integer>> comps = new ArrayList<>();
        int nLeft = 0;
        for (int s = 0; s < 2; s++) {
            for (String tok : sides[s].split("\\+")) {
                String f = stripCoef(tok);
                if (f.isEmpty()) throw new IllegalArgumentException("пустое вещество");
                forms.add(f);
                comps.add(parse(f));
                if (s == 0) nLeft++;
            }
        }
        List<String> els = new ArrayList<>();
        for (Map<String, Integer> m : comps) for (String k : m.keySet()) if (!els.contains(k)) els.add(k);
        int rows = els.size(), cols = forms.size();
        Frac[][] a = new Frac[rows][cols];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                Integer v = comps.get(c).get(els.get(r));
                int x = v == null ? 0 : v;
                a[r][c] = Frac.of(c < nLeft ? x : -x);
            }
        }
        // приведение к ступенчатому виду
        int[] pivotCol = new int[rows];
        java.util.Arrays.fill(pivotCol, -1);
        int row = 0;
        boolean[] isPivot = new boolean[cols];
        for (int c = 0; c < cols && row < rows; c++) {
            int p = -1;
            for (int r = row; r < rows; r++) if (!a[r][c].isZero()) { p = r; break; }
            if (p < 0) continue;
            Frac[] tmp = a[p]; a[p] = a[row]; a[row] = tmp;
            Frac pv = a[row][c];
            for (int k = 0; k < cols; k++) a[row][k] = a[row][k].div(pv);
            for (int r = 0; r < rows; r++) {
                if (r == row || a[r][c].isZero()) continue;
                Frac f = a[r][c];
                for (int k = 0; k < cols; k++) a[r][k] = a[r][k].sub(f.mul(a[row][k]));
            }
            pivotCol[row] = c;
            isPivot[c] = true;
            row++;
        }
        int free = -1, freeCount = 0;
        for (int c = 0; c < cols; c++) if (!isPivot[c]) { free = c; freeCount++; }
        if (freeCount != 1) throw new IllegalArgumentException(
            freeCount == 0 ? "эту реакцию уравнять нельзя (проверь формулы)" : "реакцию можно уравнять многими способами");
        Frac[] sol = new Frac[cols];
        java.util.Arrays.fill(sol, Frac.ZERO);
        sol[free] = Frac.ONE;
        for (int r = 0; r < row; r++) sol[pivotCol[r]] = a[r][free].neg();
        BigInteger l = BigInteger.ONE;
        for (Frac f : sol) l = l.multiply(f.d).divide(l.gcd(f.d));
        BigInteger[] ints = new BigInteger[cols];
        BigInteger g = BigInteger.ZERO;
        for (int c = 0; c < cols; c++) {
            ints[c] = sol[c].mul(Frac.of(l)).n;
            g = g.gcd(ints[c]);
        }
        for (int c = 0; c < cols; c++) {
            ints[c] = ints[c].divide(g);
            if (ints[c].signum() <= 0) throw new IllegalArgumentException("такую реакцию уравнять нельзя (проверь формулы)");
        }
        StringBuilder sb = new StringBuilder();
        for (int c = 0; c < cols; c++) {
            if (c == nLeft) sb.append(" → ");
            else if (c > 0) sb.append(" + ");
            if (!ints[c].equals(BigInteger.ONE)) sb.append(ints[c]);
            sb.append(pretty(forms.get(c)));
        }
        return sb.toString();
    }
}
