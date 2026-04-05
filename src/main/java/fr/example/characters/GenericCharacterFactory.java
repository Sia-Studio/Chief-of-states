package fr.example.characters;

import fr.example.characters.culture.NamesPool;
import fr.example.characters.culture.NamesService;
import fr.example.characters.portrait.PortraitService;
import fr.example.culture.CultureService;

import javax.swing.ImageIcon;
import java.io.File;
import java.util.List;
import java.util.UUID;

public final class GenericCharacterFactory {

    private GenericCharacterFactory() {}

    private static final String FALLBACK_PORTRAIT =
            "textures/characters/Portrait_Unknown.png";

    public static CharacterData generate(
            String countryId,
            String cultureId,
            String gender,
            int age,
            List<String> roles
    ) {
        // ✅ Noms = culture "humaine" (cascade classique)
        NamesPool pool =
                NamesService.getForCultureCascade(cultureId);

        String firstName =
                pool.randomFirstName(gender);

        String lastName =
                pool.randomLastName();

        String middleName = "";

        // ✅ Portraits = culture graphique CIVILE (pm/president/advisors/party_leader)
        String gfxCivil =
                CultureService.get(cultureId).getGraphicalCivilianCulture();

        String portraitPath =
                PortraitService.pickCascadeCivilian(
                        gender,
                        age,
                        gfxCivil
                );

        ImageIcon icon = null;

        if (portraitPath != null && !portraitPath.isBlank()) {
            File f = new File("resources_ldn/" + portraitPath);
            if (f.exists() && f.isFile()) {
                icon = new ImageIcon(f.getAbsolutePath());
                icon.setDescription(portraitPath);
            }
        }

        if (icon == null) {
            File f = new File("resources_ldn/" + FALLBACK_PORTRAIT);
            if (f.exists() && f.isFile()) {
                icon = new ImageIcon(f.getAbsolutePath());
            } else {
                icon = new ImageIcon();
            }
            icon.setDescription(FALLBACK_PORTRAIT);
        }

        return new CharacterData(
                "GEN_" + UUID.randomUUID(),
                firstName,
                middleName,
                lastName,
                gender,
                icon,
                "ANY",
                null,
                roles,
                List.of(),
                age,
                0.0,
                "Personnage générique"
        );
    }

    // ✅ leader de parti générique (party + role party_leader)
    public static CharacterData generatePartyLeader(
            String partyId,
            String cultureId,
            String gender,
            int age
    ) {
        List<String> roles = List.of("party_leader");
        CharacterData base = generate("ANY", cultureId, gender, age, roles);

        return new CharacterData(
                base.getId(),
                base.getFirstName(),
                base.getMiddleName(),
                base.getLastName(),
                gender,
                base.getPortrait(),
                base.getCountry(),
                partyId,
                base.getRoles(),
                base.getTraits(),
                base.getAge(),
                base.getPopularity(),
                base.getBiography()
        );
    }
}