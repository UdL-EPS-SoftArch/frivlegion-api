Feature: Player game stats are maintained for leaderboard/profile queries

  Scenario: Best score and plays count are updated after N scores
    Given a clean player "stats-player" with no stats for game "stats-game"
    When "stats-player" submits score 100 for game "stats-game"
    And "stats-player" submits score 250 for game "stats-game"
    And "stats-player" submits score 150 for game "stats-game"
    Then the player game stats for "stats-player" and "stats-game" show plays 3 and best score 250
