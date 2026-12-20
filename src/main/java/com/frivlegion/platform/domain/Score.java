package com.frivlegion.platform.domain;

import com.fasterxml.jackson.annotation.JsonIdentityReference;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.Data;
import lombok.EqualsAndHashCode;
import org.hibernate.validator.constraints.Length;
import org.springframework.data.annotation.CreatedDate;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;
import org.springframework.data.rest.core.annotation.Description;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Instant;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(
    name = "uq_score_event_id", columnNames = {"event_id"}))
@EntityListeners(AuditingEntityListener.class)
@Data
@EqualsAndHashCode(callSuper = true)
public class Score extends UriEntity<Long> {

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

    @NotNull
    @PositiveOrZero
    @Column(nullable = false)
    @Description("Points achieved in the play (integer >= 0).")
    private Integer scoreValue;

    @Length(max = 100)
    @Column(name = "event_id", unique = true)
    @Description("Optional client-generated idempotency key; repeated submits with the same eventId are ignored.")
    private String eventId;

    @CreatedDate
    @DateTimeFormat
    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    @Description("Server-managed timestamp set on creation; never send it.")
    private Instant achievedAt;
}
