package fr.pns.teamc.steat.delivery.ps7;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Ps7AddressMapperTest {

    @Test
    void testCampusLocationGetsItsPostalCode() {
        Ps7Address address = Ps7AddressMapper.toPs7(new Location("Biot", "Route des Colles", 930));

        assertEquals(new Ps7Address("930", "Route des Colles", "06410", "Biot"), address);
    }

    @Test
    void testEveryCityOfTheAppHasAPostalCode() {
        assertEquals("06600", Ps7AddressMapper.toPs7(new Location("Antibes", "Rue d'Aubernon", 1)).postalCode());
        assertEquals("06000", Ps7AddressMapper.toPs7(new Location("Nice", "Avenue Valrose", 28)).postalCode());
        assertEquals("06560", Ps7AddressMapper.toPs7(new Location("Valbonne", "Route des Dolines", 2400)).postalCode());
    }

    @Test
    void testEveryAddressOfTheAppCanBeSentToPs7() {
        new CatalogService(true).getRestaurants()
                .forEach(restaurant -> assertDoesNotThrow(() -> Ps7AddressMapper.toPs7(restaurant.getLocation()), restaurant.getName()));
        new ExternalDeliveryService().getDeliveryLocations()
                .forEach(location -> {
                    Ps7Address address = Ps7AddressMapper.toPs7(location);
                    assertEquals(location.latitude(), address.latitude());
                    assertEquals(location.longitude(), address.longitude());
                });
    }

    @Test
    void testCityIsFoundWhateverTheCase() {
        Ps7Address address = Ps7AddressMapper.toPs7(new Location(" nICE ", " Avenue Valrose ", 28));

        assertEquals(new Ps7Address("28", "Avenue Valrose", "06000", "nICE"), address);
    }

    @Test
    void testUnknownCityIsRefused() {
        Location paris = new Location("Paris", "Rue de Rivoli", 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(paris));

        assertEquals("No postal code known for the city Paris", exception.getMessage());
    }

    @Test
    void testIncompleteLocationIsRefused() {
        Location noCity = new Location(" ", "Route des Colles", 930);
        Location noRoad = new Location("Biot", null, 930);

        assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(null));
        assertEquals("The city of the location is missing",
                assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(noCity)).getMessage());
        assertEquals("The road of the location is missing",
                assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(noRoad)).getMessage());
    }
}
