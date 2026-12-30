package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record ProductReplaceRequest(
    @NotBlank @Size(min = 2, max = 100) String name,
    @NotBlank @Size(min = 5, max = 1000) String description,
    @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> tags,
    @NotNull @Positive Long ownerId
) {
    public ProductReplaceRequest {
        name = InputText.clean(name);
        description = InputText.clean(description);
        tags = InputText.tags(tags);
    }
}