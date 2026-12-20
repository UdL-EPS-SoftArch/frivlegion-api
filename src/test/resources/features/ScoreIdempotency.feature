Feature: Score submission idempotency

  Scenario: Duplicate score submission with same eventId is rejected
    Given a registered player is logged in with a valid JWT token
    And their current high score in "Idempotent Game" is 100
    When the minigame SDK submits a score of 200 with eventId "evt-1"
    Then the score submission returns 201
    When the minigame SDK submits a score of 200 with eventId "evt-1"
    Then the score submission returns 409
