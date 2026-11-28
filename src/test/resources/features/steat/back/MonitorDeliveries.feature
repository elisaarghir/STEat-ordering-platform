Feature: alert the campus administrators about delivery problems

  Background:
    Given the delivery monitor follows the delivery service

  Scenario: A delivery with a small delay
    When a delivery arrives 10 minutes after the agreed time
    Then the administrators receive no alert

  Scenario: A delivery exactly 15 minutes late
    When a delivery arrives 15 minutes after the agreed time
    Then the administrators receive no alert

  Scenario: A major delay
    When a delivery arrives 20 minutes after the agreed time
    Then the administrators receive a "MAJOR_DELAY" alert with the value 20

  Scenario: Not enough deliveries to compute a failure rate
    When 9 deliveries fail
    Then the administrators receive no alert

  Scenario: A failure rate of exactly 20 percent
    When 16 deliveries succeed
    And 4 deliveries fail
    Then the administrators receive no alert

  Scenario: A failure rate above 20 percent
    When 7 deliveries succeed
    And 3 deliveries fail
    Then the administrators receive a "FAILURE_RATE" alert with the value 30

  Scenario: The failure rate alert is sent only once
    When 7 deliveries succeed
    And 5 deliveries fail
    Then the administrators receive 1 "FAILURE_RATE" alert
