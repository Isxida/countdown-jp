package jp.cdj;

import jakarta.servlet.http.HttpServletRequest;
import java.util.List;
import java.util.Map;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@SpringBootApplication
@RestController
@RequestMapping("/api")
public class App {
    public record Entry(String nickname, List<String> picks) {}

    private final JdbcTemplate db;
    private final Timetable timetable = new Timetable();

    App(JdbcTemplate db) { this.db = db; }

    public static void main(String[] args) { SpringApplication.run(App.class, args); }

    // The IP is the identity: it is never sent back to any client.
    @GetMapping("/me")
    ResponseEntity<Map<String, Object>> me(HttpServletRequest req) {
        var rows = db.queryForList("select id, nickname, picks from main.cdj_pick where ip = ?", req.getRemoteAddr());
        return rows.isEmpty() ? ResponseEntity.noContent().build() : ResponseEntity.ok(rows.get(0));
    }

    @GetMapping("/people")
    List<Map<String, Object>> people(HttpServletRequest req) {
        var own = db.queryForList("select picks from main.cdj_pick where ip = ?", String.class, req.getRemoteAddr());
        if (own.isEmpty() || !timetable.complete(own.get(0)))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Primero guarda tu timetable con los 5 días");
        return db.queryForList("select id, nickname, picks from main.cdj_pick order by lower(nickname)");
    }

    @PutMapping("/me")
    ResponseEntity<Map<String, Object>> save(@RequestBody Entry e, HttpServletRequest req) {
        String nick = e.nickname() == null ? "" : e.nickname().strip();
        if (nick.isEmpty() || nick.length() > 20) throw bad("El nickname debe tener entre 1 y 20 caracteres");
        String error = timetable.check(e.picks());
        if (error != null) throw bad(error);
        try {
            db.update("""
                insert into main.cdj_pick (ip, nickname, picks) values (?, ?, ?)
                on conflict (ip) do update set nickname = excluded.nickname, picks = excluded.picks, updated_at = now()
                """, req.getRemoteAddr(), nick, String.join(",", e.picks()));
        } catch (DuplicateKeyException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Ese nickname ya está en uso"));
        }
        return me(req);
    }

    @ExceptionHandler
    ResponseEntity<Map<String, String>> onError(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", e.getReason()));
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }
}
