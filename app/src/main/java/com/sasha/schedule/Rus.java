package com.sasha.schedule;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Русский язык без интернета: проверка текста по правилам и подстановка пропущенных букв и знаков. */
public final class Rus {
    private Rus() {}

    // ---------- общие вещи ----------

    public static final class Issue {
        public int start, end;      // диапазон в исходном тексте (start==end — вставка)
        public String found = "";   // что стоит в тексте
        public String repl = null;  // чем заменить (null — только совет)
        public String rule = "";    // объяснение
        public boolean safe;        // можно исправить автоматически
    }

    private static final String L = "[А-Яа-яЁё]";
    private static final Pattern WORD = Pattern.compile(L + "+(?:-" + L + "+)*");

    private static boolean isLetter(char c) {
        return (c >= 'А' && c <= 'я') || c == 'ё' || c == 'Ё';
    }

    private static String low(String s) {
        return s.toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    private static String sameCase(String model, String s) {
        if (model.length() > 1 && model.equals(model.toUpperCase(Locale.ROOT))) return s.toUpperCase(Locale.ROOT);
        if (!model.isEmpty() && Character.isUpperCase(model.charAt(0)) && !s.isEmpty())
            return Character.toUpperCase(s.charAt(0)) + s.substring(1);
        return s;
    }

    private static Set<String> set(String... a) {
        return new HashSet<>(Arrays.asList(a));
    }

    private static final Set<String> PREP = set("в", "во", "на", "с", "со", "по", "за", "к", "ко", "о", "об", "из", "от", "до", "для", "без",
        "у", "при", "про", "через", "над", "под", "перед", "между", "ни", "из-за", "из-под");
    private static final Set<String> SKIP_BEFORE_CONJ = set("и", "а", "но", "или", "да", "не", "только", "лишь", "даже", "ли", "же", "как", "тем", "ну", "вот");

    private static final Set<String> CONJ = set("что", "чтобы", "чтоб", "если", "когда", "хотя", "зато", "будто", "словно", "потому",
        "который", "которая", "которое", "которые", "которого", "которой", "которому", "которым", "которых", "которую", "которыми", "которым");
    private static final Set<String> QW = set("как", "где", "куда", "откуда", "когда", "почему", "зачем", "кто", "какой", "какая", "какое",
        "какие", "сколько", "чей", "чья", "чьё", "разве", "неужели", "отчего");
    private static final Set<String> CONTRAST = set("но", "а");

    private static final Set<String> INTRO = set("конечно", "например", "наверное", "пожалуй", "безусловно", "разумеется", "кстати",
        "во-первых", "во-вторых", "в-третьих", "по-моему", "по-твоему", "итак", "привет", "здравствуй", "здравствуйте");

    // ---------- проверка текста ----------

    private static final String[][] MISSPELL = {
        {"вобщем", "в общем"}, {"вообщем", "в общем"}, {"извените", "извините"}, {"пожалуста", "пожалуйста"}, {"пожалуйсто", "пожалуйста"},
        {"щас", "сейчас"}, {"сичас", "сейчас"}, {"конешно", "конечно"}, {"чуствовать", "чувствовать"}, {"чуство", "чувство"},
        {"здраствуйте", "здравствуйте"}, {"здраствуй", "здравствуй"}, {"сдесь", "здесь"}, {"сдэсь", "здесь"}, {"ихний", "их"},
        {"ихняя", "их"}, {"ихнее", "их"}, {"будующий", "будущий"}, {"будующее", "будущее"}, {"мороженное", "мороженое"},
        {"растение", "растение"}, {"ростение", "растение"}, {"карова", "корова"}, {"сабака", "собака"}, {"малако", "молоко"},
        {"придти", "прийти"}, {"прийдти", "прийти"}, {"прийду", "приду"}, {"несмотря", "несмотря"}, {"нисмотря", "несмотря"},
        {"вследствии", "вследствие"}, {"вследствие", "вследствие"}, {"насчет", "насчёт"}, {"приведу", "приведу"},
        {"малчик", "мальчик"}, {"девачка", "девочка"}, {"учитилька", "учительница"}, {"учинекь", "ученик"}, {"ученнык", "ученик"},
        {"красивый", "красивый"}, {"красывый", "красивый"}, {"корридор", "коридор"}, {"колидор", "коридор"},
        {"нибуть", "нибудь"}, {"кто-нибуть", "кто-нибудь"}, {"гдето", "где-то"}, {"чтото", "что-то"}, {"както", "как-то"},
        {"кудато", "куда-то"}, {"когдато", "когда-то"}, {"чтонибудь", "что-нибудь"},
        {"зделать", "сделать"}, {"зделал", "сделал"}, {"здесь", "здесь"}, {"спасиба", "спасибо"}, {"спосибо", "спасибо"},
        {"чёрный", "чёрный"}, {"ложить", "класть"}, {"одеть", "надеть"}, {"скучный", "скучный"},
        {"интиресно", "интересно"}, {"интирес", "интерес"}, {"ёжык", "ёжик"}, {"ежык", "ёжик"}, {"карандош", "карандаш"},
        {"тетрать", "тетрадь"}, {"тетрадъ", "тетрадь"}, {"учебнык", "учебник"}, {"лутше", "лучше"}, {"лудше", "лучше"},
        {"эксурсия", "экскурсия"}, {"экзамин", "экзамен"}, {"кароче", "короче"}, {"вобщем-то", "в общем-то"},
        {"немогу", "не могу"}, {"незнаю", "не знаю"}, {"непонимаю", "не понимаю"}, {"ненадо", "не надо"}, {"нехочу", "не хочу"},
        {"поэтому", "поэтому"}, {"потомучто", "потому что"}, {"зачемто", "зачем-то"}, {"тоесть", "то есть"}, {"тоже", "тоже"}
    };

    private static final Map<String, String> MIS = new HashMap<>();

    static {
        for (String[] p : MISSPELL) if (!p[0].equals(p[1])) MIS.put(p[0], p[1]);
    }

    private static final Set<String> TO_INF = set("чтобы", "чтоб", "надо", "нужно", "можно", "нельзя", "должен", "должна", "должны", "хочу", "хочешь",
        "хочет", "хотим", "хотите", "хотят", "пора", "начал", "начала", "начали", "начну", "стал", "стала", "стали", "буду", "будешь", "будет",
        "будем", "будете", "будут", "любит", "любил", "любила", "любят", "умеет", "умею", "умеют", "может", "могу", "можем", "могут", "мог", "могла",
        "могли", "придется", "придётся", "успел", "успела", "решил", "решила", "пришлось", "собирается", "собираюсь", "собираются", "учится");
    private static final Set<String> SUBJ = set("он", "она", "оно", "они", "кто", "что", "мальчик", "девочка", "ученик", "учитель", "мама", "папа");

    private static boolean abbrevBefore(String t, int dotIdx) {
        // «т. д.», «г.», «им.» — после такого сокращения строчная буква допустима
        int i = dotIdx - 1;
        int n = 0;
        while (i >= 0 && isLetter(t.charAt(i))) {
            n++;
            i--;
        }
        return n <= 2;
    }

    public static List<Issue> check(String text) {
        List<Issue> out = new ArrayList<>();
        if (text == null || text.trim().isEmpty()) return out;
        Matcher m;

        m = Pattern.compile(" {2,}").matcher(text);
        while (m.find()) add(out, m.start(), m.end(), m.group(), " ", "Лишний пробел: между словами нужен один.", true);

        m = Pattern.compile(" +([,.;:!?])").matcher(text);
        while (m.find()) {
            if (text.startsWith("..", m.start(1))) continue;
            add(out, m.start(), m.end(), m.group(), m.group(1), "Перед знаком препинания пробел не ставится.", true);
        }

        m = Pattern.compile("([,;:!?])(" + L + ")").matcher(text);
        while (m.find()) add(out, m.start(), m.end(), m.group(), m.group(1) + " " + m.group(2), "После знака препинания нужен пробел.", true);

        m = Pattern.compile("(" + L + ")\\.(" + L + ")").matcher(text);
        while (m.find()) {
            if (Character.isUpperCase(m.group(2).charAt(0)) && !abbrevBefore(text, m.start() + 1))
                add(out, m.start(), m.end(), m.group(), m.group(1) + ". " + m.group(2), "После точки нужен пробел, и новое предложение начинается с заглавной буквы.", true);
        }

        m = Pattern.compile("(^\\s*|[.!?]\\s+)([а-яё])", Pattern.MULTILINE).matcher(text);
        while (m.find()) {
            int dot = m.start(2) - 1;
            while (dot >= 0 && Character.isWhitespace(text.charAt(dot))) dot--;
            if (dot >= 0 && text.charAt(dot) == '.' && abbrevBefore(text, dot)) continue;
            String c = m.group(2);
            add(out, m.start(2), m.end(2), c, c.toUpperCase(Locale.ROOT), "Предложение начинается с заглавной буквы.", true);
        }

        String trimmed = text.replaceAll("\\s+$", "");
        if (!trimmed.isEmpty()) {
            char last = trimmed.charAt(trimmed.length() - 1);
            if (isLetter(last) || Character.isDigit(last)) {
                Issue i = new Issue();
                i.start = i.end = trimmed.length();
                i.found = "конец текста";
                i.repl = null;
                i.rule = "В конце предложения нужен знак: точка, вопросительный или восклицательный знак.";
                out.add(i);
            }
        }

        // по словам
        List<int[]> pos = new ArrayList<>();
        List<String> words = new ArrayList<>();
        m = WORD.matcher(text);
        while (m.find()) {
            pos.add(new int[]{m.start(), m.end()});
            words.add(m.group());
        }
        for (int k = 0; k < words.size(); k++) {
            String w = words.get(k);
            String lw = low(w);
            int s0 = pos.get(k)[0], e0 = pos.get(k)[1];
            String prev = k > 0 ? low(words.get(k - 1)) : "";
            boolean adjacentPrev = k > 0 && onlySpaces(text, pos.get(k - 1)[1], s0);

            // повтор слова
            if (adjacentPrev && prev.equals(lw) && lw.length() > 1 && !set("ну", "вот", "очень", "тише", "давай").contains(lw)) {
                add(out, pos.get(k - 1)[1], e0, text.substring(pos.get(k - 1)[1], e0), "", "Слово «" + w + "» повторяется подряд — один раз лишний.", false);
            }

            // частые ошибки
            String fix = MIS.get(lw);
            if (fix != null) {
                add(out, s0, e0, w, sameCase(w, fix), "Слово пишется иначе: «" + fix + "».", true);
                continue;
            }

            // -тся / -ться
            if (lw.length() >= 5 && lw.endsWith("ться") && SUBJ.contains(prev) && adjacentPrev) {
                String r = w.substring(0, w.length() - 4) + "тся";
                add(out, s0, e0, w, r, "Вопрос «что делает?» — значит «-тся» (мягкого знака нет).", true);
            } else if (lw.length() >= 5 && lw.endsWith("тся") && !lw.endsWith("ться") && TO_INF.contains(prev) && adjacentPrev && !prev.equals("учится")) {
                String r = w.substring(0, w.length() - 3) + "ться";
                add(out, s0, e0, w, r, "Вопрос «что делать?» — значит «-ться» (с мягким знаком).", true);
            }

            // жи-ши, ча-ща, чу-щу
            String zh = shipFix(lw);
            if (zh != null) {
                int idx = findShip(lw);
                String rep = w.substring(0, idx + 1) + zh + w.substring(idx + 2);
                add(out, s0, e0, w, rep, ruleShip(lw, idx), true);
            }

            // запятая перед союзом (мягкая подсказка)
            boolean sentStart = k == 0 || isSentenceStart(text, s0);
            if (!sentStart && !prev.isEmpty()) {
                boolean hasComma = commaBefore(text, s0);
                String conj = null;
                if (CONJ.contains(lw)) {
                    if (lw.equals("потому")) conj = (k + 1 < words.size() && low(words.get(k + 1)).equals("что")) ? "потому что" : null;
                    else conj = lw;
                } else if (CONTRAST.contains(lw)) conj = lw;
                if (conj != null && !hasComma && !PREP.contains(prev) && !SKIP_BEFORE_CONJ.contains(prev)
                    && !(lw.equals("что") && prev.equals("потому"))) {
                    Issue i = new Issue();
                    i.start = i.end = pos.get(k - 1)[1];
                    i.found = "перед «" + conj + "»";
                    i.repl = ",";
                    i.safe = false;
                    i.rule = "Возможно, перед «" + conj + "» нужна запятая (так бывает, когда это союз и начинается новая часть предложения).";
                    out.add(i);
                }
            }
            // вводное слово в начале предложения
            if (sentStart && INTRO.contains(lw) && k + 1 < words.size()) {
                int after = e0;
                if (after < text.length() && text.charAt(after) != ',' && text.charAt(after) != '.' && text.charAt(after) != '!' && text.charAt(after) != '?') {
                    Issue i = new Issue();
                    i.start = i.end = e0;
                    i.found = "после «" + w + "»";
                    i.repl = ",";
                    i.safe = false;
                    i.rule = "«" + w + "» в начале предложения обычно вводное слово — после него нужна запятая.";
                    out.add(i);
                }
            }
        }
        out.sort((a, b) -> a.start != b.start ? Integer.compare(a.start, b.start) : Integer.compare(a.end, b.end));
        return dedupe(out);
    }

    private static List<Issue> dedupe(List<Issue> in) {
        List<Issue> r = new ArrayList<>();
        for (Issue i : in) {
            boolean dup = false;
            for (Issue j : r) if (j.start == i.start && j.end == i.end && java.util.Objects.equals(j.repl, i.repl)) dup = true;
            if (!dup) r.add(i);
        }
        return r;
    }

    private static boolean onlySpaces(String t, int a, int b) {
        if (b < a) return false;
        for (int i = a; i < b; i++) if (t.charAt(i) != ' ') return false;
        return b > a;
    }

    private static boolean commaBefore(String t, int idx) {
        int i = idx - 1;
        while (i >= 0 && t.charAt(i) == ' ') i--;
        return i >= 0 && (t.charAt(i) == ',' || t.charAt(i) == '—' || t.charAt(i) == '-' || t.charAt(i) == '(' || t.charAt(i) == ':' || t.charAt(i) == ';');
    }

    private static boolean isSentenceStart(String t, int idx) {
        int i = idx - 1;
        while (i >= 0 && Character.isWhitespace(t.charAt(i))) i--;
        if (i < 0) return true;
        char c = t.charAt(i);
        return c == '.' || c == '!' || c == '?' || c == '\n' || c == '"' || c == '«';
    }

    private static void add(List<Issue> out, int s, int e, String found, String repl, String rule, boolean safe) {
        Issue i = new Issue();
        i.start = s;
        i.end = e;
        i.found = found;
        i.repl = repl;
        i.rule = rule;
        i.safe = safe;
        out.add(i);
    }

    private static final String[] SHIP_EXC = {"жюри", "парашют", "брошюр", "жюль", "шюз"};

    private static int findShip(String w) {
        for (String x : SHIP_EXC) if (w.contains(x)) return -1;
        Matcher m = Pattern.compile("([жш]ы|[чщ][яюы])").matcher(w);
        return m.find() ? m.start() : -1;
    }

    private static String shipFix(String lw) {
        int i = findShip(lw);
        if (i < 0) return null;
        char a = lw.charAt(i), b = lw.charAt(i + 1);
        if ((a == 'ж' || a == 'ш') && b == 'ы') return "и";
        if ((a == 'ч' || a == 'щ') && b == 'я') return "а";
        if ((a == 'ч' || a == 'щ') && b == 'ю') return "у";
        if ((a == 'ч' || a == 'щ') && b == 'ы') return "и";
        return null;
    }

    private static String ruleShip(String lw, int i) {
        char a = lw.charAt(i);
        char b = lw.charAt(i + 1);
        if (b == 'ы') return a == 'ж' || a == 'ш' ? "Правило: жи — ши пиши с буквой «и»." : "После «" + a + "» пишется «и», а не «ы».";
        if (b == 'я') return "Правило: ча — ща пиши с буквой «а».";
        return "Правило: чу — щу пиши с буквой «у».";
    }

    /** Применить все исправления, в том числе запятые-подсказки. */
    public static String applyAll(String text, List<Issue> issues) {
        return apply(text, issues, false);
    }

    /** Применить все безопасные исправления. */
    public static String applySafe(String text, List<Issue> issues) {
        return apply(text, issues, true);
    }

    private static String apply(String text, List<Issue> issues, boolean onlySafe) {
        List<Issue> use = new ArrayList<>();
        for (Issue i : issues) if ((i.safe || !onlySafe) && i.repl != null) use.add(i);
        use.sort((a, b) -> Integer.compare(b.start, a.start));
        StringBuilder sb = new StringBuilder(text);
        int lastStart = Integer.MAX_VALUE;
        for (Issue i : use) {
            if (i.end > lastStart) continue; // пересечение — пропускаем
            sb.replace(i.start, i.end, i.repl);
            lastStart = i.start;
        }
        return sb.toString();
    }

    // ---------- вставь букву / знак ----------

    public static final class Fill {
        public String text = "";
        public List<String> notes = new ArrayList<>();
        public int gaps = 0;
        public int solved = 0;
        public List<String> unsolved = new ArrayList<>(); // слова с пропуском, которые не решены словарём
    }

    private static final String SLOV =
        "альбом апельсин аптека багаж балкон баран барабан берёза билет богатый ботинки быстро вагон ветер ведро вокзал воробей ворона ворота "
        + "воскресенье восток город горох деревня дорога дежурный жёлтый завтрак заяц здравствуйте зелёный класс кастрюля картофель капуста карандаш "
        + "кровать килограмм коньки корова коридор костюм лопата лестница магазин малина молоко молоток морковь мороз неделя обед огурец одежда отец "
        + "пальто пассажир песок пирог платок погода потолок посуда правда праздник пятница работа ракета ребята россия салат самолёт сегодня сентябрь "
        + "скоро собака соловей спасибо среда сахар стакан суббота тарелка телефон топор трамвай трактор троллейбус тетрадь урожай ученик учитель футбол "
        + "хозяин хоккей чайник чемодан четверг шофёр шоссе шоколад щавель язык январь февраль апрель октябрь ноябрь декабрь август адрес аллея аэропорт "
        + "библиотека бульвар велосипед вестибюль винегрет вместе герой девочка диван директор договор зарядка кабинет календарь каникулы каравай карта кино "
        + "колокол колхоз комбайн компьютер конверт конфета концерт космонавт красивый лимон лыжи масло машина медведь металл метро мультфильм назад народ "
        + "обезьяна овощи огород олимпиада остров отдых охрана оценка пейзаж пенал пластилин площадь поезд портфель привет природа программа профессия "
        + "путешествие пшеница рабочий радио рисунок рассказ ромашка рюкзак свитер секунда сирень скамейка снегирь соревнование сосулька спектакль спортсмен "
        + "станция столовая сторож сумка танец творог театр телевизор термометр техника торт тренер турист улица универмаг фамилия фломастер фонарь фонтан "
        + "фотоаппарат яблоко цветок цирк чувство шахматы шампунь экзамен экскурсия экскаватор экран эскимо этаж эстафета юбка прийти коридор";

    private static final String[][] PROV = {
        {"вода", "воды"}, {"гора", "горы"}, {"трава", "травы"}, {"река", "реки"}, {"стена", "стены"}, {"лиса", "лисы"}, {"коза", "козы"},
        {"сова", "совы"}, {"роса", "росы"}, {"зима", "зимы"}, {"голова", "головы"}, {"борода", "бороды"}, {"нога", "ноги"}, {"рука", "руки"},
        {"глаза", "глаз"}, {"дома", "дом"}, {"города", "город"}, {"леса", "лес"}, {"моря", "море"}, {"поля", "поле"}, {"слова", "слово"},
        {"сады", "сад"}, {"дубы", "дуб"}, {"лесной", "лес"}, {"садовый", "сад"}, {"водяной", "вода"}, {"столы", "стол"}, {"снега", "снег"},
        {"хлеба", "хлеб"}, {"школа", "школьный"}, {"берега", "берег"}, {"вечера", "вечер"}, {"учителя", "учитель"}, {"холодный", "холод"},
        {"зовут", "зов"}, {"листья", "лист"}, {"окно", "окна"}, {"тропа", "тропы"}, {"плечо", "плечи"}, {"письмо", "письма"}, {"пятно", "пятна"}, {"крыло", "крылья"}, {"зубы", "зуб"}, {"мосты", "мост"}, {"птицы", "птица"}, {"девочки", "девочка"}, {"грибы", "гриб"}, {"цветы", "цветок"}
    };

    private static final String[][] RULES = {
        {"полагать", "корень -лаг- пишется перед «а» (лаг-/лож-): полагать"},
        {"положить", "корень -лож- пишется перед «ж»: положить"},
        {"собирать", "корень -бир- пишется перед суффиксом -а-: собирать"},
        {"соберу", "корень -бер- пишется без суффикса -а-: соберу"},
        {"касаться", "корень -кас- пишется перед «а»: касаться"},
        {"прикоснуться", "корень -косн- пишется перед «н»: прикоснуться"},
        {"приехать", "приставка при- значит приближение: приехать"},
        {"прибежать", "приставка при- значит приближение: прибежать"},
        {"прилететь", "приставка при- значит приближение: прилететь"},
        {"приклеить", "приставка при- значит присоединение: приклеить"},
        {"приморский", "приставка при- значит «около»: приморский"},
        {"пригород", "приставка при- значит «около»: пригород"},
        {"прекрасный", "приставка пре- значит «очень»: прекрасный"},
        {"премудрый", "приставка пре- значит «очень»: премудрый"},
        {"преодолеть", "приставка пре- значит «через»: преодолеть"},
        {"прекратить", "приставка пре- значит «прервать»: прекратить"},
        {"преграда", "приставка пре- значит «через»: преграда"}
    };

    private static final List<String[]> DICT = new ArrayList<>();

    private static void initDict() {
        if (!DICT.isEmpty()) return;
        for (String w : SLOV.split("\\s+")) if (!w.isEmpty()) DICT.add(new String[]{w, "словарное слово: написание нужно запомнить"});
        for (String[] p : PROV) DICT.add(new String[]{p[0], "проверочное слово: «" + p[1] + "» (под ударением буква ясна)"});
        for (String[] p : RULES) DICT.add(new String[]{p[0], "правило: " + p[1]});
    }

    public static int dictSize() {
        initDict();
        return DICT.size();
    }

    private static boolean isGapChar(char c) {
        return c == '…' || c == '_' || c == '.';
    }

    /** Подставляет буквы вместо «…», «..», «_» и знаки вместо «(,)». */
    public static Fill fill(String text) {
        initDict();
        Fill res = new Fill();
        if (text == null) return res;
        String t = text;

        // 1) знаки: «(,)», «( , )», «(.)», «(!)» …
        Pattern pm = Pattern.compile("\\s*\\(\\s*([,.!?;:—-]?)\\s*\\)\\s*");
        Matcher m = pm.matcher(t);
        StringBuilder sb = new StringBuilder();
        int last = 0;
        List<String> pnotes = new ArrayList<>();
        while (m.find()) {
            res.gaps++;
            String before = t.substring(0, m.start());
            String after = t.substring(m.end());
            Matcher pw = Pattern.compile("(" + L + "+(?:-" + L + "+)*)\\s*$").matcher(before);
            String prevW = pw.find() ? pw.group(1) : "";
            Matcher nw = Pattern.compile("^(" + L + "+(?:-" + L + "+)*)(?:\\s+(" + L + "+))?").matcher(after);
            String nextW = "", next2 = "";
            if (nw.find()) {
                nextW = nw.group(1);
                next2 = nw.group(2) == null ? "" : nw.group(2);
            }
            String decision = "";
            String why = "";
            String ln = low(nextW), lp = low(prevW);
            boolean endOfText = after.trim().isEmpty();
            boolean sentStartPrev = false;
            if (!prevW.isEmpty()) {
                Matcher ps = Pattern.compile("(^|[.!?]\\s+)" + Pattern.quote(prevW) + "\\s*$", Pattern.CASE_INSENSITIVE).matcher(before);
                sentStartPrev = ps.find();
            }
            boolean conjNext = !nextW.isEmpty() && (CONJ.contains(ln) || CONTRAST.contains(ln));
            if (endOfText) {
                int cut = Math.max(Math.max(before.lastIndexOf('.'), before.lastIndexOf('!')), before.lastIndexOf('?'));
                String sentence = before.substring(cut + 1);
                String firstW = "", lastW = "";
                Matcher qw = WORD.matcher(sentence);
                while (qw.find()) {
                    if (firstW.isEmpty()) firstW = low(qw.group());
                    lastW = low(qw.group());
                }
                boolean isQ = QW.contains(firstW) || QW.contains(lastW) || (" " + low(sentence) + " ").contains(" ли ");
                if (isQ) {
                    decision = "?";
                    why = "это вопрос (есть вопросительное слово) — в конце ставится «?»";
                } else {
                    decision = ".";
                    why = "в конце предложения ставится точка (если это вопрос или восклицание — «?» или «!»)";
                }
            } else if (sentStartPrev && INTRO.contains(lp)) {
                decision = ",";
                why = "«" + prevW + "» — вводное слово, его выделяют запятой";
            } else if (!nextW.isEmpty() && Character.isUpperCase(nextW.charAt(0)) && !sentStartPrev && !lp.isEmpty()) {
                decision = ".";
                why = "дальше с заглавной буквы начинается новое предложение (если это не имя) — ставим точку";
            } else if (conjNext && !PREP.contains(lp) && !SKIP_BEFORE_CONJ.contains(lp)) {
                if (!(ln.equals("потому") && !low(next2).equals("что"))) {
                    decision = ",";
                    why = "перед «" + (ln.equals("потому") ? "потому что" : nextW) + "» начинается новая часть предложения — нужна запятая";
                }
            }
            String note;
            if (decision.isEmpty()) note = "после «" + (prevW.isEmpty() ? "…" : prevW) + "» знак не нужен (по моим правилам)";
            else note = "после «" + (prevW.isEmpty() ? "…" : prevW) + "» → «" + decision + "»: " + why;
            pnotes.add(note);
            res.solved++;
            sb.append(t, last, m.start());
            if (decision.isEmpty()) sb.append(endOfText ? "" : " ");
            else sb.append(decision).append(endOfText ? "" : " ");
            last = m.end();
        }
        sb.append(t.substring(last));
        t = sb.toString();

        // 2) буквы
        StringBuilder out = new StringBuilder();
        int i = 0, n = t.length();
        List<String> lnotes = new ArrayList<>();
        while (i < n) {
            char c = t.charAt(i);
            boolean starts = isLetter(c) || c == '…' || c == '_' || (c == '.' && i + 1 < n && t.charAt(i + 1) == '.');
            if (!starts) {
                out.append(c);
                i++;
                continue;
            }
            int j = i;
            while (j < n) {
                char d = t.charAt(j);
                if (isLetter(d) || d == '…' || d == '_') j++;
                else if (d == '.' && ((j + 1 < n && t.charAt(j + 1) == '.') || (j > i && t.charAt(j - 1) == '.'))) j++;
                else break;
            }
            String tok = t.substring(i, j);
            i = j;
            // токен: список символов (буква или пропуск)
            List<Character> cs = new ArrayList<>();
            boolean hasGap = false;
            int k = 0;
            while (k < tok.length()) {
                char d = tok.charAt(k);
                if (d == '…') {
                    cs.add('?');
                    hasGap = true;
                    k++;
                } else if (d == '_') {
                    while (k < tok.length() && tok.charAt(k) == '_') k++;
                    cs.add('?');
                    hasGap = true;
                } else if (d == '.') {
                    while (k < tok.length() && tok.charAt(k) == '.') k++;
                    cs.add('?');
                    hasGap = true;
                } else {
                    cs.add(d);
                    k++;
                }
            }
            if (!hasGap) {
                out.append(tok);
                continue;
            }
            // пропуск в самом конце слова — окончание, не решаем
            if (cs.get(cs.size() - 1) == '?') {
                // если это многоточие после целого слова — оставляем как есть
                out.append(tok);
                continue;
            }
            res.gaps++;
            String solved = solveToken(cs);
            if (solved == null) {
                out.append(tok);
                res.unsolved.add(tok);
                lnotes.add("«" + tok + "» — такого слова нет в моём словаре, спроси ИИ ниже");
            } else if (solved.startsWith("?")) {
                out.append(tok);
                lnotes.add("«" + tok + "» — подходит несколько слов: " + solved.substring(1));
            } else {
                String[] parts = solved.split("\\|", 2);
                String word = parts[0];
                String note = parts[1];
                String shown = matchCase(tok, word, cs);
                out.append(shown);
                res.solved++;
                lnotes.add("«" + tok + "» → «" + shown + "»: " + note);
            }
        }
        res.text = out.toString();
        res.notes.addAll(lnotes);
        res.notes.addAll(pnotes);
        return res;
    }

    private static String matchCase(String tok, String word, List<Character> cs) {
        // слово подставлено целиком из словаря; регистр берём по первой букве токена
        String w = word;
        if (!tok.isEmpty() && Character.isUpperCase(tok.charAt(0))) w = Character.toUpperCase(w.charAt(0)) + w.substring(1);
        return w;
    }

    /** Возвращает «слово|пояснение», «?варианты» или null. Для словоформ подставляется основа + хвост. */
    private static String solveToken(List<Character> cs) {
        int n = cs.size();
        LinkedHashSet<String> answers = new LinkedHashSet<>();
        Map<String, String> noteOf = new HashMap<>();
        for (String[] e : DICT) {
            String w = e[0];
            String lw = w.replace('ё', 'е');
            int len = lw.length();
            for (int stem = len; stem >= Math.max(3, len - 1); stem--) {
                if (stem < len) {
                    char lastc = lw.charAt(len - 1);
                    if ("аяоеуюыиьй".indexOf(lastc) < 0) break;
                }
                if (n < stem || n > stem + 4) continue;
                if (stem == len && n != len) {
                    // допускаем окончание: n > len
                    if (n < len || n > len + 4) continue;
                }
                boolean ok = true;
                for (int i = 0; i < n && ok; i++) {
                    char tc = cs.get(i);
                    if (i < stem) {
                        if (tc != '?' && low(String.valueOf(tc)).charAt(0) != lw.charAt(i)) ok = false;
                    } else if (tc == '?') ok = false;
                }
                if (!ok) continue;
                StringBuilder rebuilt = new StringBuilder(w.substring(0, stem));
                for (int i = stem; i < n; i++) rebuilt.append(cs.get(i));
                String shown = rebuilt.toString();
                answers.add(shown);
                noteOf.put(shown, e[1]);
                break;
            }
        }
        if (answers.isEmpty()) return null;
        if (answers.size() == 1) {
            String a = answers.iterator().next();
            return a + "|" + noteOf.get(a);
        }
        return "?" + String.join(", ", answers);
    }
}
