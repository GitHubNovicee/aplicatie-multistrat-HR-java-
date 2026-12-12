package org.hr.domain.training;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.fasterxml.jackson.annotation.JsonRootName;
import com.fasterxml.jackson.annotation.JsonTypeName;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * Sesiune de training sustinuta online (Sprint 3: mostenire JPA, SINGLE_TABLE).
 * Foloseste aceeasi tabela ca {@link TrainingSession}; coloana discriminator {@code delivery_mode} are valoarea ONLINE.
 * Regulile agregatului (capacitate, inscrieri, VR-23, CR-05) sunt mostenite neschimbate.
 */
@Entity
@DiscriminatorValue("ONLINE")
@JsonRootName("onlineTrainingSession")
@JsonTypeName("ONLINE")
@Getter @Setter @NoArgsConstructor
public class OnlineTrainingSession extends TrainingSession {
    @Size(max = 50, message = "Platform name is too long!")
    @Column(name = "platform", length = 50)
    @JsonProperty("platform")
    private String platform;
    @Size(max = 500, message = "Meeting URL is too long!")
    @Column(name = "meeting_url", length = 500)
    @JsonProperty("meetingUrl")
    private String meetingUrl;
}
