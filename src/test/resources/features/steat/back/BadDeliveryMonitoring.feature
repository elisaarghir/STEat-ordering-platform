Feature: Bad delivery monitoring
  The delivery service tracks deliveries and notifies the system when an incident occurs.
  Depending on the cause of the failure, the student is informed and the refund policy applies.

  Background:
    Given a bad delivery monitor

  Scenario Outline: The student is always told that the order could not be completed
    When the delivery service reports a failed delivery with the status "<status>"
    Then the student is told "Could not complete the order."
    And the student is told "<explanation>"

    Examples:
      | status                     | explanation                                |
      | CANCELLED_BY_USER          | The client cancelled it.                   |
      | CANCELLED_BY_STAFF         | The restaurant's staff cancelled it.       |
      | CLIENT_NOT_FOUND           | The client was not at the pickup location. |
      | DELIVERY_POINT_UNREACHABLE | The delivery point is unreachable.         |

  Scenario: The student did not show up
    When the delivery service reports a failed delivery with the status "CLIENT_NOT_FOUND"
    Then the student is told "Refund is not possible."
    And no refund is requested

  Scenario: The delivery point is closed or unreachable
    When the delivery service reports a failed delivery with the status "DELIVERY_POINT_UNREACHABLE"
    Then the student is told "You can ask for a full refund or another pickup location, without extra fees."

  Scenario: The order is cancelled by the user
    When the delivery service reports a failed delivery with the status "CANCELLED_BY_USER"
    Then the student is told "Refund is not possible."
    And no refund is requested

  Scenario: The order is cancelled by the restaurant staff
    When the delivery service reports a failed delivery with the status "CANCELLED_BY_STAFF"
    Then the student is told "You'll be fully refunded."
    And a refund is requested
