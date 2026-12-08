package jp.cdj;

import static org.junit.jupiter.api.Assertions.*;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

class ArtistsTest {
    @Test
    void everyShowHasACardAndJapaneseNamesHaveRomaji() throws Exception {
        var cards = new ObjectMapper().readTree(getClass().getResourceAsStream("/static/artists.json"));
        var days = new ObjectMapper().readTree(getClass().getResourceAsStream("/static/timetable.json"));
        for (var day : days)
            for (var stage : day.get("stages"))
                for (var show : stage) {
                    String name = show.get(2).asText();
                    assertTrue(cards.has(name), name);
                    if (!name.matches(".*[A-Za-z].*") && name.matches(".*[\\p{IsHiragana}\\p{IsKatakana}\\p{IsHan}].*"))
                        assertTrue(cards.get(name).has("r"), name);
                }
    }
}
