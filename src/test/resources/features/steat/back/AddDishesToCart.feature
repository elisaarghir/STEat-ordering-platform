Feature: add dishes to the cart

  Background:
    Given a new order

  Scenario: Adding a dish to the cart
    Given the restaurant "PolyPizza" sells the dish "Margherita" at 12 euros
    When the user adds 1 "Margherita" from the restaurant "PolyPizza" to the cart
    Then the cart contains 1 "Margherita"

  Scenario: Adding several dishes to the cart
    Given the restaurant "PolyPizza" sells the dish "Margherita" at 12 euros
    And the restaurant "PolyPizza" sells the dish "Calabrese" at 14 euros
    When the user adds 2 "Margherita" from the restaurant "PolyPizza" to the cart
    And the user adds 1 "Calabrese" from the restaurant "PolyPizza" to the cart
    Then the cart contains 2 different dishes
    And the cart contains 2 "Margherita"
    And the cart contains 1 "Calabrese"

  Scenario: Cart without any dish
    Then the cart contains 0 different dish

  Scenario: Adding a dish from a non existing restaurant
    When the user adds 1 "Margherita" from the restaurant "Unknown" to the cart
    Then an error is raised with the message "Unknown restaurant: Unknown"
