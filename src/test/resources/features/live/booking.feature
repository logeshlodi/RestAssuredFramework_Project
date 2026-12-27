@api @live
Feature: Restful-Booker booking lifecycle (live)
  The live twin of friends.feature: the same create, read, update, delete steps against
  Restful-Booker, a public practice API that really stores bookings. Run with ./mvnw verify -Plive.

  Background:
    Given the public practice API Restful-Booker
    And I am logged in to Restful-Booker as the demo admin

  @smoke
  Scenario: Create, read, update and delete a booking
    When I create a booking for "Arshbir" "Singh"
    Then the response status is 200
    And the response field "booking.firstname" equals "Arshbir"
    When I read the booking back
    Then the response status is 200
    And the response field "lastname" equals "Singh"
    When I change the booking's last name to "Singh Bhatti"
    Then the response status is 200
    And the response field "lastname" equals "Singh Bhatti"
    When I delete the booking
    Then the response status is 201
    When I read the booking back
    Then the response status is 404
