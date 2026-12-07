package ai.elthoria.services.combat;

import ai.elthoria.models.npc.NPC;
import ai.elthoria.models.npc.Offense;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Recorded stat-block ground allowance only; never guesses effective PC speed or special movement. */
@Component
public class NpcMovementAuthority {
    private static final Pattern LAND = Pattern.compile("([0-9]{1,4})\\s+ft\\.?", Pattern.CASE_INSENSITIVE);
    private static final Pattern SPACE = Pattern.compile("5\\s+ft\\.?", Pattern.CASE_INSENSITIVE);

    public int allowance(NPC npc) {
        Offense offense = npc.getOffense();
        if (offense == null || npc.getLand() == null || !empty(offense.getSpeedMod()) || !empty(offense.getOffenseNote())
                || offense.getSpace() == null || !SPACE.matcher(offense.getSpace().trim()).matches()
                || npc.getSize() == null || !(npc.getSize().equalsIgnoreCase("Small") || npc.getSize().equalsIgnoreCase("Medium")))
            throw new IllegalArgumentException("Recorded ordinary ground speed and a Small/Medium five-foot footprint are required");
        var source = LAND.matcher(npc.getLand().trim());
        if (!source.matches()) throw new IllegalArgumentException("Ground speed has unsupported modifiers or no explicit feet unit");
        int feet = Integer.parseInt(source.group(1));
        if (feet < 5 || feet > 1000 || feet % 5 != 0 || offense.getSpeed() != feet)
            throw new IllegalArgumentException("Recorded land and offense speeds must agree on a bounded five-foot increment");
        return feet;
    }

    public List<Object> revisionInputs(NPC npc) {
        Offense offense = npc.getOffense();
        return Arrays.asList(npc.getSize(), npc.getLand(), offense == null ? null : Arrays.asList(
                offense.getSpeed(), offense.getSpeedMod(), offense.getSpace(), offense.getOffenseNote()));
    }

    private static boolean empty(String value) { return value == null || value.isBlank() || value.trim().equals("-") || value.trim().equals("—"); }
}
