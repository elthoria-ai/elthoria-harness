package ai.elthoria.map;

import ai.elthoria.models.dto.ParsedAntlrData;
import ai.elthoria.services.AntlrParserService;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MapDslModuleTest {

    @Test
    void parsesTacticalMapWithoutApplicationInfrastructure() {
        String source = """
                ## HEADER
                Title: Reusable Module Map
                Author: Module Test

                ## GRID 5 5
                #####
                #...#
                #...#
                #...#
                #####
                """;

        ParsedAntlrData parsed = new AntlrParserService().parseAntlrText(source);

        assertNotNull(parsed);
        assertNotNull(parsed.getHeader());
        assertTrue(parsed.getHeader().containsKey("Title")
                || parsed.getHeader().containsKey("title"));
    }
}
