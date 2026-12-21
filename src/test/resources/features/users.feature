@api
Feature: Users API
  Shows Background, Scenario Outline with Examples, and a negative scenario.

  Background:
    Given the users API is available

  Scenario Outline: Look up a user by id
    When I request user "<id>"
    Then the response status is 200
    And the response field "name" equals "<name>"

    Examples:
      | id | name           |
      | 1  | Ada Lovelace   |
      | 42 | Interview User |
      | 99 | Grace Hopper   |

  @negative
  Scenario: Unknown route returns 404
    When I request the path "/does-not-exist"
    Then the response status is 404
    And the response field "error" equals "ROUTE_NOT_FOUND"
