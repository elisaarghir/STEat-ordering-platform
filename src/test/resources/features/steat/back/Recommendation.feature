Feature: recommendation of complementary dishes

  Background:
    Given the restaurant "PolyPizza" with the menu:
      | name        | category |
      | Margherita  | MAIN     |
      | Calzone     | MAIN     |
      | Bruschetta  | STARTER  |
      | Tiramisu    | DESSERT  |
      | Panna cotta | DESSERT  |
      | Cola        | DRINK    |
    And the restaurant "FastPock" with the menu:
      | name   | category |
      | Pock A | DRINK    |
    And a customer who is ordering

  Scenario: Suggest valid dishes from the AI service
    Given the order contains "Margherita"
    And the AI service suggests "Tiramisu, Cola"
    When the customer asks for recommendations
    Then "Tiramisu" and "Cola" are suggested

  Scenario: Never suggest more than 2 dishes
    Given the order contains "Margherita"
    And the AI service suggests "Bruschetta, Tiramisu, Cola"
    When the customer asks for recommendations
    Then only 2 dishes are suggested

  Scenario: Never suggest two dishes of the same category
    Given the order contains "Margherita"
    And the AI service suggests "Tiramisu, Panna cotta"
    When the customer asks for recommendations
    Then only 1 dish is suggested
    And the suggested dish is a "DESSERT"

  Scenario: Discard a dish that is not active in the menu
    Given the order contains "Margherita"
    And the dish "Calzone" is no longer active in the menu
    And the AI service suggests "Calzone"
    When the customer asks for recommendations
    Then "Calzone" is not suggested

  Scenario: Discard a dish from another restaurant
    Given the order contains "Margherita"
    And the AI service suggests "Pock A"
    When the customer asks for recommendations
    Then "Pock A" is not suggested

  Scenario: Use the fallback on AI timeout
    Given the order contains "Margherita"
    And the AI service does not answer within 2 seconds
    And "Cola" is the dish most frequently ordered with "Margherita"
    When the customer asks for recommendations
    Then "Cola" is suggested by the local fallback

  Scenario: Use the fallback on AI failure
    Given the order contains "Margherita"
    And the AI service fails
    And "Cola" is the dish most frequently ordered with "Margherita"
    When the customer asks for recommendations
    Then "Cola" is suggested by the local fallback

  Scenario: Use the fallback when no AI suggestion is valid
    Given the order contains "Margherita"
    And the dish "Calzone" is no longer active in the menu
    And the AI service suggests "Calzone, Pock A"
    And "Cola" is the dish most frequently ordered with "Margherita"
    When the customer asks for recommendations
    Then "Cola" is suggested by the local fallback

  Scenario: Show no recommendation when everything fails
    Given the order contains "Margherita"
    And the AI service fails
    And there is no order history
    When the customer asks for recommendations
    Then no recommendation is shown
    And the order can still be completed

  Scenario: No recommendation for an empty order
    Given the order contains no dish
    When the customer asks for recommendations
    Then no recommendation is computed
