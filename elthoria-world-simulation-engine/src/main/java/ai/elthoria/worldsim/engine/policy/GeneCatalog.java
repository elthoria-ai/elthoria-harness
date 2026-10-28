package ai.elthoria.worldsim.engine.policy;

import ai.elthoria.worldsim.model.PlanGene;
import ai.elthoria.worldsim.model.PressurePacket;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Per-gene metadata for policy search. The otome sim spreads this across ~1,100 lines of
 * per-gene tables (geneFitness/baseGeneMutationWeights); here the same structure is kept
 * but constants are grouped by gene family with per-gene overrides where the source
 * clearly distinguishes them. Deliberate approximation documented in the port plan.
 */
public final class GeneCatalog {

    public enum Group {
        INFORMATION, SOCIAL, RUMOR, COERCION, FINANCE, PROTECTION,
        SUBTERFUGE, FACTION_POLITICS, RELIEF, SUCCESSION, TIMING
    }

    @Data
    @Builder
    @AllArgsConstructor
    @NoArgsConstructor
    public static class GeneMeta {
        private Group group;
        private String primarySkill;
        private String secondarySkill;
        @Builder.Default
        private double risk = 0.3;
        @Builder.Default
        private double secrecy = 0.3;
        @Builder.Default
        private double drama = 0.3;
        @Builder.Default
        private double aggression = 0.2;
        @Builder.Default
        private double compassion = 0.2;
        @Builder.Default
        private double economic = 0.2;
        @Builder.Default
        private double information = 0.2;
        @Builder.Default
        private double social = 0.3;
    }

    private static final Map<PlanGene, GeneMeta> CATALOG = new EnumMap<>(PlanGene.class);

    private static final Map<Group, PressurePacket.Source> GROUP_PRESSURE = new EnumMap<>(Group.class);

    static {
        GROUP_PRESSURE.put(Group.INFORMATION, PressurePacket.Source.rumor);
        GROUP_PRESSURE.put(Group.SOCIAL, PressurePacket.Source.relationship);
        GROUP_PRESSURE.put(Group.RUMOR, PressurePacket.Source.rumor);
        GROUP_PRESSURE.put(Group.COERCION, PressurePacket.Source.scheme);
        GROUP_PRESSURE.put(Group.FINANCE, PressurePacket.Source.debt);
        GROUP_PRESSURE.put(Group.PROTECTION, PressurePacket.Source.relationship);
        GROUP_PRESSURE.put(Group.SUBTERFUGE, PressurePacket.Source.corruption);
        GROUP_PRESSURE.put(Group.FACTION_POLITICS, PressurePacket.Source.succession);
        GROUP_PRESSURE.put(Group.RELIEF, PressurePacket.Source.famine);
        GROUP_PRESSURE.put(Group.SUCCESSION, PressurePacket.Source.succession);
        GROUP_PRESSURE.put(Group.TIMING, PressurePacket.Source.deadline);

        group(Group.INFORMATION, "intelligence", "stealth", 0.25, 0.7, 0.25, 0.05, 0.15, 0.15, 0.9, 0.25,
                PlanGene.GatherInformation, PlanGene.SpyOnFaction, PlanGene.PlaceInformant,
                PlanGene.VerifyEvidence, PlanGene.InterceptCourier, PlanGene.DoubleAgentReport,
                PlanGene.QuestClueHunt, PlanGene.AuditLedger, PlanGene.DemandAudit,
                PlanGene.AuditGuildContract, PlanGene.RootOutDoubleAgent);

        group(Group.SOCIAL, "charisma", "etiquette", 0.15, 0.15, 0.3, 0.05, 0.35, 0.25, 0.25, 0.9,
                PlanGene.SeekAlliance, PlanGene.CourtInvitation, PlanGene.GiftOffensive,
                PlanGene.SendGift, PlanGene.RequestAudience, PlanGene.CharitySpectacle,
                PlanGene.SpreadCharityNarrative, PlanGene.StagePublicApology, PlanGene.HostFactionEnvoys,
                PlanGene.OpenNegotiation, PlanGene.OpenBackchannel, PlanGene.PatronageOffer,
                PlanGene.CallInFavor, PlanGene.CallInPatronage, PlanGene.RequestGuildSpecialist,
                PlanGene.OfferSettlement, PlanGene.BrokerProvinceMediation,
                PlanGene.NegotiateTradeConcession, PlanGene.NegotiateSafePassage);

        group(Group.RUMOR, "charisma", "politics", 0.4, 0.65, 0.55, 0.25, 0.05, 0.15, 0.6, 0.6,
                PlanGene.SpreadRumor, PlanGene.SuppressRumor, PlanGene.LeakPartialTruth,
                PlanGene.LeakScandal, PlanGene.PlantFalseLead, PlanGene.ContainCollapseNarrative);

        group(Group.COERCION, "politics", "swordplay", 0.65, 0.45, 0.7, 0.7, 0.02, 0.2, 0.25, 0.4,
                PlanGene.ThreatenRival, PlanGene.Blackmail, PlanGene.IntimidateWitness,
                PlanGene.CoerceWitness, PlanGene.PressureHouse, PlanGene.PressureProvinceHead,
                PlanGene.MarriagePressure, PlanGene.SocialExclusion, PlanGene.ArrangeDuel,
                PlanGene.ChallengeDuel, PlanGene.DisinheritRival, PlanGene.SabotageDebut,
                PlanGene.StageDiversion, PlanGene.SalonTrap);

        group(Group.FINANCE, "commerce", "politics", 0.35, 0.4, 0.35, 0.15, 0.1, 0.9, 0.35, 0.35,
                PlanGene.ExploitDebt, PlanGene.DebtPurchase, PlanGene.SeekLoan, PlanGene.EmergencyLoan,
                PlanGene.LaunderDebt, PlanGene.ContractLeverage, PlanGene.CornerSpecialtyMarket,
                PlanGene.WithholdCriticalSupply, PlanGene.OfferGuildDiscount,
                PlanGene.SecureSupplierDiscount, PlanGene.FundRivalGuild, PlanGene.BankruptGuild,
                PlanGene.FreezeGuildCredit, PlanGene.RestoreGuildCredit, PlanGene.AnswerSolvencyDemand,
                PlanGene.EmbezzleGuildFunds, PlanGene.SeizeAssets);

        group(Group.PROTECTION, "swordplay", "resilience", 0.3, 0.25, 0.35, 0.25, 0.6, 0.15, 0.2, 0.35,
                PlanGene.ProtectTarget, PlanGene.BodyguardEscort, PlanGene.ProtectWitness,
                PlanGene.RelocateWitness, PlanGene.ProtectInheritanceWitness, PlanGene.SecureSafehouse,
                PlanGene.FortifyEstate, PlanGene.MobilizeHouseGuard, PlanGene.SummonPatrol,
                PlanGene.RebuildProtectionNet, PlanGene.SeekMedicalTreatment, PlanGene.RationSupplies);

        group(Group.SUBTERFUGE, "stealth", "intelligence", 0.7, 0.85, 0.6, 0.35, 0.02, 0.3, 0.6, 0.2,
                PlanGene.ForgeDocument, PlanGene.PlantEvidence, PlanGene.ArchiveTheft,
                PlanGene.CommissionForgery, PlanGene.FabricateAlibi, PlanGene.DestroyEvidence,
                PlanGene.SealEvidence, PlanGene.DiscreditWitness, PlanGene.ForgeLineageClaim,
                PlanGene.SmuggleRestrictedGoods, PlanGene.SmuggleMedicine, PlanGene.TamperMedicine,
                PlanGene.MaskedMeeting, PlanGene.SecretCorrespondence, PlanGene.BribeServant,
                PlanGene.BribeOfficial, PlanGene.BuyOfficialDelay, PlanGene.CorruptInspector,
                PlanGene.SabotageProtectionNet, PlanGene.ExploitSpyBlowback);

        group(Group.FACTION_POLITICS, "politics", "charisma", 0.5, 0.35, 0.55, 0.4, 0.15, 0.35, 0.4, 0.55,
                PlanGene.AdvanceFaction, PlanGene.RecruitProxy, PlanGene.InstallLoyalist,
                PlanGene.ReplaceOfficial, PlanGene.PurgeFactionCell, PlanGene.RallyAssembly,
                PlanGene.JurisdictionClaim, PlanGene.InvokeJurisdiction, PlanGene.InvokeProvincialAuthority,
                PlanGene.DefyProvincialAuthority, PlanGene.GuaranteeProvincialAutonomy,
                PlanGene.ExploitProvincialRivalry, PlanGene.LeverageProvinceHead,
                PlanGene.ExploitPowerVacuum, PlanGene.DraftEmergencyDecree,
                PlanGene.CountermandEmergencyOrder, PlanGene.ExposeCorruptionNetwork,
                PlanGene.ExposeMonopolyAbuse, PlanGene.HireMercenaries, PlanGene.SuppressUprising,
                PlanGene.InciteUprising, PlanGene.PacifyCrowd, PlanGene.TemplePetition,
                PlanGene.AnswerTempleCensure, PlanGene.ResearchCurse);

        group(Group.RELIEF, "charisma", "commerce", 0.15, 0.1, 0.3, 0.02, 0.9, 0.5, 0.15, 0.6,
                PlanGene.ReliefWork, PlanGene.FundRelief, PlanGene.CoordinateReliefLogistics,
                PlanGene.SponsorProvinceProject, PlanGene.PublicRescue, PlanGene.PrivateWarning);

        group(Group.SUCCESSION, "politics", "etiquette", 0.6, 0.4, 0.75, 0.45, 0.1, 0.4, 0.35, 0.5,
                PlanGene.PressInheritanceClaim, PlanGene.ContestSuccession,
                PlanGene.SecureHeirAcknowledgment, PlanGene.SponsorPretender);

        group(Group.TIMING, "intelligence", "politics", 0.35, 0.5, 0.4, 0.15, 0.15, 0.2, 0.5, 0.3,
                PlanGene.DelayDeadline, PlanGene.AccelerateDeadline);

        // Per-gene overrides where the source treats genes as notably distinct.
        override(PlanGene.Blackmail, meta -> { meta.setRisk(0.8); meta.setSecrecy(0.8); meta.setDrama(0.85); });
        override(PlanGene.InciteUprising, meta -> { meta.setRisk(0.9); meta.setDrama(0.95); meta.setAggression(0.9); });
        override(PlanGene.TamperMedicine, meta -> { meta.setRisk(0.9); meta.setAggression(0.85); meta.setCompassion(0.0); });
        override(PlanGene.PublicRescue, meta -> { meta.setDrama(0.7); meta.setRisk(0.45); });
        override(PlanGene.ChallengeDuel, meta -> { meta.setDrama(0.85); meta.setSecrecy(0.02); });
        override(PlanGene.GatherInformation, meta -> meta.setRisk(0.12));
        override(PlanGene.HireMercenaries, meta -> { meta.setAggression(0.75); meta.setEconomic(0.6); });

        for (PlanGene gene : PlanGene.values()) {
            if (!CATALOG.containsKey(gene)) {
                throw new IllegalStateException("GeneCatalog missing metadata for " + gene);
            }
        }
    }

    private GeneCatalog() {
    }

    public static GeneMeta meta(PlanGene gene) {
        return CATALOG.get(gene);
    }

    /** Genes in a group, in enum order (deterministic). */
    public static List<PlanGene> genesInGroup(Group group) {
        return CATALOG.entrySet().stream()
                .filter(e -> e.getValue().getGroup() == group)
                .map(Map.Entry::getKey)
                .sorted()
                .toList();
    }

    /** Dominant pressure source implied by a chromosome (majority group vote, ties by enum order). */
    public static PressurePacket.Source inferPressureSource(List<PlanGene> genes) {
        Map<Group, Integer> counts = new TreeMap<>();
        for (PlanGene gene : genes) {
            counts.merge(meta(gene).getGroup(), 1, Integer::sum);
        }
        return counts.entrySet().stream()
                .max(Map.Entry.comparingByValue())
                .map(e -> GROUP_PRESSURE.get(e.getKey()))
                .orElse(PressurePacket.Source.scheme);
    }

    // ------------------------------------------------------------------

    private static void group(Group group, String primarySkill, String secondarySkill,
                              double risk, double secrecy, double drama, double aggression,
                              double compassion, double economic, double information, double social,
                              PlanGene... genes) {
        for (PlanGene gene : genes) {
            CATALOG.put(gene, GeneMeta.builder()
                    .group(group)
                    .primarySkill(primarySkill)
                    .secondarySkill(secondarySkill)
                    .risk(risk).secrecy(secrecy).drama(drama).aggression(aggression)
                    .compassion(compassion).economic(economic).information(information).social(social)
                    .build());
        }
    }

    private static void override(PlanGene gene, java.util.function.Consumer<GeneMeta> tweak) {
        GeneMeta meta = CATALOG.get(gene);
        if (meta == null) {
            throw new IllegalStateException("Override before group assignment: " + gene);
        }
        tweak.accept(meta);
    }
}
