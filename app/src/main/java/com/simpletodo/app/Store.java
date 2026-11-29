package com.simpletodo.app;

import android.content.Context;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Set;

/**
 * 앱 데이터 전체를 JSON 파일 하나에 저장한다.
 * 카테고리, 할 일, 루틴(반복), 디데이.
 */
public final class Store {

    public static final class Category {
        public long id;
        public String name;
        public int color = PALETTE[0];
    }

    /** 기본 색상 (밝은 회색 바탕 위에서도 글자가 잘 보이는 진한 색) */
    public static final int[] PALETTE = {
            0xFF111111, 0xFF6B6B6B, 0xFFC0392B, 0xFFB34700,
            0xFF8A6A00, 0xFF2E7D32, 0xFF00796B, 0xFF1565C0,
            0xFF3949AB, 0xFF7B1FA2, 0xFFC2185B, 0xFF6D4C41
    };

    public static final class Todo {
        public long id;
        public long catId;
        public String title;
        public String date;      // yyyy-MM-dd
        public String time = ""; // HH:mm 또는 빈 문자열
        public boolean done;
    }

    public static final class Routine {
        public long id;
        public long catId;
        public String title;
        public String start = "";  // yyyy-MM-dd
        public String end = "";    // 빈 문자열이면 종료 없음
        public int days = 127;     // 월=1, 화=2, 수=4 ... 일=64
        public String time = "";
        public String memo = "";
        public boolean manual;     // true면 홈에서 탭해야 그날 할 일로 추가됨
    }

    public static final class Dday {
        public long id;
        public String title;
        public String date;
    }

    /** 하위 할 일 */
    public static final class Sub {
        public String title;
        public boolean done;
    }

    /**
     * 할 일 하나에 붙는 부가 정보 (할 일·루틴 하루치 공통, key로 연결).
     * 루틴 하루치는 이름·시간도 그날만 따로 바꿀 수 있다.
     */
    public static final class Extra {
        public String title = "";   // 루틴 하루치 이름 변경 (빈 문자열이면 루틴 이름)
        public String time;         // 루틴 하루치 시간 변경 (null이면 루틴 시간)
        public boolean remind;      // 시간 알림
        public String memo = "";
        public int spent;           // 타이머 누적 초
        public final List<Sub> subs = new ArrayList<>();

        boolean isEmpty() {
            return title.isEmpty() && time == null && !remind && memo.isEmpty() && spent == 0 && subs.isEmpty();
        }
    }

    /** 특정 날짜에 보여줄 항목 (할 일 또는 그날의 루틴) */
    public static final class Item {
        public String key;     // "t:<id>" 또는 "r:<routineId>|<date>"
        public long catId;
        public String title;
        public String time;
        public boolean done;
        public boolean routine;
        public long refId;
        public String date = "";
        public boolean remind;
        public String memo = "";
        public int spent;
        public List<Sub> subs = new ArrayList<>();
    }

    private static Store instance;

    private final Context app;
    private final File file;
    private long nextId = 1;

    public final List<Category> categories = new ArrayList<>();
    public final List<Todo> todos = new ArrayList<>();
    public final List<Routine> routines = new ArrayList<>();
    public final List<Dday> ddays = new ArrayList<>();
    public final Set<String> routineDone = new HashSet<>();
    public final Set<String> routineAdded = new HashSet<>();
    public final Set<String> routineSkipped = new HashSet<>();
    public final Map<String, Extra> extras = new HashMap<>();

    public static synchronized Store get(Context c) {
        if (instance == null) instance = new Store(c.getApplicationContext());
        return instance;
    }

    private Store(Context c) {
        app = c;
        file = new File(c.getFilesDir(), "data.json");
        load();
    }

    // ---------- 저장 / 불러오기 ----------

    private void seed() {
        categories.clear();
        String[] names = {"일상", "일정", "공부"};
        int[] colors = {PALETTE[0], PALETTE[7], PALETTE[5]};
        for (int i = 0; i < names.length; i++) {
            Category cat = new Category();
            cat.id = newId();
            cat.name = names[i];
            cat.color = colors[i];
            categories.add(cat);
        }
    }

    private synchronized void load() {
        if (!file.exists()) {
            seed();
            return;
        }
        try {
            String json = new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8);
            JSONObject o = new JSONObject(json);
            nextId = o.optLong("nextId", 1);

            JSONArray a = o.optJSONArray("categories");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                Category c = new Category();
                c.id = j.getLong("id");
                c.name = j.optString("name", "카테고리");
                c.color = j.optInt("color", PALETTE[0]);
                categories.add(c);
            }
            a = o.optJSONArray("todos");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                Todo t = new Todo();
                t.id = j.getLong("id");
                t.catId = j.optLong("catId");
                t.title = j.optString("title", "");
                t.date = j.optString("date", "");
                t.time = j.optString("time", "");
                t.done = j.optBoolean("done", false);
                todos.add(t);
            }
            a = o.optJSONArray("routines");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                Routine r = new Routine();
                r.id = j.getLong("id");
                r.catId = j.optLong("catId");
                r.title = j.optString("title", "");
                r.start = j.optString("start", "");
                r.end = j.optString("end", "");
                r.days = j.optInt("days", 127);
                r.time = j.optString("time", "");
                r.memo = j.optString("memo", "");
                r.manual = j.optBoolean("manual", false);
                routines.add(r);
            }
            a = o.optJSONArray("ddays");
            if (a != null) for (int i = 0; i < a.length(); i++) {
                JSONObject j = a.getJSONObject(i);
                Dday d = new Dday();
                d.id = j.getLong("id");
                d.title = j.optString("title", "");
                d.date = j.optString("date", "");
                ddays.add(d);
            }
            readSet(o.optJSONArray("routineDone"), routineDone);
            readSet(o.optJSONArray("routineAdded"), routineAdded);
            readSet(o.optJSONArray("routineSkipped"), routineSkipped);
            JSONObject ex = o.optJSONObject("extras");
            if (ex != null) {
                JSONArray names = ex.names();
                if (names != null) for (int i = 0; i < names.length(); i++) {
                    String key = names.getString(i);
                    JSONObject j = ex.getJSONObject(key);
                    Extra e = new Extra();
                    e.title = j.optString("title", "");
                    e.time = j.has("time") ? j.optString("time", "") : null;
                    e.remind = j.optBoolean("remind", false);
                    e.memo = j.optString("memo", "");
                    e.spent = j.optInt("spent", 0);
                    JSONArray subs = j.optJSONArray("subs");
                    if (subs != null) for (int k = 0; k < subs.length(); k++) {
                        JSONObject sj = subs.getJSONObject(k);
                        Sub sub = new Sub();
                        sub.title = sj.optString("t", "");
                        sub.done = sj.optBoolean("d", false);
                        e.subs.add(sub);
                    }
                    extras.put(key, e);
                }
            }
            if (categories.isEmpty()) seed();
        } catch (Exception e) {
            categories.clear();
            todos.clear();
            routines.clear();
            ddays.clear();
            seed();
        }
    }

    private static void readSet(JSONArray a, Set<String> out) throws Exception {
        if (a == null) return;
        for (int i = 0; i < a.length(); i++) out.add(a.getString(i));
    }

    public synchronized void save() {
        try {
            JSONObject o = new JSONObject();
            o.put("nextId", nextId);
            JSONArray a = new JSONArray();
            for (Category c : categories) {
                JSONObject j = new JSONObject();
                j.put("id", c.id);
                j.put("name", c.name);
                j.put("color", c.color);
                a.put(j);
            }
            o.put("categories", a);
            a = new JSONArray();
            for (Todo t : todos) {
                JSONObject j = new JSONObject();
                j.put("id", t.id);
                j.put("catId", t.catId);
                j.put("title", t.title);
                j.put("date", t.date);
                j.put("time", t.time);
                j.put("done", t.done);
                a.put(j);
            }
            o.put("todos", a);
            a = new JSONArray();
            for (Routine r : routines) {
                JSONObject j = new JSONObject();
                j.put("id", r.id);
                j.put("catId", r.catId);
                j.put("title", r.title);
                j.put("start", r.start);
                j.put("end", r.end);
                j.put("days", r.days);
                j.put("time", r.time);
                j.put("memo", r.memo);
                j.put("manual", r.manual);
                a.put(j);
            }
            o.put("routines", a);
            a = new JSONArray();
            for (Dday d : ddays) {
                JSONObject j = new JSONObject();
                j.put("id", d.id);
                j.put("title", d.title);
                j.put("date", d.date);
                a.put(j);
            }
            o.put("ddays", a);
            o.put("routineDone", new JSONArray(routineDone));
            o.put("routineAdded", new JSONArray(routineAdded));
            o.put("routineSkipped", new JSONArray(routineSkipped));
            JSONObject ex = new JSONObject();
            for (Map.Entry<String, Extra> en : extras.entrySet()) {
                Extra e = en.getValue();
                if (e.isEmpty()) continue;
                JSONObject j = new JSONObject();
                j.put("title", e.title);
                if (e.time != null) j.put("time", e.time);
                j.put("remind", e.remind);
                j.put("memo", e.memo);
                j.put("spent", e.spent);
                JSONArray subs = new JSONArray();
                for (Sub sub : e.subs) {
                    JSONObject sj = new JSONObject();
                    sj.put("t", sub.title);
                    sj.put("d", sub.done);
                    subs.put(sj);
                }
                j.put("subs", subs);
                ex.put(en.getKey(), j);
            }
            o.put("extras", ex);

            File tmp = new File(file.getPath() + ".tmp");
            Files.write(tmp.toPath(), o.toString().getBytes(StandardCharsets.UTF_8));
            if (!tmp.renameTo(file)) {
                Files.write(file.toPath(), o.toString().getBytes(StandardCharsets.UTF_8));
            }
        } catch (Exception ignored) {
        }
        Widgets.updateAll(app);
        Reminders.reschedule(app);
    }

    public synchronized long newId() {
        return nextId++;
    }

    // ---------- 조회 ----------

    public static int dayBit(LocalDate d) {
        return 1 << (d.getDayOfWeek().getValue() - 1);
    }

    public static boolean isActive(Routine r, LocalDate d) {
        String ds = d.toString();
        if (!r.start.isEmpty() && ds.compareTo(r.start) < 0) return false;
        if (!r.end.isEmpty() && ds.compareTo(r.end) > 0) return false;
        return (r.days & dayBit(d)) != 0;
    }

    public synchronized List<Item> itemsFor(LocalDate d) {
        String ds = d.toString();
        List<Item> out = new ArrayList<>();
        for (Routine r : routines) {
            if (!isActive(r, d)) continue;
            String k = r.id + "|" + ds;
            if (routineSkipped.contains(k)) continue;
            if (r.manual && !routineAdded.contains(k)) continue;
            Item it = new Item();
            it.key = "r:" + k;
            it.catId = r.catId;
            it.title = r.title;
            it.time = r.time;
            it.done = routineDone.contains(k);
            it.routine = true;
            it.refId = r.id;
            it.date = ds;
            Extra e = extras.get(it.key);
            if (e != null) {
                if (!e.title.isEmpty()) it.title = e.title;
                if (e.time != null) it.time = e.time;
            }
            applyExtra(it);
            out.add(it);
        }
        for (Todo t : todos) {
            if (!ds.equals(t.date)) continue;
            Item it = new Item();
            it.key = "t:" + t.id;
            it.catId = t.catId;
            it.title = t.title;
            it.time = t.time;
            it.done = t.done;
            it.routine = false;
            it.refId = t.id;
            it.date = ds;
            applyExtra(it);
            out.add(it);
        }
        // 시간이 있는 항목은 시간순, 없는 항목은 뒤에 추가한 순서대로
        Collections.sort(out, (x, y) -> sortKey(x).compareTo(sortKey(y)));
        return out;
    }

    private void applyExtra(Item it) {
        Extra e = extras.get(it.key);
        if (e == null) return;
        it.remind = e.remind;
        it.memo = e.memo;
        it.spent = e.spent;
        it.subs = new ArrayList<>(e.subs);
    }

    /** 보관함: 날짜가 없는 할 일 */
    public synchronized List<Todo> archived() {
        List<Todo> out = new ArrayList<>();
        for (Todo t : todos) if (t.date == null || t.date.isEmpty()) out.add(t);
        return out;
    }

    private static String sortKey(Item i) {
        return (i.time == null || i.time.isEmpty()) ? "99:99" : i.time;
    }

    /** 수동 루틴 중 그날 아직 추가하지 않은 것 */
    public synchronized List<Routine> manualSuggestions(LocalDate d, long catId) {
        String ds = d.toString();
        List<Routine> out = new ArrayList<>();
        for (Routine r : routines) {
            if (!r.manual || r.catId != catId || !isActive(r, d)) continue;
            String k = r.id + "|" + ds;
            if (routineAdded.contains(k) || routineSkipped.contains(k)) continue;
            out.add(r);
        }
        return out;
    }

    /** 하루 요약: 완료 수, 전체 수, 완료한 할 일의 카테고리 색 (카테고리 순서, 중복 없이) */
    public static final class DayStat {
        public int done;
        public int total;
        public int[] colors = new int[0];
    }

    public synchronized DayStat stat(LocalDate d) {
        List<Item> items = itemsFor(d);
        DayStat st = new DayStat();
        st.total = items.size();
        List<Integer> cols = new ArrayList<>();
        for (Category c : categories) {
            boolean any = false;
            for (Item i : items) {
                if (i.done && i.catId == c.id) any = true;
            }
            if (any) cols.add(c.color);
        }
        for (Item i : items) if (i.done) st.done++;
        st.colors = new int[cols.size()];
        for (int k = 0; k < cols.size(); k++) st.colors[k] = cols.get(k);
        return st;
    }

    /** {완료 수, 전체 수} */
    public int[] counts(LocalDate d) {
        List<Item> items = itemsFor(d);
        int done = 0;
        for (Item i : items) if (i.done) done++;
        return new int[]{done, items.size()};
    }

    public synchronized Category category(long id) {
        for (Category c : categories) if (c.id == id) return c;
        return null;
    }

    public synchronized int colorOf(long catId) {
        Category c = category(catId);
        return c == null ? PALETTE[0] : c.color;
    }

    /** 새 카테고리에 줄 색: 아직 안 쓴 기본 색 중 첫 번째 */
    public synchronized int nextColor() {
        for (int col : PALETTE) {
            boolean used = false;
            for (Category c : categories) if (c.color == col) used = true;
            if (!used) return col;
        }
        return PALETTE[categories.size() % PALETTE.length];
    }

    public synchronized Todo todo(long id) {
        for (Todo t : todos) if (t.id == id) return t;
        return null;
    }

    public synchronized Routine routine(long id) {
        for (Routine r : routines) if (r.id == id) return r;
        return null;
    }

    /** 오늘 이후 가장 가까운 디데이 (없으면 null) */
    public synchronized Dday nextDday(LocalDate today) {
        Dday best = null;
        String ts = today.toString();
        for (Dday d : ddays) {
            if (d.date.compareTo(ts) < 0) continue;
            if (best == null || d.date.compareTo(best.date) < 0) best = d;
        }
        return best;
    }

    // ---------- 변경 ----------

    public synchronized void toggle(String key) {
        if (key.startsWith("t:")) {
            try {
                Todo t = todo(Long.parseLong(key.substring(2)));
                if (t != null) t.done = !t.done;
            } catch (NumberFormatException ignored) {
            }
        } else if (key.startsWith("r:")) {
            String k = key.substring(2);
            if (!routineDone.remove(k)) routineDone.add(k);
        }
        save();
    }

    public synchronized Todo addTodo(long catId, String title, LocalDate date) {
        Todo t = new Todo();
        t.id = newId();
        t.catId = catId;
        t.title = title;
        t.date = date.toString();
        todos.add(t);
        save();
        return t;
    }

    public synchronized void deleteTodo(long id) {
        Todo t = todo(id);
        if (t != null) todos.remove(t);
        extras.remove("t:" + id);
        save();
    }

    /** 부가 정보 (없으면 새로 만듦) */
    public synchronized Extra extra(String key) {
        Extra e = extras.get(key);
        if (e == null) {
            e = new Extra();
            extras.put(key, e);
        }
        return e;
    }

    private static String routineDayKey(Item it) {
        return it.key.substring(2); // "<routineId>|<date>"
    }

    /**
     * 할 일을 다른 날로 옮기기. date가 null이면 보관함(날짜 없음)으로.
     * 루틴 하루치는 그날을 건너뛰고 같은 내용의 일반 할 일을 만든다.
     */
    public synchronized void moveItem(Item it, LocalDate to) {
        String target = to == null ? "" : to.toString();
        if (!it.routine) {
            Todo t = todo(it.refId);
            if (t != null) {
                t.date = target;
                t.done = false;
            }
        } else {
            Todo t = new Todo();
            t.id = newId();
            t.catId = it.catId;
            t.title = it.title;
            t.time = it.time == null ? "" : it.time;
            t.date = target;
            todos.add(t);
            Extra old = extras.remove(it.key);
            if (old != null) {
                old.title = "";
                old.time = null;
                extras.put("t:" + t.id, old);
            }
            String k = routineDayKey(it);
            routineSkipped.add(k);
            routineAdded.remove(k);
            routineDone.remove(k);
        }
        save();
    }

    public synchronized void renameItem(Item it, String title) {
        if (!it.routine) {
            Todo t = todo(it.refId);
            if (t != null) t.title = title;
        } else {
            Routine r = routine(it.refId);
            extra(it.key).title = (r != null && r.title.equals(title)) ? "" : title;
        }
        save();
    }

    /** 시간 설정 (time 빈 문자열이면 시간 없음). remind면 그 시간에 알림 */
    public synchronized void setTime(Item it, String time, boolean remind) {
        if (!it.routine) {
            Todo t = todo(it.refId);
            if (t != null) t.time = time;
        } else {
            extra(it.key).time = time;
        }
        extra(it.key).remind = remind && !time.isEmpty();
        save();
    }

    /** 홈에서 삭제: 할 일은 삭제, 루틴은 그날만 건너뛰기 */
    public synchronized void deleteItem(Item it) {
        if (!it.routine) {
            deleteTodo(it.refId);
        } else {
            extras.remove(it.key);
            LocalDate d = LocalDate.parse(it.date);
            skipRoutine(it.refId, d);
        }
    }

    public synchronized void toggleSub(String key, int index) {
        Extra e = extra(key);
        if (index >= 0 && index < e.subs.size()) e.subs.get(index).done = !e.subs.get(index).done;
        save();
    }

    public synchronized void addSpent(String key, int seconds) {
        if (seconds <= 0) return;
        extra(key).spent += seconds;
        save();
    }

    public synchronized void addManualRoutine(long routineId, LocalDate d) {
        routineAdded.add(routineId + "|" + d);
        save();
    }

    public synchronized void skipRoutine(long routineId, LocalDate d) {
        String k = routineId + "|" + d;
        routineSkipped.add(k);
        routineAdded.remove(k);
        routineDone.remove(k);
        save();
    }

    /**
     * 루틴 삭제. keepCompleted가 true면 지금까지 완료한 날은
     * 일반 할 일(완료됨)로 바꿔서 기록을 남긴다.
     */
    public synchronized void deleteRoutine(long id, boolean keepCompleted) {
        Routine r = routine(id);
        if (r != null && keepCompleted) {
            String pre = id + "|";
            for (String k : routineDone) {
                if (!k.startsWith(pre)) continue;
                Todo t = new Todo();
                t.id = newId();
                t.catId = r.catId;
                t.title = r.title;
                t.date = k.substring(pre.length());
                t.time = r.time;
                t.done = true;
                Extra e = extras.remove("r:" + k);
                if (e != null) {
                    if (!e.title.isEmpty()) t.title = e.title;
                    if (e.time != null) t.time = e.time;
                    e.title = "";
                    e.time = null;
                    e.remind = false;
                    extras.put("t:" + t.id, e);
                }
                todos.add(t);
            }
        }
        if (r != null) routines.remove(r);
        String rkey = "r:" + id + "|";
        extras.keySet().removeIf(s -> s.startsWith(rkey));
        String prefix = id + "|";
        routineDone.removeIf(s -> s.startsWith(prefix));
        routineAdded.removeIf(s -> s.startsWith(prefix));
        routineSkipped.removeIf(s -> s.startsWith(prefix));
        save();
    }

    public synchronized void deleteCategory(long id) {
        Category c = category(id);
        if (c == null || categories.size() <= 1) return;
        categories.remove(c);
        for (Todo t : todos) if (t.catId == id) extras.remove("t:" + t.id);
        todos.removeIf(t -> t.catId == id);
        List<Long> gone = new ArrayList<>();
        for (Routine r : routines) if (r.catId == id) gone.add(r.id);
        for (Long rid : gone) {
            Routine r = routine(rid);
            if (r != null) routines.remove(r);
            String prefix = rid + "|";
            routineDone.removeIf(s -> s.startsWith(prefix));
            routineAdded.removeIf(s -> s.startsWith(prefix));
            routineSkipped.removeIf(s -> s.startsWith(prefix));
            String rkey = "r:" + prefix;
            extras.keySet().removeIf(s -> s.startsWith(rkey));
        }
        save();
    }
}
