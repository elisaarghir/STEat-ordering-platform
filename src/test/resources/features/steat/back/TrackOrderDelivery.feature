Feature: track the delivery of an order

  Background:
    Given a registered user "Thomas"

  Scenario: A delivered order
    When the user orders 2 "Margherita" and the delivery succeeds
    Then the order of "Margherita" has the delivery status "SUCCESS"

  Scenario: A failed delivery
    When the user orders 1 "Calzone" and the delivery fails
    Then the order of "Calzone" has the delivery status "FAILED"

  Scenario: The same user places two orders, each one is tracked separately
    When the user orders 2 "Margherita" and the delivery succeeds
    And the same user orders 1 "Calzone" and the delivery fails
    Then the user has 2 orders
    And the order of "Margherita" has the delivery status "SUCCESS"
    And the order of "Calzone" has the delivery status "FAILED"

  Scenario: The delivery goes through an intermediate state
    When the user orders 1 "Margherita" and the delivery succeeds
    Then the delivery service reported "IN_PROGRESS" then "SUCCESS"

  Scenario: Refused payment
    Given the payment is refused
    When the user orders 1 "Margherita"
    Then the user has 0 orders
    And no delivery is started for the order
