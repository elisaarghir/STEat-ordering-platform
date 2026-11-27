package fr.pns.teamc.steat.delivery.ps7;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Ps7AddressMapperTest {

    @Test
    void testDeliveryLocationWithoutStreetNumber() {
        Location location = new Location("Caluire-et-Cuire", "Rue de l'Oratoire", 0, 45.784258, 4.840034);
        Ps7Address address = Ps7AddressMapper.toPs7(location);

        assertEquals(new Ps7Address("", "Rue de l'Oratoire", "69300", "Caluire-et-Cuire", 45.784258, 4.840034), address);
    }

    @Test
    void testEveryCityOfTheAppHasAPostalCode() {
        assertEquals("69007", Ps7AddressMapper.toPs7(new Location("Lyon", "Avenue Leclerc", 28)).postalCode());
        assertEquals("69300", Ps7AddressMapper.toPs7(new Location("Caluire-et-Cuire", "Rue de Margnolles", 0)).postalCode());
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
        Ps7Address address = Ps7AddressMapper.toPs7(new Location(" lYoN ", " Avenue Leclerc ", 28));

        assertEquals(new Ps7Address("28", "Avenue Leclerc", "69007", "lYoN"), address);
    }

    @Test
    void testUnknownCityIsRefused() {
        Location paris = new Location("Paris", "Rue de Rivoli", 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(paris));

        assertEquals("No postal code known for the city Paris", exception.getMessage());
    }

    @Test
    void testIncompleteLocationIsRefused() {
        Location noCity = new Location(" ", "Avenue Leclerc", 28);
        Location noRoad = new Location("Lyon", null, 28);

        assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(null));
        assertEquals("The city of the location is missing",
                assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(noCity)).getMessage());
        assertEquals("The road of the location is missing",
                assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(noRoad)).getMessage());
    }
}
