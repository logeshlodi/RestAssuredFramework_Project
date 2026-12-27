@api @live
Feature: Users API (live)
  The live twin of users.feature: Background, Scenario Outline and a negative scenario against
  JSONPlaceholder's fake users. Run with ./mvnw verify -Plive.

  Background:
    Given the public practice API JSONPlaceholder
    And the users API is available

  Scenario Outline: Look up a user by id
    When I request user "<id>"
    Then the response status is 200
    And the response field "name" equals "<name>"

    Examples:
      | id | name               |
      | 1  | Leanne Graham      |
      | 2  | Ervin Howell       |
      | 10 | Clementina DuBuque |

  @negative
  Scenario: Unknown route returns 404
    When I request the path "/does-not-exist"
    Then the response status is 404
