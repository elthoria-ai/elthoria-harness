package ai.elthoria.application.port;

/**
 * Application boundary for the compact living-world context supplied to agent prompts.
 */
public interface WorldContextPort {

    String forCampaign(Long campaignId);
}
