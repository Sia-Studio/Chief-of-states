// file: src/main/java/fr/example/government/SuffrageType.java
package fr.example.government;

/**
 * Type de suffrage = qui a le droit de voter.
 */
public enum SuffrageType {
    DIRECT,             // tous les citoyens peuvent voter
    CENSITARY,          // citoyens au-dessus d'un seuil de revenu/fortune
    CORPORATOCRACY,     // uniquement la classe supérieure
    COOPERATIVE,        // seuls les syndicats peuvent voter (uniquement via COUNCIL_SYSTEM)
    ELECTORAL_COLLEGE,  // collège électoral (USA)
    CLERICAL            // seuls les religieux peuvent voter
}