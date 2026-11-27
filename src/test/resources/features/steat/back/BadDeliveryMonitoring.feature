Feature: Bad delivery monitoring
  The system resolves a delivery incident according to its cause
  and records the result of any refund separately from delivery tracking.

  Background:
    Given a paid order out for delivery

  Scenario: The student did not show up
    When the delivery service reports a failed delivery with the status "CLIENT_NOT_FOUND"
    And the student requests a refund
    Then the incident resolution is "CLOSED_NO_REFUND"
    And the payment service receives 0 refund requests

  Scenario Outline: An automatic refund is issued after a delivery failure
    Given the payment service accepts the refund
    When the delivery service reports a failed delivery with the status "<reason>"
    Then the incident resolution is "CANCELLED_REFUNDED"
    And the payment service receives 1 refund requests

    Examples:
      | reason                     |
      | DELIVERY_POINT_UNREACHABLE |
      | CANCELLED_BY_STAFF         |

  Scenario: Student cancellation and a later delivery failure trigger one refund
    Given the payment service accepts the refund
    When the student cancels the delivery
    And the delivery service reports a failed delivery with the status "DELIVERY_POINT_UNREACHABLE"
    Then the incident resolution is "CANCELLED_REFUNDED"
    And the payment service receives 1 refund requests

  Scenario: The student can retry after the payment service refuses a refund
    Given the payment service refuses the refund
    When the student cancels the delivery
    Then the incident resolution is "REFUND_FAILED"
    Given the payment service accepts the refund
    When the student requests a refund
    Then the incident resolution is "CANCELLED_REFUNDED"
    And the payment service receives 2 refund requests
