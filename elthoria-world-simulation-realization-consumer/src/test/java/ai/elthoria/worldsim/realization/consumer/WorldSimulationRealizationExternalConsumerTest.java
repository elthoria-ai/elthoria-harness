package ai.elthoria.worldsim.realization.consumer;

import ai.elthoria.worldsim.realization.BandPolicy;
import ai.elthoria.worldsim.realization.DialogueRealizationRequest;
import ai.elthoria.worldsim.realization.DialogueRealizationSerializer;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.jar.JarFile;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldSimulationRealizationExternalConsumerTest {

    @Test
    void consumesPublicDialogueRealizationApi() {
        DialogueRealizationRequest request = new DialogueRealizationRequest();
        request.requestId = "external-request";
        request.magnitudes.put("pressure", BandPolicy.toBand(0.72));

        String json = DialogueRealizationSerializer.toCanonicalJson(request);

        assertTrue(json.contains("\"requestId\":\"external-request\""));
        assertTrue(json.contains("\"pressure\":\"high\""));
    }

    @Test
    void packagedJarContainsOnlyReusableRealizationClasses() throws Exception {
        File jar = new File(System.getProperty("realization.jar.path"));
        assertTrue(jar.isFile(), "Expected packaged realization JAR: " + jar);

        try (JarFile archive = new JarFile(jar)) {
            assertTrue(archive.getEntry(
                    "ai/elthoria/worldsim/realization/CampaignDialogueRealizationAdapter.class") != null);
            assertTrue(archive.getEntry(
                    "ai/elthoria/worldsim/realization/DialogueRealizationRequest.class") != null);
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().startsWith("ai/elthoria/services/")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().contains("Repository")));
            assertFalse(archive.stream().anyMatch(entry -> entry.getName().contains("Spring")));
        }
    }
}
