Feature: Malformed repository ids are rejected as client errors

  Scenario: A non-numeric player id returns 400 instead of 500
    Given I'm not logged in
    When I send an anonymous GET to "/players/abc"
    Then The response code is 400
    And The error message is "Malformed resource id"

  Scenario: A non-numeric score id returns 400 instead of 500
    Given I'm not logged in
    When I send an anonymous GET to "/scores/abc"
    Then The response code is 400
    And The error message is "Malformed resource id"
