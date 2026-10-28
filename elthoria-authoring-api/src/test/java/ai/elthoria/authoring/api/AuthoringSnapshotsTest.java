package ai.elthoria.authoring.api;

import ai.elthoria.contenttooling.importvalidation.ContentItemSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentSnapshot;
import ai.elthoria.contenttooling.importvalidation.ContentType;
import ai.elthoria.contenttooling.importvalidation.UsageSnapshot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AuthoringSnapshotsTest {

    @Test
    void retainsImmutableFrameworkNeutralSnapshots() {
        List<ContentItemSnapshot> feats = new ArrayList<>();
        feats.add(new ContentItemSnapshot(ContentType.FEATS, 7L, "Alert"));
        Map<String, List<ContentItemSnapshot>> content = new LinkedHashMap<>();
        content.put(ContentType.FEATS.wireType(), feats);

        AuthoringSnapshots snapshots = new AuthoringSnapshots(
                new ContentSnapshot(content),
                new UsageSnapshot(Map.of()));

        feats.clear();
        content.clear();

        assertEquals(1, snapshots.content().itemsOf(ContentType.FEATS.wireType()).size());
        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshots.content().itemsByType().clear());
        assertThrows(
                UnsupportedOperationException.class,
                () -> snapshots.usage().references().clear());
    }

    @Test
    void rejectsMissingSnapshotHalves() {
        assertThrows(
                NullPointerException.class,
                () -> new AuthoringSnapshots(null, new UsageSnapshot(Map.of())));
        assertThrows(
                NullPointerException.class,
                () -> new AuthoringSnapshots(new ContentSnapshot(Map.of()), null));
    }
}
