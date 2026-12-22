package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import java.util.Set;

public record SellerProfileReplaceRequest(
    @NotBlank String shopName,
    @NotBlank @Email String email,
    String description,
    @NotEmpty Set<@NotBlank String> categories
) {}
