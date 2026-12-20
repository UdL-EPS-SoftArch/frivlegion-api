package com.frivlegion.platform.domain;

import com.fasterxml.jackson.annotation.JsonIdentityReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.frivlegion.platform.validation.JsonText;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Length;
import org.springframework.data.annotation.LastModifiedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.rest.core.annotation.Description;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.LocalDateTime;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(
    name = "uq_game_state_player_game", columnNames = {"player_id", "game_id"}))
@EntityListeners(AuditingEntityListener.class)
@Data
@EqualsAndHashCode(callSuper = true)
public class GameState extends UriEntity<Long> {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(optional = false)
    @JsonIdentityReference(alwaysAsId = true)
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Description("READ_ONLY owner taken from the JWT; never send it in the body.")
    private Player player;

    @NotNull
    @ManyToOne(optional = false)
    @JsonIdentityReference(alwaysAsId = true)
    @Description("Absolute game URI, e.g. http://localhost:8080/games/snake.")
    private Game game;

    public static final int MAX_PAYLOAD_LENGTH = 65_535;

    @Length(max = MAX_PAYLOAD_LENGTH)
    @JsonText
    @Column(columnDefinition = "TEXT")
    @Description("Game progress serialized as a JSON string (valid JSON, <= 65535 chars).")
    private String payload;

    @LastModifiedDate
    @DateTimeFormat
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Description("Server-managed last update timestamp; never send it.")
    private LocalDateTime updatedAt;
}
