package com.sasha.schedule;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Небольшой школьный словарь для перевода без интернета (запасной вариант). */
public final class Dict {
    private Dict() {}

    private static final String DATA =
        "я=I;ты=you;он=he;она=she;оно=it;мы=we;вы=you;они=they;мой=my;твой=your;его=his;её=her;наш=our;их=their;"
        + "это=this;то=that;здесь=here;там=there;кто=who;что=what;где=where;когда=when;почему=why;как=how;сколько=how many;какой=which;"
        + "и=and;но=but;или=or;потому что=because;если=if;тогда=then;очень=very;много=many;мало=few;все=all;каждый=every;другой=other;"
        + "да=yes;нет=no;не=not;пожалуйста=please;спасибо=thank you;привет=hello;пока=goodbye;извините=sorry;"
        + "быть=be;есть=is;иметь=have;делать=do;идти=go;ходить=go;приходить=come;видеть=see;смотреть=look;слышать=hear;слушать=listen;"
        + "говорить=speak;сказать=say;читать=read;писать=write;учить=learn;изучать=study;учиться=study;знать=know;понимать=understand;думать=think;"
        + "хотеть=want;любить=love;нравиться=like;помогать=help;работать=work;играть=play;жить=live;есть кушать=eat;пить=drink;спать=sleep;"
        + "брать=take;давать=give;покупать=buy;продавать=sell;открывать=open;закрывать=close;начинать=begin;заканчивать=finish;"
        + "бежать=run;плавать=swim;петь=sing;танцевать=dance;рисовать=draw;готовить=cook;мыть=wash;ждать=wait;искать=search;находить=find;"
        + "спрашивать=ask;отвечать=answer;звонить=call;путешествовать=travel;отдыхать=rest;гулять=walk;"
        + "школа=school;класс=class;урок=lesson;учитель=teacher;ученик=pupil;студент=student;друг=friend;подруга=friend;одноклассник=classmate;"
        + "книга=book;тетрадь=notebook;ручка=pen;карандаш=pencil;линейка=ruler;рюкзак=bag;парта=desk;доска=board;портфель=bag;"
        + "задание=task;упражнение=exercise;вопрос=question;ответ=answer;слово=word;предложение=sentence;текст=text;перевод=translation;"
        + "оценка=mark;экзамен=exam;тест=test;домашнее задание=homework;перемена=break;расписание=timetable;"
        + "математика=maths;физика=physics;химия=chemistry;биология=biology;география=geography;история=history;литература=literature;"
        + "информатика=computer science;английский=English;русский=Russian;язык=language;музыка=music;рисование=art;"
        + "семья=family;мама=mother;папа=father;мать=mother;отец=father;брат=brother;сестра=sister;бабушка=grandmother;дедушка=grandfather;"
        + "сын=son;дочь=daughter;ребёнок=child;дети=children;мальчик=boy;девочка=girl;человек=person;люди=people;мужчина=man;женщина=woman;"
        + "дом=house;квартира=flat;комната=room;кухня=kitchen;ванная=bathroom;спальня=bedroom;окно=window;дверь=door;стол=table;стул=chair;"
        + "кровать=bed;диван=sofa;лампа=lamp;ключ=key;стена=wall;пол=floor;крыша=roof;сад=garden;двор=yard;улица=street;город=city;село=village;"
        + "страна=country;мир=world;море=sea;река=river;озеро=lake;гора=mountain;лес=forest;поле=field;остров=island;пляж=beach;"
        + "небо=sky;солнце=sun;луна=moon;звезда=star;облако=cloud;дождь=rain;снег=snow;ветер=wind;погода=weather;тепло=warm;холодно=cold;"
        + "жарко=hot;земля=earth;вода=water;огонь=fire;воздух=air;камень=stone;дерево=tree;цветок=flower;трава=grass;"
        + "собака=dog;кошка=cat;птица=bird;рыба=fish;лошадь=horse;корова=cow;свинья=pig;курица=chicken;мышь=mouse;медведь=bear;волк=wolf;лиса=fox;"
        + "заяц=rabbit;слон=elephant;лев=lion;тигр=tiger;обезьяна=monkey;животное=animal;"
        + "еда=food;хлеб=bread;молоко=milk;сыр=cheese;масло=butter;яйцо=egg;мясо=meat;суп=soup;каша=porridge;сахар=sugar;соль=salt;чай=tea;кофе=coffee;"
        + "сок=juice;яблоко=apple;банан=banana;апельсин=orange;лимон=lemon;виноград=grapes;картошка=potato;помидор=tomato;огурец=cucumber;"
        + "морковь=carrot;лук=onion;шоколад=chocolate;мороженое=ice cream;торт=cake;завтрак=breakfast;обед=lunch;ужин=dinner;"
        + "одежда=clothes;рубашка=shirt;платье=dress;брюки=trousers;куртка=jacket;пальто=coat;шапка=hat;шарф=scarf;носки=socks;обувь=shoes;ботинки=boots;"
        + "красный=red;синий=blue;голубой=light blue;зелёный=green;жёлтый=yellow;оранжевый=orange;чёрный=black;белый=white;серый=grey;розовый=pink;"
        + "коричневый=brown;фиолетовый=purple;цвет=colour;"
        + "большой=big;маленький=small;длинный=long;короткий=short;высокий=tall;низкий=low;широкий=wide;узкий=narrow;толстый=thick;тонкий=thin;"
        + "новый=new;старый=old;молодой=young;хороший=good;плохой=bad;красивый=beautiful;добрый=kind;злой=angry;умный=clever;весёлый=funny;"
        + "грустный=sad;счастливый=happy;усталый=tired;голодный=hungry;быстрый=fast;медленный=slow;лёгкий=easy;трудный=difficult;важный=important;"
        + "интересный=interesting;скучный=boring;вкусный=tasty;чистый=clean;грязный=dirty;сильный=strong;слабый=weak;богатый=rich;бедный=poor;"
        + "правильный=right;неправильный=wrong;первый=first;второй=second;третий=third;последний=last;"
        + "один=one;два=two;три=three;четыре=four;пять=five;шесть=six;семь=seven;восемь=eight;девять=nine;десять=ten;двадцать=twenty;тридцать=thirty;"
        + "сто=hundred;тысяча=thousand;ноль=zero;"
        + "сегодня=today;вчера=yesterday;завтра=tomorrow;сейчас=now;утро=morning;день=day;вечер=evening;ночь=night;неделя=week;месяц=month;год=year;"
        + "час=hour;минута=minute;время=time;понедельник=Monday;вторник=Tuesday;среда=Wednesday;четверг=Thursday;пятница=Friday;суббота=Saturday;"
        + "воскресенье=Sunday;январь=January;февраль=February;март=March;апрель=April;май=May;июнь=June;июль=July;август=August;сентябрь=September;"
        + "октябрь=October;ноябрь=November;декабрь=December;весна=spring;лето=summer;осень=autumn;зима=winter;"
        + "всегда=always;никогда=never;часто=often;иногда=sometimes;уже=already;ещё=still;скоро=soon;рано=early;поздно=late;"
        + "в=in;на=on;под=under;над=over;за=behind;перед=in front of;около=near;между=between;с=with;без=without;для=for;от=from;до=until;к=to;по=on;о=about;"
        + "машина=car;автобус=bus;поезд=train;самолёт=plane;корабль=ship;велосипед=bike;дорога=road;мост=bridge;станция=station;аэропорт=airport;"
        + "магазин=shop;рынок=market;больница=hospital;аптека=chemist;библиотека=library;музей=museum;театр=theatre;кино=cinema;парк=park;банк=bank;"
        + "почта=post office;ресторан=restaurant;кафе=cafe;стадион=stadium;"
        + "телефон=phone;компьютер=computer;интернет=internet;игра=game;фильм=film;песня=song;картина=picture;фото=photo;письмо=letter;"
        + "деньги=money;цена=price;подарок=present;праздник=holiday;день рождения=birthday;работа=job;врач=doctor;повар=cook;водитель=driver;"
        + "голова=head;глаз=eye;нос=nose;рот=mouth;ухо=ear;рука=hand;нога=leg;спина=back;сердце=heart;зуб=tooth;волосы=hair;лицо=face;тело=body;"
        + "здоровье=health;болезнь=illness;жизнь=life;любовь=love;дружба=friendship;мечта=dream;проблема=problem;идея=idea;"
        + "футбол=football;баскетбол=basketball;теннис=tennis;спорт=sport;хобби=hobby;"
        + "хорошо=well;плохо=badly;вместе=together;один раз=once;снова=again;тоже=also;только=only;"
        + "доброе утро=good morning;добрый день=good afternoon;добрый вечер=good evening;спокойной ночи=good night;до свидания=goodbye;"
        + "люблю=love;любит=loves;читает=reads;пишет=writes;играет=plays;живёт=lives;работает=works;хочу=want;хочет=wants;иду=go;идёт=goes;есть=is;"
        + "меня зовут=my name is;как дела=how are you;"
        + "треугольник=triangle;круг=circle;квадрат=square;прямоугольник=rectangle;линия=line;точка=point;угол=angle;число=number;"
        + "энергия=energy;сила=force;скорость=speed;масса=mass;вещество=substance;атом=atom;"
        ;

    private static Map<String, String> ru2en;
    private static Map<String, String> en2ru;
    private static final String[] ENDS = {
        "ами", "ями", "ого", "его", "ому", "ему", "ыми", "ими", "ой", "ей", "ом", "ем", "ах", "ях", "ов", "ев",
        "ые", "ие", "ых", "их", "ым", "им", "ая", "яя", "ое", "ее", "ую", "юю", "ть", "ет", "ют", "ит", "ят",
        "а", "я", "у", "ю", "ы", "и", "е", "о", "ь", "й"
    };

    private static void init() {
        if (ru2en != null) return;
        ru2en = new HashMap<>();
        en2ru = new HashMap<>();
        for (String p : DATA.split(";")) {
            int i = p.indexOf('=');
            if (i <= 0) continue;
            String ru = norm(p.substring(0, i));
            String en = p.substring(i + 1).trim();
            if (ru.isEmpty() || en.isEmpty()) continue;
            if (!ru2en.containsKey(ru)) ru2en.put(ru, en);
            String ek = en.toLowerCase(Locale.ROOT);
            if (!en2ru.containsKey(ek)) en2ru.put(ek, p.substring(0, i).trim());
        }
    }

    private static String norm(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replace('ё', 'е');
    }

    private static String stem(String w) {
        for (String e : ENDS) {
            if (w.length() - e.length() >= 3 && w.endsWith(e)) return w.substring(0, w.length() - e.length());
        }
        return w;
    }

    private static String findRu(String w) {
        String n = norm(w);
        String r = ru2en.get(n);
        if (r != null) return r;
        String st = stem(n);
        for (Map.Entry<String, String> en : ru2en.entrySet()) {
            String k = en.getKey();
            if (k.indexOf(' ') < 0 && (k.equals(st) || stem(k).equals(st))) return en.getValue();
        }
        return null;
    }

    private static String findEn(String w) {
        String n = w.trim().toLowerCase(Locale.ROOT);
        if (n.equals("the") || n.equals("a") || n.equals("an")) return "";
        String r = en2ru.get(n);
        if (r != null) return r;
        String[] cut = {"ing", "ed", "es", "s"};
        for (String c : cut) {
            if (n.length() > c.length() + 2 && n.endsWith(c)) {
                String b = n.substring(0, n.length() - c.length());
                r = en2ru.get(b);
                if (r == null) r = en2ru.get(b + "e");
                if (r != null) return r;
            }
        }
        return null;
    }

    /** Результат: text — перевод; full — все слова найдены. */
    public static final class Res {
        public String text = "";
        public boolean full = true;
        public boolean any = false;
    }

    public static Res translate(String src, boolean ruToEn) {
        init();
        Res res = new Res();
        String t = src.trim();
        if (t.isEmpty()) return res;
        if (ruToEn) {
            String phrase = ru2en.get(norm(t.replaceAll("[.!?,]+$", "")));
            if (phrase != null) {
                res.text = phrase;
                res.any = true;
                return res;
            }
        } else {
            String phrase = en2ru.get(t.toLowerCase(Locale.ROOT).replaceAll("[.!?,]+$", ""));
            if (phrase != null) {
                res.text = phrase;
                res.any = true;
                return res;
            }
        }
        StringBuilder sb = new StringBuilder();
        String[] parts = t.split("(?<=[\\s.,!?;:])|(?=[\\s.,!?;:])");
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (p.matches("[\\s.,!?;:]+")) {
                sb.append(p);
                continue;
            }
            String tr = ruToEn ? findRu(p) : findEn(p);
            if (tr == null) {
                res.full = false;
                sb.append('[').append(p).append(']');
            } else {
                res.any = true;
                sb.append(tr);
            }
        }
        res.text = sb.toString().replaceAll(" {2,}", " ").trim();
        return res;
    }

    public static int size() {
        init();
        return ru2en.size();
    }
}
