Feature: Game state progress by game slug for the iframe bridge

  Scenario: Look up saved progress by game slug
    Given "bridge-owner" has saved the game state for "bridge-game"
    When "bridge-owner" requests their game state for game "bridge-game" by slug
    Then the game state lookup succeeds with a self link
    And the game state lookup returns payload "{\"level\":1}"
    And the self link addresses the persisted game state

  Scenario: Lookup returns not found when no progress is saved
    Given "bridge-owner" has saved the game state for "bridge-game"
    When "bridge-newcomer" requests their game state for game "bridge-game" by slug
    Then the game state lookup is not found

  Scenario: Update saved progress through the self link keeps the persisted owner
    Given "bridge-owner" has saved the game state for "bridge-game"
    When "bridge-owner" requests their game state for game "bridge-game" by slug
    And "bridge-owner" updates the looked up game state with payload "{\"level\":2}" and player "bridge-intruder"
    Then the game state update succeeds
    And the game state for "bridge-owner" and "bridge-game" has payload "{\"level\":2}"
    And the game state for "bridge-owner" and "bridge-game" is still owned by "bridge-owner"

  Scenario: Replace saved progress through the self link keeps the persisted owner
    Given "bridge-owner" has saved the game state for "bridge-game"
    When "bridge-owner" requests their game state for game "bridge-game" by slug
    And "bridge-owner" replaces the looked up game state with payload "{\"level\":9}"
    Then the game state update succeeds
    And the game state for "bridge-owner" and "bridge-game" has payload "{\"level\":9}"
    And the game state for "bridge-owner" and "bridge-game" is still owned by "bridge-owner"

  Scenario: Another player cannot overwrite progress even with a forged body
    Given "bridge-owner" has saved the game state for "bridge-game"
    When "bridge-intruder" updates the game state of "bridge-owner" for "bridge-game" with payload "{\"level\":99}"
    Then the game state update is rejected
    And the game state for "bridge-owner" and "bridge-game" has payload "{\"level\":1}"
    And the game state for "bridge-owner" and "bridge-game" is still owned by "bridge-owner"
