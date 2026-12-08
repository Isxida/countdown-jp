package jp.cdj;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;

/** Same timetable.json the page draws, used to reject invented or overlapping picks. */
class Timetable {
    private record Show(String day, int start, int end, String name) {}

    final Map<String, Show> shows = new HashMap<>();

    Timetable() {
        try (var in = getClass().getResourceAsStream("/static/timetable.json")) {
            for (var day : new ObjectMapper().readTree(in)) {
                String date = day.get("date").asText();
                int stage = 0;
                for (var column : day.get("stages")) {
                    for (var s : column) {
                        String[] hm = s.get(0).asText().split(":");
                        int start = Integer.parseInt(hm[0]) * 60 + Integer.parseInt(hm[1]);
                        shows.put(date + "-" + stage + "-" + start,
                                new Show(date, start, start + s.get(1).asInt(), s.get(2).asText()));
                    }
                    stage++;
                }
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** True when the saved picks cover every festival day. */
    boolean complete(String picks) {
        var days = new HashSet<String>();
        for (String id : picks.split(",")) if (shows.containsKey(id)) days.add(shows.get(id).day);
        return days.size() == shows.values().stream().map(Show::day).distinct().count();
    }

    /** Returns null when valid, otherwise the reason. */
    String check(List<String> ids) {
        if (ids == null || ids.size() > shows.size()) return "Selección inválida";
        var seen = new ArrayList<Show>();
        for (String id : ids) {
            Show a = shows.get(id);
            if (a == null) return "Artista desconocido";
            for (Show b : seen)
                if (a.day.equals(b.day) && a.start < b.end && b.start < a.end)
                    return "Choque de horario: " + a.name + " / " + b.name;
            seen.add(a);
        }
        return null;
    }
}
