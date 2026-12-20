package com.frivlegion.platform.domain;

import com.fasterxml.jackson.annotation.JsonIdentityReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.springframework.data.rest.core.annotation.Description;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Entity
@Table(name = "player_game_stats", uniqueConstraints = @UniqueConstraint(
    name = "uq_player_game_stats_player_game", columnNames = {"player_id", "game_id"}))
@Data
@EqualsAndHashCode(callSuper = true)
public class PlayerGameStats extends UriEntity<Long> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false)
    @JsonIdentityReference(alwaysAsId = true)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Description("READ_ONLY owner of this stats row.")
    private Player player;

    @NotNull
    @ManyToOne(optional = false)
    @JsonIdentityReference(alwaysAsId = true)
    @Description("Game this stats row refers to.")
    private Game game;

    @NotNull
    @PositiveOrZero
    @Column(name = "plays_count", nullable = false)
    private Integer playsCount = 0;

    @NotNull
    @PositiveOrZero
    @Column(name = "best_score", nullable = false)
    private Integer bestScore = 0;

    @DateTimeFormat
    @Column(name = "last_played_at")
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    private LocalDateTime lastPlayedAt;
}
