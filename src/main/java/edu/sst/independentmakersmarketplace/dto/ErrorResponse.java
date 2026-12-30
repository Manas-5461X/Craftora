package edu.sst.independentmakersmarketplace.dto;

import java.util.Map;

public record ErrorResponse(
    int status,
    String message,
    String path,
    Map<String, String> errors
) {}
