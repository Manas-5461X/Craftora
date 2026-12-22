package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

public record SellerProfileResponse(
    Long id,
    String shopName,
    String email,
    String description,
    Set<String> categories
) {}
