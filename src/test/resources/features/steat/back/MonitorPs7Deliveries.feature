Feature: alert the administrators about the deliveries reported by PS7

  Background:
    Given STEat follows the deliveries of PS7

  Scenario: The courier delivers on time
    Given the delivery of Alice was promised for 14:00
    When PS7 reports that it was delivered at 14:10
    Then the delivery ends with the status "SUCCESS"
    And the administrators are not alerted

  Scenario: The courier delivers exactly 15 minutes late
    Given the delivery of Alice was promised for 14:00
    When PS7 reports that it was delivered at 14:15
    Then the delivery ends with the status "SUCCESS"
    And the administrators are not alerted

  Scenario: The courier delivers 20 minutes late
    Given the delivery of Alice was promised for 14:00
    When PS7 reports that it was delivered at 14:20
    Then the delivery ends with the status "SUCCESS"
    And the administrators are alerted with a "MAJOR_DELAY" of 20 for this delivery

  Scenario: Two failures reported by PS7 are not enough for an alert
    Given 7 deliveries were delivered and 1 failed
    When PS7 reports that the courier could not find the client
    Then the delivery ends with the status "FAILED"
    And the administrators are not alerted

  Scenario: The third failure reported by PS7 crosses the threshold
    Given 7 deliveries were delivered and 2 failed
    When PS7 reports that the courier could not find the client
    Then the delivery ends with the status "FAILED"
    And the administrators are alerted with a "FAILURE_RATE" of 30 for this delivery

  Scenario: The failure rate is kept after a restart
    Given the saved orders contain 7 delivered and 3 failed deliveries
    When STEat restarts
    Then the failure rate is 30 percent
    When PS7 reports that the courier could not find the client
    Then the administrators are not alerted
