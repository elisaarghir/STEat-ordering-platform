package fr.pns.teamc.steat.delivery.ps7;

import fr.pns.teamc.steat.catalog.CatalogService;
import fr.pns.teamc.steat.delivery.ExternalDeliveryService;
import fr.pns.teamc.steat.other.Location;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class Ps7AddressMapperTest {

    @Test
    void testCampusLocationGetsItsPostalCode() {
        Ps7Address address = Ps7AddressMapper.toPs7(new Location("Lyon", "Cours Albert Thomas", 6));

        assertEquals(new Ps7Address("6", "Cours Albert Thomas", "69008", "Lyon"), address);
    }

    @Test
    void testPostalCodeDependsOnTheStreet() {
        assertEquals("69002", Ps7AddressMapper.toPs7(new Location("Lyon", "Rue Merciere", 12)).postalCode());
        assertEquals("69005", Ps7AddressMapper.toPs7(new Location("Lyon", "Rue Saint-Jean", 5)).postalCode());
        assertEquals("69007", Ps7AddressMapper.toPs7(new Location("Lyon", "Quai Claude Bernard", 18)).postalCode());
    }

    @Test
    void testEveryAddressOfTheAppCanBeSentToPs7() {
        new CatalogService(true).getRestaurants()
                .forEach(restaurant -> assertDoesNotThrow(() -> Ps7AddressMapper.toPs7(restaurant.getLocation()), restaurant.getName()));
        new ExternalDeliveryService().getDeliveryLocations()
                .forEach(location -> assertDoesNotThrow(() -> Ps7AddressMapper.toPs7(location), location.road()));
        new HttpDeliveryService(new Ps7Client("http://localhost:8000", "http://localhost:8003")).getDeliveryLocations()
                .forEach(location -> assertDoesNotThrow(() -> Ps7AddressMapper.toPs7(location), location.road()));
    }

    @Test
    void testCityAndStreetAreFoundWhateverTheCase() {
        Ps7Address address = Ps7AddressMapper.toPs7(new Location(" lYON ", " rue saint-jean ", 5));

        assertEquals(new Ps7Address("5", "rue saint-jean", "69005", "lYON"), address);
    }

    @Test
    void testUnknownAddressIsRefused() {
        Location paris = new Location("Paris", "Rue de Rivoli", 1);

        IllegalArgumentException exception = assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(paris));

        assertEquals("No postal code known for Rue de Rivoli, Paris", exception.getMessage());
    }

    @Test
    void testIncompleteLocationIsRefused() {
        Location noCity = new Location(" ", "Rue Merciere", 12);
        Location noRoad = new Location("Lyon", null, 12);

        assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(null));
        assertEquals("The city of the location is missing",
                assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(noCity)).getMessage());
        assertEquals("The road of the location is missing",
                assertThrows(IllegalArgumentException.class, () -> Ps7AddressMapper.toPs7(noRoad)).getMessage());
    }
}
