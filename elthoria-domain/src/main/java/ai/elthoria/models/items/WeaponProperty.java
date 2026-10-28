// File: src/main/java/org/campaignbuilder/models/items/WeaponProperty.java

package ai.elthoria.models.items;

/**
 * Represents various properties that a weapon can possess.
 */
public enum WeaponProperty {
    MELEE,              // Weapon is used for melee attacks
    RANGED,             // Weapon is used for ranged attacks
    THROWN,             // Weapon can be thrown
    AMMUNITION,         // Weapon requires ammunition
    FINESSE             // Weapon allows using Dexterity for attack and damage
}
