Feature: place an order from the choice of the dishes to the delivery reference

  Background:
    Given the student "Bob" starts an order at "PolyPizza"

  Scenario: A complete order
    Given the student adds 2 "Margherita" to the order
    And the student chooses the delivery location "Cours Albert Thomas"
    And the student chooses the first available delivery time
    When the student validates the order
    And the student pays the order
    Then the delivery is requested for the chosen time and location
    And the order has a delivery reference
    And the order history of the student contains the order

  Scenario: The delivery times come after the preparation of the order
    Given the student adds 1 "Calzone" to the order
    And the student chooses the delivery location "Cours Albert Thomas"
    When the student asks for the available delivery times
    Then every delivery time is after the preparation time of the order

  Scenario: A delivery time that is not available
    Given the student adds 1 "Calzone" to the order
    And the student chooses the delivery location "Cours Albert Thomas"
    When the student chooses the delivery time "03:00"
    Then the order is refused with the message "This delivery time is not available"

  Scenario: The delivery time is chosen before the location
    Given the student adds 1 "Calzone" to the order
    When the student chooses the delivery time "12:30"
    Then the order is refused with the message "Choose the delivery location before the delivery time"

  Scenario: The order is not validated
    Given the student adds 1 "Calzone" to the order
    And the student chooses the delivery location "Cours Albert Thomas"
    And the student chooses the first available delivery time
    When the student pays the order
    Then the order is refused with the message "The order must be validated before payment"
    And no delivery is requested

  Scenario: The delivery details cannot change after validation
    Given the student adds 1 "Calzone" to the order
    And the student chooses the delivery location "Cours Albert Thomas"
    And the student chooses the first available delivery time
    And the student validates the order
    When the student chooses the delivery location "Quai Claude Bernard"
    Then the order is refused with the message "The delivery details cannot be changed after validation"

  Scenario: The payment is refused
    Given the payment of the student will be refused
    And the student adds 1 "Calzone" to the order
    And the student chooses the delivery location "Cours Albert Thomas"
    And the student chooses the first available delivery time
    When the student validates the order
    And the student pays the order
    Then no delivery is requested
    And the student has no order in the history
