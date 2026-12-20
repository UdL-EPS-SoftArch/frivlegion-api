Feature: Game state ownership protection

  Scenario: A player cannot patch another player's game state
    Given a game state owned by "state-owner" exists for game "state-ownership-game"
    When "state-intruder" sends a PATCH to that game state with payload "{\"level\":99}" and owner "state-intruder"
    Then the game state request is rejected
    And the game state has payload "{\"level\":1}" and belongs to "state-owner"

  Scenario: A player cannot delete another player's game state
    Given a game state owned by "state-owner" exists for game "state-ownership-game"
    When "state-intruder" sends a DELETE to that game state
    Then the game state request is rejected
    And the game state has payload "{\"level\":1}" and belongs to "state-owner"

  Scenario: The owner cannot hand their game state over to another player
    Given a game state owned by "state-owner" exists for game "state-ownership-game"
    When "state-owner" sends a PATCH to that game state with payload "{\"level\":2}" and owner "state-intruder"
    Then the request is successful
    And the game state has payload "{\"level\":2}" and belongs to "state-owner"

  Scenario: An admin can update another player's game state
    Given a game state owned by "state-owner" exists for game "state-ownership-game"
    When "admin" sends a PATCH to that game state with payload "{\"level\":3}" and owner "state-owner"
    Then the game state request is successful
    And the game state has payload "{\"level\":3}" and belongs to "state-owner"
