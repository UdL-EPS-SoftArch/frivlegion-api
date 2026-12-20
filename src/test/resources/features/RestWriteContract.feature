Feature: REST/HAL write contract for scores and game states

  Scenario: Create a score with the documented body
    Given a contract player is authenticated
    And the contract catalog contains game "contract-game"
    When the player posts the documented score body for game "contract-game" with value 500
    Then the score creation returns 201
    And the score HAL representation reports scoreValue 500
    And the score game link is an absolute URI
    And the score was recorded for game "contract-game"
    And the score is owned by the authenticated player

  Scenario: Create and update a game state with the documented bodies
    Given a contract player is authenticated
    And the contract catalog contains game "contract-game"
    When the player posts the documented game state body for game "contract-game" with payload "{\"level\":1}"
    Then the game state creation returns 201
    And the game state HAL representation reports payload "{\"level\":1}"
    And the game state exposes a server-managed updatedAt
    When the player patches the documented game state body for game "contract-game" with payload "{\"level\":2}"
    Then the game state update returns 200
    And the game state HAL representation reports payload "{\"level\":2}"
    And the game state player link is an absolute URI
    And the game state was recorded for game "contract-game"
    And the game state is owned by the authenticated player

  Scenario: Forged owner and server-managed fields are ignored
    Given a contract player is authenticated
    And the contract catalog contains game "contract-game"
    When the player posts a score body forging player and achievedAt for game "contract-game" with value 700
    Then the score creation returns 201
    And the score player link is an absolute URI
    And the score is owned by the authenticated player
    And the score achievedAt is not the forged timestamp

  Scenario: ALPS profile documents the write contract fields
    When a client requests the ALPS profile for "scores"
    Then the ALPS profile documents field "scoreValue"
    And the ALPS profile documents the description "Points achieved in the play (integer >= 0)."
    And the ALPS profile documents field "game"
    And the ALPS profile documents the description "Absolute game URI, e.g. http://localhost:8080/games/snake."
    When a client requests the ALPS profile for "gameStates"
    Then the ALPS profile documents field "payload"
    And the ALPS profile documents the description "Game progress serialized as a JSON string (valid JSON, <= 65535 chars)."
    And the ALPS profile documents the read-only owner
