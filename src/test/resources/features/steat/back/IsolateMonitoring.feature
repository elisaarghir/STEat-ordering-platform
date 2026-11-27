Feature: the delivery monitoring is isolated from the rest of the system

  Background:
    Given STEat follows the deliveries of PS7

  Scenario: The monitoring is down but the order still gets its status
    Given the delivery monitoring is down
    And the delivery of Alice was promised for 14:00
    When PS7 reports that it was delivered at 14:20
    Then the delivery ends with the status "SUCCESS"

  Scenario: The admin page is down but the server log still gets the alert
    Given the alerts of the admin page cannot be recorded
    And the delivery of Alice was promised for 14:00
    When PS7 reports that it was delivered at 14:20
    Then the server log receives a "MAJOR_DELAY" alert

  Scenario: The server log is down but the admin page still gets the alert
    Given the server log cannot write the alerts
    And 7 deliveries were delivered and 2 failed
    When PS7 reports that the courier could not find the client
    Then the admin page receives a "FAILURE_RATE" alert

  Scenario: PS7 does not answer for a while
    Given 7 deliveries were delivered and 2 failed
    And PS7 does not answer
    When the courier could not find the client
    Then the delivery is still in progress
    And the administrators are not alerted
    When PS7 answers again
    Then the administrators are alerted with a "FAILURE_RATE" of 30 for this delivery
