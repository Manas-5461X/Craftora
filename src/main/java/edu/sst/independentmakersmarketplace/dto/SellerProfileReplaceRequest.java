package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.*;
import java.util.List;

public record SellerProfileReplaceRequest(
    @NotBlank @Size(min = 2, max = 100) String shopName,
    @NotBlank @Email @Size(max = 254) String email,
    @NotBlank @Size(min = 5, max = 1000) String description,
    @NotNull @Size(max = 10) List<@NotBlank @Size(max = 40) String> categories
) {
    public SellerProfileReplaceRequest {
        shopName = InputText.clean(shopName);
        email = InputText.clean(email);
        description = InputText.clean(description);
        categories = InputText.tags(categories);
    }
}