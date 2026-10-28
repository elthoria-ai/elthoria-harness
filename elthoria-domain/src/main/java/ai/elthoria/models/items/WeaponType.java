package ai.elthoria.models.items;

public enum WeaponType {
    // Simple Weapons
    // Light Melee Weapons
    DAGGER,
    LIGHT_MACE,
    SICKLE,

    // One-Handed Melee Weapons
    CLUB,
    HEAVY_MACE,
    MORNINGSTAR,
    SHORTSPEAR,
    EARTHBREAKER,

    // Two-Handed Melee Weapons
    LONGSPEAR,
    QUARTERSTAFF,
    SPEAR,
    DOUBLED_SPEAR,
    BARDICHE,

    // Ranged Weapons
    HEAVY_CROSSBOW,
    LIGHT_CROSSBOW,
    DART,
    JAVELIN,
    SLING,

    // Martial Weapons
    // Light Melee Weapons
    THROWING_AXE,
    LIGHT_HAMMER,
    HANDAXE,
    KUKRI,
    LIGHT_PICK,
    SAP,
    SHORT_SWORD,

    // One-Handed Melee Weapons
    BATTLEAXE,
    FLAIL,
    LONGSWORD,
    HEAVY_PICK,
    RAPIER,
    SCIMITAR,
    TRIDENT,
    WARHAMMER,

    // Two-Handed Melee Weapons
    FALCHION,
    GLAIVE,
    GREATAXE,
    GREATCLUB,
    HEAVY_FLAIL,
    GREATSWORD,
    GUISARME,
    HALBERD,
    LANCE,
    RANSEUR,
    SCYTHE,

    // Ranged Weapons
    LONGBOW,
    SHORTBOW,

    // Exotic Weapons
    // Light Melee Weapons
    KAMA,
    NUNCHAKU,
    SAI,
    SIANGHAM,

    // One-Handed Melee Weapons
    BASTARD_SWORD,
    DWARVEN_WARAXE,
    WHIP,

    // Two-Handed Melee Weapons
    DIRE_FLAIL,
    GNOME_HOOKED_HAMMER,
    ORCISH_DOUBLE_AXE,
    SPIKED_CHAIN,
    TWO_BLADED_SWORD,

    // Ranged Weapons
    HAND_CROSSBOW,
    HEAVY_REPEATING_CROSSBOW,
    LIGHT_REPEATING_CROSSBOW,
    BOLA,
    NET,
    SHURIKEN,
    BITE,
    CLAW,TALON,
    GORE,
    HORN,
    SLAM,
    STING,
    TAIL_SLAP,
    TENTACLE,
    UNARMED_STRIKE;


    public boolean isNatural() {
        return this == BITE || this == CLAW || this == TALON || this == GORE || this == HORN || this == SLAM || this == STING || this == TAIL_SLAP || this == TENTACLE || this == UNARMED_STRIKE;
    }

    public boolean isThrowing() {
        return this == DAGGER || this == DART || this == JAVELIN || this == SLING || this == THROWING_AXE || this == SHURIKEN;
    }

    public boolean isRanged() {
        return this == HEAVY_CROSSBOW || this == LIGHT_CROSSBOW || this == DART || this == JAVELIN || this == THROWING_AXE || this == SLING || this == LONGBOW || this == SHORTBOW || this == HAND_CROSSBOW || this == HEAVY_REPEATING_CROSSBOW || this == LIGHT_REPEATING_CROSSBOW || this == BOLA || this == NET || this == SHURIKEN;
    }

    public boolean isMelee() {
        return !isRanged();
    }

    public boolean isSimple() {
        return this == DAGGER || this == LIGHT_MACE || this == SICKLE || this == CLUB || this == HEAVY_MACE || this == MORNINGSTAR || this == SHORTSPEAR || this == EARTHBREAKER || this == LONGSPEAR || this == QUARTERSTAFF || this == SPEAR || this == BARDICHE || this == HEAVY_CROSSBOW || this == LIGHT_CROSSBOW || this == DART || this == JAVELIN || this == SLING;
    }

    public boolean isExotic() {
        return this == KAMA || this == NUNCHAKU || this == SAI || this == SIANGHAM || this == BASTARD_SWORD || this == DWARVEN_WARAXE || this == WHIP || this == DIRE_FLAIL || this == GNOME_HOOKED_HAMMER || this == ORCISH_DOUBLE_AXE;
    }

    public boolean isMartial() {
        return !isSimple() && !isExotic();
    }

    public boolean isTwoHanded() {
        return this == QUARTERSTAFF ||
                this == EARTHBREAKER ||
                this == LONGSPEAR ||
                this == BARDICHE ||
                this == LONGBOW ||
                this == SHORTBOW ||
                this == FALCHION ||
                this == GLAIVE || this == GREATAXE ||
                this == GREATCLUB || this == HEAVY_FLAIL || this == GREATSWORD || this == GUISARME || this == HALBERD || this == LANCE || this == RANSEUR || this == SCYTHE || this == DIRE_FLAIL || this == GNOME_HOOKED_HAMMER || this == ORCISH_DOUBLE_AXE || this == SPIKED_CHAIN ||
                this == TWO_BLADED_SWORD;
    }


}
