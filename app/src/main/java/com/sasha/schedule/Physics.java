package com.sasha.schedule;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
/** Формулы школьной физики 7–11 классов: прямое решение и цепочки из двух-трёх формул. */
final class Physics {
private Physics() {}
/** {формула, «название: обозначения (единицы)», постоянные по умолчанию}. */
static final String[][] TABLE = {
{"v=s/t", "равномерное движение: v — скорость (м/с), s — путь (м), t — время (с)", ""},
{"ρ=m/V", "плотность: ρ — плотность (кг/м³), m — масса (кг), V — объём (м³)", ""},
{"F=m*g", "сила тяжести: F — сила тяжести (Н), m — масса (кг), g — ускорение свободного падения (м/с²)", "g=9.8"},
{"F=k*x", "закон Гука: F — сила упругости (Н), k — жёсткость (Н/м), x — удлинение (м)", ""},
{"F=μ*N", "сила трения скольжения: F — сила трения (Н), μ — коэффициент трения, N — сила реакции опоры (Н)", ""},
{"p=F/S", "давление: p — давление (Па), F — сила (Н), S — площадь (м²)", ""},
{"p=ρ*g*h", "давление жидкости: p — давление (Па), ρ — плотность жидкости (кг/м³), g — ускорение свободного падения (м/с²), h — глубина (м)", "g=9.8"},
{"F=ρ*g*V", "сила Архимеда: F — выталкивающая сила (Н), ρ — плотность жидкости (кг/м³), g — ускорение свободного падения (м/с²), V — объём погружённой части (м³)", "g=9.8"},
{"A=F*s", "механическая работа: A — работа (Дж), F — сила (Н), s — путь (м)", ""},
{"A=m*g*h", "работа по подъёму груза: A — работа (Дж), m — масса (кг), g — ускорение свободного падения (м/с²), h — высота (м)", "g=9.8"},
{"N=A/t", "мощность: N — мощность (Вт), A — работа (Дж), t — время (с)", ""},
{"N=F*v", "мощность через силу и скорость: N — мощность (Вт), F — сила (Н), v — скорость (м/с)", ""},
{"η=A/B", "КПД (доля, ×100 % даёт проценты): η — КПД, A — полезная работа (Дж), B — затраченная работа (Дж)", ""},
{"F*l=P*L", "правило рычага: F — первая сила (Н), l — её плечо (м), P — вторая сила (Н), L — её плечо (м)", ""},
{"M=F*l", "момент силы: M — момент (Н·м), F — сила (Н), l — плечо (м)", ""},
{"E=m*g*h", "потенциальная энергия: E — энергия (Дж), m — масса (кг), g — ускорение свободного падения (м/с²), h — высота (м)", "g=9.8"},
{"E=m*v^2/2", "кинетическая энергия: E — энергия (Дж), m — масса (кг), v — скорость (м/с)", ""},
{"E=k*x^2/2", "энергия пружины: E — энергия (Дж), k — жёсткость (Н/м), x — деформация (м)", ""},
{"v=u+a*t", "равноускоренное движение: v — конечная скорость (м/с), u — начальная скорость (м/с), a — ускорение (м/с²), t — время (с)", ""},
{"s=u*t+a*t^2/2", "путь при равноускоренном движении: s — путь (м), u — начальная скорость (м/с), a — ускорение (м/с²), t — время (с)", ""},
{"v^2=u^2+2*a*s", "скорость без времени: v — конечная скорость (м/с), u — начальная скорость (м/с), a — ускорение (м/с²), s — путь (м)", ""},
{"s=(v+u)*t/2", "путь через среднюю скорость: s — путь (м), v — конечная скорость (м/с), u — начальная скорость (м/с), t — время (с)", ""},
{"x=B+v*t", "координата при равномерном движении: x — координата (м), B — начальная координата (м), v — скорость (м/с), t — время (с)", ""},
{"x=B+u*t+a*t^2/2", "координата при равноускоренном движении: x — координата (м), B — начальная координата (м), u — начальная скорость (м/с), a — ускорение (м/с²), t — время (с)", ""},
{"h=g*t^2/2", "свободное падение: h — высота (м), g — ускорение свободного падения (м/с²), t — время (с)", "g=9.8"},
{"v=g*t", "скорость при свободном падении: v — скорость (м/с), g — ускорение свободного падения (м/с²), t — время (с)", "g=9.8"},
{"v^2=2*g*h", "скорость падения с высоты: v — скорость (м/с), g — ускорение свободного падения (м/с²), h — высота (м)", "g=9.8"},
{"a=v^2/r", "центростремительное ускорение: a — ускорение (м/с²), v — скорость (м/с), r — радиус (м)", ""},
{"v=2*π*r/T", "скорость по окружности: v — скорость (м/с), r — радиус (м), T — период (с)", ""},
{"ω=2*π/T", "угловая скорость: ω — угловая скорость (рад/с), T — период (с)", ""},
{"ω=2*π*f", "угловая скорость и частота: ω — угловая скорость (рад/с), f — частота (Гц)", ""},
{"v=ω*r", "линейная и угловая скорость: v — скорость (м/с), ω — угловая скорость (рад/с), r — радиус (м)", ""},
{"f=1/T", "частота и период: f — частота (Гц), T — период (с)", ""},
{"F=m*a", "второй закон Ньютона: F — сила (Н), m — масса (кг), a — ускорение (м/с²)", ""},
{"p=m*v", "импульс тела: p — импульс (кг·м/с), m — масса (кг), v — скорость (м/с)", ""},
{"F*t=m*v-m*u", "импульс силы: F — сила (Н), t — время (с), m — масса (кг), v — конечная скорость (м/с), u — начальная скорость (м/с)", ""},
{"m*v=(m+M)*w", "неупругое столкновение: m — масса первого тела (кг), v — его скорость (м/с), M — масса второго тела (кг), w — общая скорость после удара (м/с)", ""},
{"F=G*m*M/r^2", "закон всемирного тяготения: F — сила (Н), G — гравитационная постоянная (Н·м²/кг²), m и M — массы (кг), r — расстояние (м)", "G=6.67e-11"},
{"g=G*M/r^2", "ускорение свободного падения на планете: g — ускорение (м/с²), G — гравитационная постоянная, M — масса планеты (кг), r — радиус (м)", "G=6.67e-11"},
{"v^2=G*M/r", "первая космическая скорость: v — скорость (м/с), G — гравитационная постоянная, M — масса планеты (кг), r — радиус орбиты (м)", "G=6.67e-11"},
{"T^2=4*π^2*l/g", "период математического маятника: T — период (с), l — длина нити (м), g — ускорение свободного падения (м/с²)", "g=9.8"},
{"T^2=4*π^2*m/k", "период пружинного маятника: T — период (с), m — масса груза (кг), k — жёсткость (Н/м)", ""},
{"v=ω*A", "максимальная скорость колебаний: v — скорость (м/с), ω — циклическая частота (рад/с), A — амплитуда (м)", ""},
{"v=λ*f", "скорость волны: v — скорость (м/с), λ — длина волны (м), f — частота (Гц)", ""},
{"λ=v*T", "длина волны через период: λ — длина волны (м), v — скорость (м/с), T — период (с)", ""},
{"Q=c*m*d", "нагревание и охлаждение: Q — количество теплоты (Дж), c — удельная теплоёмкость (Дж/(кг·°C)), m — масса (кг), d — изменение температуры (°C)", ""},
{"Q=q*m", "сгорание топлива: Q — количество теплоты (Дж), q — удельная теплота сгорания (Дж/кг), m — масса (кг)", ""},
{"Q=λ*m", "плавление: Q — количество теплоты (Дж), λ — удельная теплота плавления (Дж/кг), m — масса (кг)", ""},
{"Q=L*m", "парообразование: Q — количество теплоты (Дж), L — удельная теплота парообразования (Дж/кг), m — масса (кг)", ""},
{"η=A/Q", "КПД теплового двигателя: η — КПД, A — полезная работа (Дж), Q — теплота от нагревателя (Дж)", ""},
{"η=1-B/T", "КПД идеальной тепловой машины: η — КПД, B — температура холодильника (К), T — температура нагревателя (К)", ""},
{"φ=p/P", "относительная влажность (доля): φ — влажность, p — давление водяного пара (Па), P — давление насыщенного пара (Па)", ""},
{"p*V=ν*R*T", "уравнение состояния идеального газа: p — давление (Па), V — объём (м³), ν — количество вещества (моль), R — газовая постоянная (Дж/(моль·К)), T — температура (К)", "R=8.31"},
{"p*V=m*R*T/M", "уравнение Менделеева — Клапейрона: p — давление (Па), V — объём (м³), m — масса газа (кг), R — газовая постоянная, T — температура (К), M — молярная масса (кг/моль)", "R=8.31"},
{"p*V=P*W", "закон Бойля — Мариотта: p — начальное давление (Па), V — начальный объём (м³), P — конечное давление (Па), W — конечный объём (м³)", ""},
{"p*V/T=P*W/Z", "объединённый газовый закон: p, V, T — начальные давление, объём, температура; P, W, Z — конечные", ""},
{"p=n*k*T", "давление и температура газа: p — давление (Па), n — концентрация молекул (1/м³), k — постоянная Больцмана (Дж/К), T — температура (К)", "k=1.38e-23"},
{"E=3*k*T/2", "средняя кинетическая энергия молекулы: E — энергия (Дж), k — постоянная Больцмана (Дж/К), T — температура (К)", "k=1.38e-23"},
{"p=ρ*v^2/3", "основное уравнение МКТ: p — давление (Па), ρ — плотность газа (кг/м³), v — средняя квадратичная скорость (м/с)", ""},
{"ν=m/M", "количество вещества: ν — количество вещества (моль), m — масса (кг), M — молярная масса (кг/моль)", ""},
{"N=ν*A", "число молекул: N — число молекул, ν — количество вещества (моль), A — число Авогадро (1/моль)", "A=6.02e23"},
{"Q=Δ+A", "первый закон термодинамики: Q — теплота (Дж), Δ — изменение внутренней энергии (Дж), A — работа газа (Дж)", ""},
{"A=p*(W-V)", "работа газа при постоянном давлении: A — работа (Дж), p — давление (Па), W — конечный объём (м³), V — начальный объём (м³)", ""},
{"Δ=3*ν*R*d/2", "внутренняя энергия одноатомного газа: Δ — изменение энергии (Дж), ν — количество вещества (моль), R — газовая постоянная, d — изменение температуры (К)", "R=8.31"},
{"I=q/t", "сила тока: I — сила тока (А), q — заряд (Кл), t — время (с)", ""},
{"I=U/R", "закон Ома для участка цепи: I — сила тока (А), U — напряжение (В), R — сопротивление (Ом)", ""},
{"R=ρ*l/S", "сопротивление проводника: R — сопротивление (Ом), ρ — удельное сопротивление (Ом·м), l — длина (м), S — площадь сечения (м²)", ""},
{"P=U*I", "мощность тока: P — мощность (Вт), U — напряжение (В), I — сила тока (А)", ""},
{"P=I^2*R", "мощность через ток и сопротивление: P — мощность (Вт), I — сила тока (А), R — сопротивление (Ом)", ""},
{"P=U^2/R", "мощность через напряжение и сопротивление: P — мощность (Вт), U — напряжение (В), R — сопротивление (Ом)", ""},
{"Q=I^2*R*t", "закон Джоуля — Ленца: Q — теплота (Дж), I — сила тока (А), R — сопротивление (Ом), t — время (с)", ""},
{"A=U*I*t", "работа тока: A — работа (Дж), U — напряжение (В), I — сила тока (А), t — время (с)", ""},
{"R=A+B", "последовательное соединение: R — общее сопротивление (Ом), A и B — сопротивления проводников (Ом)", ""},
{"1/R=1/A+1/B", "параллельное соединение: R — общее сопротивление (Ом), A и B — сопротивления проводников (Ом)", ""},
{"I=E/(R+r)", "закон Ома для полной цепи: I — сила тока (А), E — ЭДС (В), R — внешнее сопротивление (Ом), r — внутреннее сопротивление (Ом)", ""},
{"F=K*q*Q/r^2", "закон Кулона: F — сила (Н), K — постоянная Кулона (Н·м²/Кл²), q и Q — заряды (Кл), r — расстояние (м)", "K=9e9"},
{"E=F/q", "напряжённость поля: E — напряжённость (В/м), F — сила (Н), q — заряд (Кл)", ""},
{"E=K*Q/r^2", "напряжённость поля точечного заряда: E — напряжённость (В/м), K — постоянная Кулона, Q — заряд (Кл), r — расстояние (м)", "K=9e9"},
{"U=E*d", "напряжение в однородном поле: U — напряжение (В), E — напряжённость (В/м), d — расстояние (м)", ""},
{"φ=K*Q/r", "потенциал точечного заряда: φ — потенциал (В), K — постоянная Кулона, Q — заряд (Кл), r — расстояние (м)", "K=9e9"},
{"A=q*U", "работа поля по перемещению заряда: A — работа (Дж), q — заряд (Кл), U — напряжение (В)", ""},
{"C=q/U", "электроёмкость: C — ёмкость (Ф), q — заряд (Кл), U — напряжение (В)", ""},
{"C=ε*S/(4*π*K*d)", "плоский конденсатор: C — ёмкость (Ф), ε — диэлектрическая проницаемость, S — площадь пластин (м²), K — постоянная Кулона, d — расстояние между пластинами (м)", "K=9e9"},
{"W=C*U^2/2", "энергия конденсатора: W — энергия (Дж), C — ёмкость (Ф), U — напряжение (В)", ""},
{"W=q*U/2", "энергия конденсатора через заряд: W — энергия (Дж), q — заряд (Кл), U — напряжение (В)", ""},
{"F=B*I*l", "сила Ампера (проводник перпендикулярен полю): F — сила (Н), B — индукция (Тл), I — сила тока (А), l — длина проводника (м)", ""},
{"F=q*v*B", "сила Лоренца (скорость перпендикулярна полю): F — сила (Н), q — заряд (Кл), v — скорость (м/с), B — индукция (Тл)", ""},
{"r=m*v/(q*B)", "радиус орбиты заряда в магнитном поле: r — радиус (м), m — масса (кг), v — скорость (м/с), q — заряд (Кл), B — индукция (Тл)", ""},
{"Φ=B*S", "магнитный поток (линии перпендикулярны площадке): Φ — поток (Вб), B — индукция (Тл), S — площадь (м²)", ""},
{"E=Φ/t", "закон электромагнитной индукции: E — ЭДС индукции (В), Φ — изменение потока (Вб), t — время (с)", ""},
{"E=B*l*v", "ЭДС в движущемся проводнике: E — ЭДС (В), B — индукция (Тл), l — длина проводника (м), v — скорость (м/с)", ""},
{"E=L*I/t", "ЭДС самоиндукции: E — ЭДС (В), L — индуктивность (Гн), I — изменение силы тока (А), t — время (с)", ""},
{"W=L*I^2/2", "энергия магнитного поля катушки: W — энергия (Дж), L — индуктивность (Гн), I — сила тока (А)", ""},
{"T^2=4*π^2*L*C", "период колебательного контура (формула Томсона): T — период (с), L — индуктивность (Гн), C — ёмкость (Ф)", ""},
{"U/W=n/N", "трансформатор: U — напряжение первичной обмотки (В), W — напряжение вторичной (В), n и N — числа витков", ""},
{"n=C/v", "показатель преломления: n — показатель, C — скорость света (м/с), v — скорость света в среде (м/с)", "C=3e8"},
{"C=λ*f", "световая волна: C — скорость света (м/с), λ — длина волны (м), f — частота (Гц)", "C=3e8"},
{"1/F=1/d+1/f", "формула тонкой линзы: F — фокусное расстояние (м), d — расстояние до предмета (м), f — расстояние до изображения (м)", ""},
{"D=1/F", "оптическая сила линзы: D — оптическая сила (дптр), F — фокусное расстояние (м)", ""},
{"Γ=f/d", "увеличение линзы: Γ — увеличение, f — расстояние до изображения (м), d — расстояние до предмета (м)", ""},
{"E=h*f", "энергия фотона: E — энергия (Дж), h — постоянная Планка (Дж·с), f — частота (Гц)", "h=6.63e-34"},
{"E=h*C/λ", "энергия фотона через длину волны: E — энергия (Дж), h — постоянная Планка, C — скорость света (м/с), λ — длина волны (м)", "h=6.63e-34,C=3e8"},
{"p=h/λ", "импульс фотона: p — импульс (кг·м/с), h — постоянная Планка, λ — длина волны (м)", "h=6.63e-34"},
{"h*f=A+E", "уравнение Эйнштейна для фотоэффекта: h — постоянная Планка, f — частота света (Гц), A — работа выхода (Дж), E — кинетическая энергия электрона (Дж)", "h=6.63e-34"},
{"E=m*C^2", "связь массы и энергии: E — энергия (Дж), m — масса (кг), C — скорость света (м/с)", "C=3e8"}
};
static final class F {
final String expr, name;
final Node lhs, rhs;
final Set<String> vars = new LinkedHashSet<>();
final Map<String, Frac> defaults = new LinkedHashMap<>();
F(String[] row) {
expr = row[0].replace('π', 'Π');
name = row[1];
String[] sides = expr.split("=");
lhs = Node.parse(sides[0]);
rhs = Node.parse(sides[1]);
vars.addAll(Node.vars(lhs));
vars.addAll(Node.vars(rhs));
if (vars.contains("Π")) defaults.put("Π", Frac.parse("3.14159265358979"));
if (!row[2].isEmpty()) {
for (String d : row[2].replace("g=9.8", "g=" + gStr).split(",")) {
String[] kv = d.split("=");
defaults.put(kv[0], number(kv[1], null, null));
}
}
}
}
static String gStr = "9.8";
    static synchronized void setG(String g) {
        if (!g.equals(gStr)) {
            gStr = g;
            formulas = null;
        }
    }
    private static List<F> formulas;
private static synchronized List<F> all() {
if (formulas == null) {
List<F> list = new ArrayList<>();
for (String[] row : TABLE) list.add(new F(row));
for (String[] row : Formulas.GEOM) list.add(new F(row));
for (String[] row : Formulas.CHEM) list.add(new F(row));
formulas = list;
}
return formulas;
}
private static List<F> phys() {
return all().subList(0, TABLE.length);
}
private static final String CHAIN_OK = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyzρλμηωνφΦΔτ";
private static Frac number(String mant, String exp1, String exp2) {
Frac f;
String m = mant.trim().replace(',', '.');
int e = 0;
int ei = Math.max(m.indexOf('e'), m.indexOf('E'));
if (ei > 0) {
e = Integer.parseInt(m.substring(ei + 1).replace("+", ""));
m = m.substring(0, ei);
}
f = Frac.parse(m);
String ex = exp1 != null ? exp1 : exp2;
if (ex != null) e = Integer.parseInt(ex.replace("+", "").trim());
if (e > 0) f = f.mul(Frac.of(10).pow(e));
else if (e < 0) f = f.div(Frac.of(10).pow(-e));
return f;
}
private static final String SYM = "[A-Za-z\\u0370-\\u03FF]";
private static final String NUMRE = "(-?\\d+(?:[.,]\\d+)?)(?:\\s*(?:[eE]\\s*([+-]?\\d+)|[*·×]\\s*10\\s*\\^?\\s*\\(?\\s*([+-]?\\d+)\\)?))?";
private static final Pattern ASSIGN = Pattern.compile("(" + SYM + ")\\s*=\\s*" + NUMRE);
private static final Pattern TARGET1 = Pattern.compile(
"(?:найти|найди|найдите|вычисли\\S*|определи\\S*|чему\\s+равн\\S*)\\s+(" + SYM + ")(?![\\p{L}\\d])", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
private static final Pattern TARGET2 = Pattern.compile("^\\s*(" + SYM + ")\\s*=\\s*\\?");
private static final Pattern TARGET3 = Pattern.compile("^\\s*(" + SYM + ")\\s+(?:если|при|где|дано)(?![\\p{L}])", Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
private static final class Sol {
Frac exact;
double val;
Result steps = new Result("physics");
String note = "";
F f;
}
private static Frac toFrac(Sol s) {
if (s.exact != null) return s.exact;
java.math.BigDecimal b = new java.math.BigDecimal(s.val).round(new java.math.MathContext(12));
return Frac.parse(b.toPlainString());
}
private static Sol solveOne(F f, String target, Map<String, Frac> env) {
Sol sol = new Sol();
sol.f = f;
Result r = sol.steps;
Map<String, Frac> use = new LinkedHashMap<>(env);
List<String> usedDef = new ArrayList<>();
for (String v : f.vars) {
if (v.equals(target) || use.containsKey(v)) continue;
Frac d = f.defaults.get(v);
if (d == null) return null;
use.put(v, d);
usedDef.add(v);
}
r.step(("Формула — " + f.name.substring(0, f.name.indexOf(':')) + ": " + Node.str(f.lhs) + " = " + Node.str(f.rhs)).replace('Π', 'π'));
Node l = f.lhs, rr = f.rhs, dl = f.lhs, dr = f.rhs;
        Map<String, Node> shownMap = new HashMap<>();
for (Map.Entry<String, Frac> e : use.entrySet()) {
if (e.getKey().equals(target) || !f.vars.contains(e.getKey())) continue;
l = Node.subst(l, e.getKey(), Node.num(e.getValue()));
rr = Node.subst(rr, e.getKey(), Node.num(e.getValue()));
double dv = e.getValue().toDouble();
Node shown = Node.var(usedDef.contains(e.getKey()) ? constText(f, e.getKey())
: (Math.abs(dv) != 0 && (Math.abs(dv) < 1e-3 || Math.abs(dv) >= 1e7) ? sciFmt(dv) : Misc.plain(e.getValue())));
shownMap.put(e.getKey(), shown);
            dl = Node.subst(dl, e.getKey(), shown);
dr = Node.subst(dr, e.getKey(), shown);
}
Node iso = (f.lhs.t == Node.VAR && f.lhs.s.equals(target)) ? null : isolate(f, target);
        if (iso != null) {
            Node isoShow = iso, isoSub = iso;
            for (Map.Entry<String, Frac> e : use.entrySet()) {
                if (e.getKey().equals(target) || !f.vars.contains(e.getKey())) continue;
                isoSub = Node.subst(isoSub, e.getKey(), Node.num(e.getValue()));
                isoShow = Node.subst(isoShow, e.getKey(), shownMap.get(e.getKey()));
            }
            Node.V ev = null;
            try {
                ev = Node.eval(isoSub, null);
            } catch (RuntimeException ex) {
                ev = null;
            }
            if (ev != null && Double.isFinite(ev.dbl())) {
                r.step("Выражаем " + target + ": " + target + " = " + Node.str(iso).replace('Π', 'π'));
                r.step("Подставляем числа: " + target + " = " + Node.str(isoShow).replace('Π', 'π'));
                if (!usedDef.isEmpty()) {
                    StringBuilder nb = new StringBuilder();
                    for (String uv : usedDef) if (!uv.equals("Π")) nb.append(nb.length() > 0 ? ", " : "").append(uv).append(" = ").append(constText(f, uv));
                    if (nb.length() > 0) sol.note = " (" + nb + ")";
                }
                sol.exact = ev.exact() ? ev.f : null;
                sol.val = ev.dbl();
                return sol;
            }
        }
        r.step("Подставляем числа: " + Node.str(dl) + " = " + Node.str(dr));
if (!usedDef.isEmpty()) {
StringBuilder sb = new StringBuilder();
for (String v : usedDef) if (!v.equals("Π")) sb.append(sb.length() > 0 ? ", " : "").append(v).append(" = ").append(constText(f, v));
if (sb.length() > 0) sol.note = " (" + sb + ")";
}
if (f.lhs.t == Node.VAR && f.lhs.s.equals(target)) {
Node.V v = Node.eval(rr, null);
sol.exact = v.exact() ? v.f : null;
sol.val = v.dbl();
return sol;
}
Solver.Rat q = Solver.Rat.from(Node.bin(Node.SUB, l, rr), target);
if (q == null || q.n.deg() < 1) return null;
boolean big = false;
for (Frac cf : q.n.c) if (cf.n.bitLength() > 60 || cf.d.bitLength() > 60) big = true;
if (big) {
double[] rs = q.n.realRoots();
double pick = Double.NaN;
for (double x : rs) if (x > 0 && (Double.isNaN(pick) || x < pick)) pick = x;
if (Double.isNaN(pick) && rs.length > 0) pick = rs[0];
if (Double.isNaN(pick)) return null;
r.step("Решаем уравнение относительно " + target + " (приближённо, числа большие)");
sol.exact = null;
sol.val = pick;
return sol;
}
List<Solver.Root> roots = Solver.polyRoots(q.n, target, r);
List<Solver.Root> keep = new ArrayList<>();
for (Solver.Root x : roots) {
boolean bad = x.exact != null ? q.d.eval(x.exact).isZero() : Math.abs(q.d.evalD(x.val)) < 1e-9;
if (!bad) keep.add(x);
}
if (keep.isEmpty()) return null;
Solver.Root best = keep.get(0);
for (Solver.Root x : keep) if (x.val > 0) {
best = x;
break;
}
sol.exact = best.exact;
sol.val = best.val;
return sol;
}
private static String constText(F f, String v) {
if (v.equals("Π")) return "π";
Frac d = f.defaults.get(v);
return d == null ? v : sciFmt(d.toDouble());
}
private static boolean derive(String var, Map<String, Frac> env, int depth, Result acc, boolean isTarget, Sol[] last) {
List<F> fs = phys();
Sol bestSol = null;
int bestScore = Integer.MIN_VALUE;
for (F f : fs) {
if (!f.vars.contains(var)) continue;
int cover = 0, defs = 0;
for (String v : f.vars) {
if (v.equals(var)) continue;
if (env.containsKey(v)) cover++;
else if (f.defaults.containsKey(v)) defs++;
}
int score = cover * 10 - defs;
if (score <= bestScore) continue;
Sol s = solveOne(f, var, env);
if (s != null) {
bestSol = s;
bestScore = score;
}
}
if (bestSol != null) {
finish(var, bestSol, env, acc, last);
return true;
}
if (depth <= 0) return false;
for (F f : fs) {
if (!f.vars.contains(var)) continue;
List<String> miss = new ArrayList<>();
for (String v : f.vars) if (!v.equals(var) && !env.containsKey(v) && !f.defaults.containsKey(v)) miss.add(v);
if (miss.isEmpty() || miss.size() > 2) continue;
boolean okAll = true;
for (String m : miss) if (CHAIN_OK.indexOf(m.charAt(0)) < 0 || m.length() != 1) okAll = false;
if (!okAll) continue;
Map<String, Frac> copy = new LinkedHashMap<>(env);
Result sub = new Result("physics");
boolean ok = true;
for (String m : miss) {
if (!derive(m, copy, depth - 1, sub, false, new Sol[1])) {
ok = false;
break;
}
}
if (!ok) continue;
Sol s = solveOne(f, var, copy);
if (s == null) continue;
acc.steps.addAll(sub.steps);
env.putAll(copy);
finish(var, s, env, acc, last);
return true;
}
return false;
}
private static void finish(String var, Sol s, Map<String, Frac> env, Result acc, Sol[] last) {
acc.steps.addAll(s.steps.steps);
env.put(var, toFrac(s));
if (last != null && last.length > 0) last[0] = s;
String vt = valueText(s);
acc.step("Получаем: " + var + (vt.startsWith("≈") ? " " : " = ") + vt);
}
private static final String SUP = "⁰¹²³⁴⁵⁶⁷⁸⁹";
static String sciFmt(double d) {
if (d == 0) return "0";
double a = Math.abs(d);
if (a >= 1e-3 && a < 1e7) return Misc.fmt(d);
int exp = (int) Math.floor(Math.log10(a));
double m = d / Math.pow(10, exp);
if (Math.abs(m) >= 9.99995) {
m /= 10;
exp++;
}
String ms = Misc.fmt(Math.rint(m * 1e4) / 1e4);
StringBuilder sb = new StringBuilder();
String es = String.valueOf(Math.abs(exp));
if (exp < 0) sb.append('⁻');
for (char c : es.toCharArray()) sb.append(SUP.charAt(c - '0'));
return ms + "·10" + sb;
}
private static String valueText(Sol s) {
double d = s.val;
boolean simple = s.note.isEmpty() && s.exact != null && s.exact.d.bitLength() < 24 && s.exact.n.bitLength() < 40;
if (simple) {
String t = Solver.show(s.exact);
double a = Math.abs(d);
if (a != 0 && (a < 1e-3 || a >= 1e7)) t += " ≈ " + sciFmt(d);
return t;
}
if (s.exact != null && s.exact.terminates()) return sciFmt(d);
return "≈ " + sciFmt(d);
}
private static String unitOf(F f, String target) {
Matcher m = Pattern.compile("(?:^|[ ,:;и])" + Pattern.quote(target) + " — [^,;()]*\\(([^()]*(?:\\([^()]*\\)[^()]*)*)\\)").matcher(f.name);
return m.find() ? " " + m.group(1) : "";
}
static Result solve(String t, String low) {
String target = null;
Matcher m = TARGET1.matcher(t);
if (m.find()) target = m.group(1);
if (target == null) {
m = TARGET2.matcher(t);
if (m.find()) target = m.group(1);
}
if (target == null) {
m = TARGET3.matcher(t);
if (m.find()) target = m.group(1);
}
if (target == null) return null;
Map<String, Frac> given = new LinkedHashMap<>();
Matcher am = ASSIGN.matcher(t);
while (am.find()) given.put(am.group(1), number(am.group(2), am.group(3), am.group(4)));
given.remove(target);
if (given.isEmpty()) return null;
String head = t.split("(?iu)(?<!\\p{L})(если|при|где|дано)(?!\\p{L})")[0];
String hs = Solver.strip(head);
if (!hs.matches("^" + SYM + "?\\s*(=\\s*\\?)?$") && hs.length() > 0 && Pattern.compile("[=+\\-*/^]").matcher(hs).find()) return null;
String rest = TARGET1.matcher(t).replaceAll(" ");
rest = TARGET2.matcher(rest).replaceAll(" ");
rest = TARGET3.matcher(rest).replaceAll(" ");
rest = ASSIGN.matcher(rest).replaceAll(" ");
rest = rest.replaceAll("(?iu)(если|при|где|дано|найти|найди)", " ");
if (Pattern.compile("[=+\\-*/^<>()]|\\d").matcher(rest).find()) return null;
boolean inTable = false;
for (F f : phys()) if (f.vars.contains(target)) inTable = true;
if (!inTable) return null;
Map<String, Frac> env = new LinkedHashMap<>(given);
Result res = new Result("physics");
Sol[] last = new Sol[1];
if (derive(target, env, 2, res, true, last) && last[0] != null) {
if (!res.steps.isEmpty() && res.steps.get(res.steps.size() - 1).startsWith("Получаем: ")) {
res.steps.remove(res.steps.size() - 1);
}
String unit = unitOf(last[0].f, target);
res.steps.add(0, "Единицы: все числа берём в СИ (м, с, кг, Н, Дж, Вт, Па, К, В, А, Ом, Кл).");
String vt = valueText(last[0]);
return res.ans(target + (vt.startsWith("≈") ? " " : " = ") + vt + unit + last[0].note);
}
Result nr = new Result("physics");
nr.step("С такими данными для величины " + target + " решения нет. Подходящие формулы:");
int shown = 0;
for (F f : phys()) {
 if (!f.vars.contains(target) || shown >= 6) continue;
List<String> miss = new ArrayList<>();
for (String v : f.vars) if (!v.equals(target) && !given.containsKey(v) && !f.defaults.containsKey(v)) miss.add(v);
StringBuilder ms = new StringBuilder();
for (String v : miss) ms.append(ms.length() > 0 ? ", " : "").append(v);
nr.step("• " + Node.str(f.lhs) + " = " + Node.str(f.rhs) + " (" + f.name.substring(0, f.name.indexOf(':')) + ") — не хватает: " + ms);
shown++;
}
return nr.ans("не хватает данных — допиши недостающие величины (например: найти " + target + " если ...)");
}
/** Формула для выбора на экране: expr — вид, title — название, vars — {символ, описание, единица, значение по умолчанию или ""}. */
    static final class Info {
        int index;
 String expr, title, subject;
        final List<String[]> vars = new ArrayList<>();
    }

    private static final Pattern LEGEND_SPLIT = Pattern.compile(",\\s*(?=\\S+\\s—\\s)");

    private static String rawNum(double d) {
        String r = Double.toString(d).replace(".0E", "E");
        if (r.endsWith(".0")) r = r.substring(0, r.length() - 2);
        return r;
    }

    static List<Info> infos() {
        List<Info> out = new ArrayList<>();
        int idx = 0;
        for (F f : all()) {
            Info in = new Info();
            in.subject = idx < TABLE.length ? "Физика" : idx < TABLE.length + Formulas.GEOM.length ? "Геометрия" : "Химия";
 in.index = idx++;
            in.expr = (Node.str(f.lhs) + " = " + Node.str(f.rhs)).replace('Π', 'π');
            int c = f.name.indexOf(':');
            in.title = c < 0 ? f.name : f.name.substring(0, c);
            String leg = c < 0 ? "" : f.name.substring(c + 1).trim();
            Map<String, String[]> desc = new HashMap<>();
            for (String part : LEGEND_SPLIT.split(leg)) {
                int d = part.indexOf(" — ");
                if (d < 0) continue;
                String sym = part.substring(0, d).trim();
                String rest = part.substring(d + 3).trim();
                String unit = "";
                int lp = rest.lastIndexOf(" (");
                if (lp >= 0 && rest.endsWith(")")) {
                    unit = rest.substring(lp + 2, rest.length() - 1);
                    rest = rest.substring(0, lp);
                }
                desc.put(sym, new String[]{rest, unit});
            }
            for (String v : f.vars) {
                if (v.equals("Π")) continue;
                String[] dd = desc.get(v);
                Frac def = f.defaults.get(v);
                in.vars.add(new String[]{v, dd == null ? v : dd[0], dd == null ? "" : dd[1], def == null ? "" : rawNum(def.toDouble())});
            }
            out.add(in);
        }
        return out;
    }

    /** Решить выбранную формулу относительно target; vals — числа в СИ (строки). */
    private static int occ(Node n, String v) {
        if (n == null) return 0;
        if (n.t == Node.VAR) return n.s.equals(v) ? 1 : 0;
        return occ(n.a, v) + occ(n.b, v);
    }
    static Node isolate(F f, String target) {
        if (occ(f.lhs, target) + occ(f.rhs, target) != 1) return null;
        boolean left = occ(f.lhs, target) == 1;
        Node x = left ? f.lhs : f.rhs;
        Node y = left ? f.rhs : f.lhs;
        for (int guard = 0; guard < 20; guard++) {
            if (x.t == Node.VAR) return x.s.equals(target) ? y : null;
            boolean inA = occ(x.a, target) > 0;
            switch (x.t) {
                case Node.ADD:
                    y = Node.bin(Node.SUB, y, inA ? x.b : x.a);
                    x = inA ? x.a : x.b;
                    break;
                case Node.SUB:
                    if (inA) { y = Node.bin(Node.ADD, y, x.b); x = x.a; } else { y = Node.bin(Node.SUB, x.a, y); x = x.b; }
                    break;
                case Node.MUL:
                    y = Node.bin(Node.DIV, y, inA ? x.b : x.a);
                    x = inA ? x.a : x.b;
                    break;
                case Node.DIV:
                    if (inA) { y = Node.bin(Node.MUL, y, x.b); x = x.a; } else { y = Node.bin(Node.DIV, x.a, y); x = x.b; }
                    break;
                case Node.POW:
                    if (!inA || x.b.t != Node.NUM || !x.b.v.isInt()) return null;
                    int k = x.b.v.n.intValue();
                    if (k == 2) y = Node.fun("sqrt", y, null);
                    else if (k >= 3 && k <= 9) y = Node.bin(Node.POW, y, Node.num(Frac.of(1, k)));
                    else return null;
                    x = x.a;
                    break;
                case Node.NEG:
                    y = Node.neg(y);
                    x = x.a;
                    break;
                default:
                    return null;
            }
        }
        return null;
    }
    static Result solveFormula(int index, String target, Map<String, String> vals) {
        return solveFormula(index, target, vals, -1);
    }
    static Result solveFormula(int index, String target, Map<String, String> vals, int decimals) {
        F f = all().get(index);
        Map<String, Frac> env = new LinkedHashMap<>();
        Pattern np = Pattern.compile("^\\s*" + NUMRE + "\\s*$");
        for (Map.Entry<String, String> e : vals.entrySet()) {
            Matcher m = np.matcher(e.getValue());
            if (!m.matches()) return Result.err("Не понял число для " + e.getKey() + ": «" + e.getValue() + "»");
            env.put(e.getKey(), number(m.group(1), m.group(2), m.group(3)));
        }
        env.remove(target);
        Sol s = solveOne(f, target, env);
        if (s == null) return Result.err("С такими числами решения нет: возможно, под корнем получается отрицательное число или идёт деление на ноль. Проверь числа.");
        Result r = s.steps;
        String vt = valueText(s);
        if (decimals >= 0 && Double.isFinite(s.val) && Math.abs(s.val) >= 1e-3 && Math.abs(s.val) < 1e7) {
            java.math.BigDecimal bd = new java.math.BigDecimal(s.val).setScale(decimals, java.math.RoundingMode.HALF_UP);
            String rt = bd.signum() == 0 ? "0" : bd.stripTrailingZeros().toPlainString().replace('.', ',');
            if (Math.abs(bd.doubleValue() - s.val) <= 1e-9 * Math.max(1.0, Math.abs(s.val))) {
                vt = rt;
            } else {
                r.step("Округляем ответ до " + (decimals == 0 ? "целых" : decimals + " знаков после запятой"));
                vt = "≈ " + rt;
            }
        }
        return r.ans(target + (vt.startsWith("≈") ? " " : " = ") + vt + unitOf(f, target) + s.note);
    }
    static List<String> catalog() {
List<String> out = new ArrayList<>();
for (F f : phys()) out.add((Node.str(f.lhs) + " = " + Node.str(f.rhs) + " — " + f.name).replace('Π', 'π'));
return out;
}
}
