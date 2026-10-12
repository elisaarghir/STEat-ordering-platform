Feature: Restaurant capacity policies

  Scenario: Select the fixed-slot capacity policy
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" has the following fixed-capacity slots:
      | start | end   | capacity |
      | 12:00 | 12:30 | 3        |
    When the manager of "PolyPizza" selects the fixed-slot capacity policy
    Then the capacity policy of "PolyPizza" is fixed-slot

  Scenario: Accept an order when a fixed slot has capacity
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" has the following fixed-capacity slots:
      | start | end   | capacity |
      | 12:00 | 12:30 | 3        |
    And "PolyPizza" uses its configured fixed-slot capacity policy
    And an order for "PolyPizza" contains 2 "Margherita" dishes requiring 20 minutes each
    When the preparation time is requested at "12:00"
    Then the preparation time is "12:30"

  Scenario: Select the following fixed slot when the current slot is full
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" has the following fixed-capacity slots:
      | start | end   | capacity |
      | 12:00 | 12:30 | 3        |
      | 12:30 | 13:00 | 3        |
    And "PolyPizza" uses its configured fixed-slot capacity policy
    And "PolyPizza" already has 3 dishes scheduled in the fixed slot from "12:00" to "12:30"
    And an order for "PolyPizza" contains 1 "Calzone" dish requiring 20 minutes each
    When the preparation time is requested at "12:00"
    Then the preparation time is "13:00"

  Scenario: Select the preparation line available first
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" uses the workload capacity policy
    And preparation line 1 of "PolyPizza" is occupied from "12:00" to "12:30"
    And preparation line 2 of "PolyPizza" is occupied from "12:00" to "12:10"
    And an order for "PolyPizza" contains 1 "Calzone" dish requiring 15 minutes each
    When the preparation time is requested at "12:00"
    Then the preparation time is "12:25"

  Scenario: Several cooks prepare dishes in parallel
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" uses the workload capacity policy
    And an order for "PolyPizza" contains 2 "Margherita" dishes requiring 30 minutes each
    When the preparation is reserved at "12:00"
    Then the preparation time is "12:30"
    And each of the 2 preparation lines contains 1 dish from the order

  Scenario: Use the next opening period when the current period is full
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "13:00" with 1 cook
    And "PolyPizza" is also open on Monday from "18:00" to "20:00" with 1 cook
    And "PolyPizza" uses the workload capacity policy
    And preparation line 1 of "PolyPizza" is occupied from "12:00" to "13:00"
    And an order for "PolyPizza" contains 1 "Calzone" dish requiring 30 minutes each
    When the preparation time is requested at "12:00"
    Then the preparation time is "18:30"

  Scenario: Ignore fixed-capacity slots outside opening periods
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" has the following fixed-capacity slots:
      | start | end   | capacity |
      | 10:00 | 10:30 | 10       |
      | 12:00 | 12:30 | 3        |
    And "PolyPizza" uses its configured fixed-slot capacity policy
    And an order for "PolyPizza" contains 1 "Margherita" dish requiring 20 minutes each
    When the preparation time is requested at "10:00"
    Then the preparation time is "12:30"

  Scenario: Change the capacity policy of one restaurant only
    Given a restaurant named "PolyPizza"
    And a restaurant named "FastPock"
    And "PolyPizza" has the following fixed-capacity slots:
      | start | end   | capacity |
      | 12:00 | 12:30 | 3        |
    And "FastPock" has the following fixed-capacity slots:
      | start | end   | capacity |
      | 12:00 | 12:30 | 3        |
    And "PolyPizza" uses its configured fixed-slot capacity policy
    And "FastPock" uses its configured fixed-slot capacity policy
    When the manager of "PolyPizza" selects the workload capacity policy
    Then the capacity policy of "PolyPizza" is workload
    And the capacity policy of "FastPock" is fixed-slot

  Scenario: Calculating a preparation time does not reserve capacity
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" uses the workload capacity policy
    And an order for "PolyPizza" contains 2 "Margherita" dishes requiring 20 minutes each
    When the preparation time is requested at "12:00"
    Then the preparation schedule of "PolyPizza" is empty

  Scenario: A validated order updates the selected preparation line
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 1 cook
    And "PolyPizza" uses the workload capacity policy
    And an order for "PolyPizza" contains 1 "Margherita" dish requiring 20 minutes each
    When the order is processed at "12:00" with an accepted payment
    Then the preparation time stored in the order is "12:20"
    And preparation line 1 of "PolyPizza" contains 1 dish from the order

  Scenario: A failed payment does not update the preparation schedule
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 1 cook
    And "PolyPizza" uses the workload capacity policy
    And an order for "PolyPizza" contains 1 "Margherita" dish requiring 20 minutes each
    When the order is processed at "12:00" with a refused payment
    Then the order has no stored preparation time
    And the preparation schedule of "PolyPizza" is empty

  Scenario: Do not return a preparation time outside opening periods
    Given a restaurant named "PolyPizza"
    And "PolyPizza" is open on Monday from "12:00" to "14:00" with 2 cooks
    And "PolyPizza" has the following fixed-capacity slots:
      | start | end   | capacity |
      | 10:00 | 10:30 | 3        |
    And "PolyPizza" uses its configured fixed-slot capacity policy
    And an order for "PolyPizza" contains 1 "Margherita" dish requiring 20 minutes each
    When the preparation time is requested at "10:00"
    Then no preparation time is returned
