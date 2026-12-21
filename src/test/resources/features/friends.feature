@api @regression
Feature: Friends API lifecycle
  The example API is a local fixture, so every scenario is deterministic in CI and locally.

  @smoke
  Scenario: Create a friend
    When I create a friend through the API
    Then the response status is 201
    And the response field "id" equals "999"

  Scenario: Retrieve a friend
    When I retrieve friends through the API
    Then the response status is 200
    And the response field "firstName" equals "Arshbir"

  Scenario: Update a friend
    When I update friend "999" through the API
    Then the response status is 200
    And the response field "lastName" equals "Singh Bhatti"

  Scenario: Delete a friend
    When I delete friend "999" through the API
    Then the response status is 200
    And the response field "deleted" equals "true"
