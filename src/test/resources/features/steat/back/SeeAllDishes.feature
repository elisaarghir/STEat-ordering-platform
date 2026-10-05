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
    Then the user sees 3 dishes

  Scenario: Catalog without any dish
    When the user consults all the dishes
    Then the user sees 0 dish

  Scenario: Access to a non existing restaurant
    When the user looks for the dishes of the restaurant "Unknown"
    Then an exception is raised with the message "Unknown restaurant: Unknown"
