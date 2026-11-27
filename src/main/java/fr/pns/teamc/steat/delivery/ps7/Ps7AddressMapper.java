package fr.pns.teamc.steat.delivery.ps7;

import fr.pns.teamc.steat.other.Location;

import java.util.Locale;
import java.util.Map;

public final class Ps7AddressMapper {

    static final Map<String, String> POSTAL_CODES = Map.of(
            key("Lyon", "Rue Merciere"), "69002",
            key("Lyon", "Rue de la Republique"), "69002",
            key("Lyon", "Rue Saint-Jean"), "69005",
            key("Lyon", "Quai Claude Bernard"), "69007",
            key("Lyon", "Parvis Rene Descartes"), "69007",
            key("Lyon", "Cours Albert Thomas"), "69008"
    );

    private Ps7AddressMapper() {}

    public static Ps7Address toPs7(Location location) {
        if (location == null) throw new IllegalArgumentException("Location cannot be null");
        if (location.city() == null || location.city().isBlank()) throw new IllegalArgumentException("The city of the location is missing");
        if (location.road() == null || location.road().isBlank()) throw new IllegalArgumentException("The road of the location is missing");

        String postalCode = POSTAL_CODES.get(key(location.city(), location.road()));
        if (postalCode == null) {
            throw new IllegalArgumentException("No postal code known for " + location.road() + ", " + location.city());
        }
        return new Ps7Address(String.valueOf(location.number()), location.road().trim(), postalCode, location.city().trim());
    }

    private static String key(String city, String road) {
        return city.trim().toLowerCase(Locale.ROOT) + "|" + road.trim().toLowerCase(Locale.ROOT);
    }
}
