package edu.sst.independentmakersmarketplace.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;

public record SellerProfilePatchRequest(
    String shopName,
    @Email String email,
    String description,
    Set<@NotBlank String> categories
) {}
