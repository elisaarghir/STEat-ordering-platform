Feature: follow an order from the payment to the end of the delivery

  Background:
    Given the student "Alice" can order from "PolyPizza"

  Scenario: A normal order
    When the student orders 2 "Margherita" delivered 10 minutes late
    Then the order of "Margherita" is "SUCCESS"
    And no alert is sent to the administrators

  Scenario: A late delivery
    When the student orders 1 "Calzone" delivered 20 minutes late
    Then the order of "Calzone" is "SUCCESS"
    And the administrators get a "MAJOR_DELAY" alert of 20

  Scenario: A failed delivery
    When the student orders 1 "Calzone" and the delivery is not completed
    Then the order of "Calzone" is "FAILED"
    And no alert is sent to the administrators

  Scenario: Too many failed deliveries
    When the student places 15 orders that are delivered
    And the student places 5 orders that are not delivered
    Then the student has 15 orders with the status "SUCCESS"
    And the student has 5 orders with the status "FAILED"
    And the administrators get a "FAILURE_RATE" alert of 25

  Scenario: The payment is refused
    Given the payment of the student is refused
    When the student tries to order 1 "Margherita"
    Then the student has no order
    And the delivery service sends no update
    And no alert is sent to the administrators

  Scenario: The alert system of the administrators is down
    Given the alert system of the administrators is down
    When the student orders 1 "Calzone" delivered 20 minutes late
    Then the order of "Calzone" is "SUCCESS"

  Scenario: Two orders are tracked separately
    When the student orders 2 "Margherita" delivered 10 minutes late
    And the student orders 1 "Calzone" and the delivery is not completed
    Then the orders of "Margherita" and "Calzone" have different delivery references
    And the order of "Margherita" is "SUCCESS"
    And the order of "Calzone" is "FAILED"

  Scenario: The student sees the delivery status in the order history
    When the student orders 2 "Margherita" delivered 10 minutes late
    Then the order history of the student shows "Margherita" with the status "SUCCESS"

  Scenario: An empty order
    When the student validates an empty order
    Then no payment is requested
    And the delivery service sends no update
    And the student has no order
