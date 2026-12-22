package edu.sst.independentmakersmarketplace.dto;

import java.util.Set;

public record ProductResponse(
    Long id,
    String name,
    String description,
    Set<String> tags,
    Long ownerId
) {}
