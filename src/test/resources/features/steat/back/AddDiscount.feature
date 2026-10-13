Feature: add discount in a restaurant

  Scenario: Setting a discount on a restaurant
    Given a restaurant named "PolyPizza" in the catalog
    When the restaurant owner adds a discount of 20 percent to "PolyPizza"
    Then the restaurant "PolyPizza" has a discount of 20 percent

  Scenario: Ordering a dish with a discount applied
    Given a restaurant named "PolyPizza" in the catalog
    And the restaurant "PolyPizza" provides the dish "Margherita" for 10 euros
    And the restaurant owner adds a discount of 20 percent to "PolyPizza"
    When the user orders 2 "Margherita" from "PolyPizza"
    Then the total price of the ordered item is 16 euros

  Scenario: Ordering a dish without discount
    Given a restaurant named "PolyPizza" in the catalog
    And the restaurant "PolyPizza" provides the dish "Margherita" for 10 euros
    When the user orders 2 "Margherita" from "PolyPizza"
    Then the total price of the ordered item is 20 euros

  Scenario: Setting a discount on an uncataloged restaurant
    Given a restaurant named "Unknown" not in the catalog
    When the restaurant owner adds a discount of 20 percent to "Unknown"
    Then a discount error is raised with the message "This restaurant doesn't exist"
