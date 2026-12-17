Feature: Game state payload validation and concurrent saves (#62)

  Scenario: A payload that is not JSON is rejected
    Given "payload-player" has a saved game state for "payload-game"
    When "payload-player" saves a new game state for "payload-game-2" with payload "level 3, forest"
    Then The response code is 400
    And The error message is "must be a valid JSON document"

  Scenario: A payload with trailing garbage after the JSON is rejected
    Given "payload-player" has a saved game state for "payload-game"
    When "payload-player" updates that game state with payload "{\"level\":2} oops" using its current ETag
    Then The response code is 400
    And The error message is "must be a valid JSON document"
    And the saved game state still has payload "{\"level\":1}"

  Scenario: A payload longer than 65535 characters is rejected
    Given "payload-player" has a saved game state for "payload-game"
    When "payload-player" updates that game state with a JSON payload of 65536 characters
    Then The response code is 400
    And The error message is "length must be between 0 and 65535"
    And the saved game state still has payload "{\"level\":1}"

  Scenario: Reading a game state exposes its version as an ETag
    Given "payload-player" has a saved game state for "payload-game"
    When "payload-player" reads that game state
    Then The response code is 200
    And the response has an ETag header

  Scenario: An update based on the current version succeeds
    Given "payload-player" has a saved game state for "payload-game"
    When "payload-player" updates that game state with payload "{\"level\":2}" using its current ETag
    Then The response code is 200
    And the saved game state still has payload "{\"level\":2}"

  Scenario: A stale update does not overwrite newer progress
    Given "payload-player" has a saved game state for "payload-game"
    And another tab has already saved payload "{\"level\":5}" for that game state
    When "payload-player" updates that game state with payload "{\"level\":2}" using its previous ETag
    Then The response code is 409
    And The error message is "modified by another request"
    And the saved game state still has payload "{\"level\":5}"
