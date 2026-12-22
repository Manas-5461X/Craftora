package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record ProductPatchRequest(
    String name,
    String description,
    Set<@NotBlank String> tags,
    Long ownerId
) {}
