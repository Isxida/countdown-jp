package jp.cdj;

import jakarta.servlet.http.HttpServletRequest;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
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

    private static final String COOKIE = "isxi";

    private final JdbcTemplate db;
    private final Timetable timetable = new Timetable();

    App(JdbcTemplate db) { this.db = db; }

    public static void main(String[] args) { SpringApplication.run(App.class, args); }

    // Behind Cloudflare the connecting address is Cloudflare's edge; the visitor's is in this header.
    // shortcut: trusted as sent, so someone reaching the server without Cloudflare could fake it; firewall the origin if that matters
    static String clientIp(HttpServletRequest req) {
        String cf = req.getHeader("CF-Connecting-IP");
        return cf != null && !cf.isBlank() && cf.length() <= 45 ? cf : req.getRemoteAddr();
    }

    // Owner = this browser's cookie, else the IP (one record per IP). Neither is ever sent back in a body.
    // A phone or proxy can change IP between two requests, so the IP alone is not enough.
    private Map<String, Object> own(String token, HttpServletRequest req) {
        var rows = db.queryForList("""
            select id, nickname, picks, token from main.cdj_pick
            where token = ? or ip = ?
            order by (token = ?) desc nulls last limit 1
            """, token, clientIp(req), token);
        return rows.isEmpty() ? null : rows.get(0);
    }

    private ResponseEntity<Map<String, Object>> reply(Map<String, Object> row, HttpServletRequest req) {
        String token = (String) row.remove("token");
        if (token == null) {
            token = UUID.randomUUID().toString();
            db.update("update main.cdj_pick set token = ? where id = ?", token, row.get("id"));
        }
        var cookie = ResponseCookie.from(COOKIE, token).httpOnly(true).secure(req.isSecure())
                .sameSite("Lax").path("/").maxAge(Duration.ofDays(120)).build();
        return ResponseEntity.ok().header(HttpHeaders.SET_COOKIE, cookie.toString()).body(row);
    }

    @GetMapping("/me")
    ResponseEntity<Map<String, Object>> me(@CookieValue(name = COOKIE, required = false) String token,
                                           HttpServletRequest req) {
        var row = own(token, req);
        return row == null ? ResponseEntity.noContent().build() : reply(row, req);
    }

    @GetMapping("/people")
    List<Map<String, Object>> people(@CookieValue(name = COOKIE, required = false) String token,
                                     HttpServletRequest req) {
        var row = own(token, req);
        if (row == null || !timetable.complete((String) row.get("picks")))
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Primero guarda tu timetable con los 5 días");
        return db.queryForList("select id, nickname, picks from main.cdj_pick order by lower(nickname)");
    }

    @PutMapping("/me")
    ResponseEntity<Map<String, Object>> save(@RequestBody Entry e,
                                             @CookieValue(name = COOKIE, required = false) String token,
                                             HttpServletRequest req) {
        String nick = e.nickname() == null ? "" : e.nickname().strip();
        if (nick.isEmpty() || nick.length() > 20) throw bad("El nickname debe tener entre 1 y 20 caracteres");
        String error = timetable.check(e.picks());
        if (error != null) throw bad(error);
        var row = own(token, req);
        try {
            if (row == null)
                db.update("""
                    insert into main.cdj_pick (ip, nickname, picks) values (?, ?, ?)
                    on conflict (ip) do update set nickname = excluded.nickname, picks = excluded.picks, updated_at = now()
                    """, clientIp(req), nick, String.join(",", e.picks()));
            else
                db.update("update main.cdj_pick set nickname = ?, picks = ?, updated_at = now() where id = ?",
                        nick, String.join(",", e.picks()), row.get("id"));
        } catch (DuplicateKeyException ex) {
            return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("error", "Ese nickname ya está en uso"));
        }
        return reply(own(token, req), req);
    }

    @ExceptionHandler
    ResponseEntity<Map<String, String>> onError(ResponseStatusException e) {
        return ResponseEntity.status(e.getStatusCode()).body(Map.of("error", e.getReason()));
    }

    private static ResponseStatusException bad(String msg) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, msg);
    }
}
