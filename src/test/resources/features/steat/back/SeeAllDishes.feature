Feature: see all dishes

  Background:
    Given a catalog

  Scenario: Consulting the dishes of a restaurant
    Given the restaurant "PolyPizza" offers the dish "Margherita" at 12 euros
    When the user consults all the dishes
    Then the user sees the dish "Margherita" from the restaurant "PolyPizza" at 12 euros

  Scenario: Consulting the dishes of several restaurants
    Given the restaurant "PolyPizza" offers the dish "Margherita" at 12 euros
    And the restaurant "PolyPizza" offers the dish "Calabrese" at 14 euros
    And the restaurant "FastPock" offers the dish "Pock A" at 9 euros
    When the user consults all the dishes
    Then the user sees the dish "Margherita" from the restaurant "PolyPizza" at 12 euros
    And the user sees the dish "Calabrese" from the restaurant "PolyPizza" at 14 euros
    And the user sees the dish "Pock A" from the restaurant "FastPock" at 9 euros

  Scenario: Catalog is automatically populated
    Then the catalog contains between 5 and 10 restaurants
    And every restaurant contains between 2 and 5 dishes

  Scenario: Access to a non existing restaurant
    When the user looks for the dishes of the restaurant "Unknown"
    Then an exception is raised with the message "Unknown restaurant: Unknown"
